package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.security.MessageDigest

data class AuthFailureInfo(
    val message: String,
    val diagnosticDetail: String
)

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun getAppSigningSha1(context: Context): String? = runCatching {
    val pm = context.packageManager
    val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val pkgInfo = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        val signingInfo = pkgInfo.signingInfo
        val signers = if (signingInfo?.hasMultipleSigners() == true) {
            signingInfo.apkContentsSigners
        } else {
            signingInfo?.signingCertificateHistory
        }
        signers?.firstOrNull()?.toByteArray()
    } else {
        @Suppress("DEPRECATION")
        val pkgInfo = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
        @Suppress("DEPRECATION")
        pkgInfo.signatures?.firstOrNull()?.toByteArray()
    }
    val bytes = certBytes ?: return@runCatching null
    val digest = MessageDigest.getInstance("SHA-1").digest(bytes)
    digest.joinToString(":") { "%02X".format(it) }
}.getOrNull()

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()

    // One credential option per request for API 36 bottom-sheet responsiveness
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val credContext = context.findActivity() ?: context
            val response = withTimeoutOrNull(4_000L) {
                credentialManager.getCredential(credContext, request)
            }
            val cred = response?.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthFailure: (AuthFailureInfo) -> Unit,
    scope: CoroutineScope
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthFailure(
            buildFailureInfo(
                context = context,
                userMessage = "Konfigurasi Google Sign-In (default_web_client_id) tidak ditemukan di APK ini.",
                errorType = "MISSING_WEB_CLIENT_ID",
                rawDetail = "Pastikan app/google-services.json memiliki oauth_client client_type=3."
            )
        )
        return
    }

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val activityContext = context.findActivity()
                ?: throw IllegalStateException("Context Activity tidak ditemukan untuk membuka jendela Google Sign-In.")
            val cred = credentialManager.getCredential(activityContext, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthFailure(
                    buildFailureInfo(
                        context = context,
                        userMessage = "Tipe kredensial Google tidak dikenali oleh aplikasi.",
                        errorType = cred.type,
                        rawDetail = cred::class.java.simpleName
                    )
                )
            }
        } catch (e: GetCredentialCancellationException) {
            val rawDetail = listOfNotNull(
                e.errorMessage?.toString()?.takeIf { it.isNotBlank() },
                e.message?.takeIf { it.isNotBlank() }
            ).distinct().joinToString(" | ")
            Log.w("Auth", "Google Sign-In cancelled or rejected: type=${e.type} detail=$rawDetail", e)
            val friendlyMsg = when {
                isConfigOrShaMismatch(rawDetail) ->
                    "Google Play Services menolak login karena SHA-1 APK atau konfigurasi OAuth belum terdaftar di Firebase Console."
                isNetworkError(rawDetail) ->
                    "Koneksi internet terputus saat menghubungi layanan Google. Periksa jaringan lalu coba lagi."
                else ->
                    "Pop-up Google ditutup sebelum login selesai. Jika pop-up menutup otomatis setelah memilih email, periksa kecocokan SHA-1 APK build GitHub di Firebase Console atau daftar Test User OAuth."
            }
            onAuthFailure(
                buildFailureInfo(
                    context = context,
                    userMessage = friendlyMsg,
                    errorType = e.type,
                    rawDetail = rawDetail.ifBlank { "GetCredentialCancellationException" }
                )
            )
        } catch (e: NoCredentialException) {
            val rawDetail = listOfNotNull(
                e.errorMessage?.toString()?.takeIf { it.isNotBlank() },
                e.message?.takeIf { it.isNotBlank() }
            ).distinct().joinToString(" | ")
            Log.w("Auth", "Google Sign-In no credential: type=${e.type} detail=$rawDetail", e)
            onAuthFailure(
                buildFailureInfo(
                    context = context,
                    userMessage = "Tidak ada akun Google aktif yang dapat dipakai pada perangkat ini atau aplikasi belum diizinkan di OAuth.",
                    errorType = e.type,
                    rawDetail = rawDetail.ifBlank { "NoCredentialException" }
                )
            )
        } catch (e: GetCredentialException) {
            val rawDetail = listOfNotNull(
                e.errorMessage?.toString()?.takeIf { it.isNotBlank() },
                e.message?.takeIf { it.isNotBlank() }
            ).distinct().joinToString(" | ")
            Log.e("Auth", "Google Sign-In CredentialException: type=${e.type} detail=$rawDetail", e)
            val friendlyMsg = when {
                isConfigOrShaMismatch(rawDetail) ->
                    "Konfigurasi Google Sign-In ditolak (SHA-1 APK atau Client ID tidak cocok dengan Firebase)."
                isNetworkError(rawDetail) ->
                    "Gagal menghubungi server Google. Periksa koneksi internet Anda lalu coba lagi."
                else ->
                    "Gagal masuk melalui Google Credential Manager."
            }
            onAuthFailure(
                buildFailureInfo(
                    context = context,
                    userMessage = friendlyMsg,
                    errorType = e.type,
                    rawDetail = rawDetail.ifBlank { e::class.java.simpleName }
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            Log.e("Auth", "FirebaseAuth failed: code=${e.errorCode}", e)
            val friendlyMsg = when (e.errorCode) {
                "ERROR_NETWORK_REQUEST_FAILED" ->
                    "Koneksi internet bermasalah saat verifikasi akun ke Firebase."
                "ERROR_OPERATION_NOT_ALLOWED" ->
                    "Provider Google Sign-In belum diaktifkan di Firebase Authentication."
                "ERROR_USER_DISABLED" ->
                    "Akun Google ini sedang dinonaktifkan di Firebase Authentication."
                else ->
                    "Verifikasi Firebase Auth gagal (${e.errorCode})."
            }
            onAuthFailure(
                buildFailureInfo(
                    context = context,
                    userMessage = friendlyMsg,
                    errorType = e.errorCode,
                    rawDetail = e.localizedMessage ?: e.errorCode
                )
            )
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthFailure(
                buildFailureInfo(
                    context = context,
                    userMessage = e.localizedMessage ?: "Gagal masuk dengan akun Google.",
                    errorType = e::class.java.simpleName,
                    rawDetail = e.message ?: e.toString()
                )
            )
        }
    }
}

private fun isConfigOrShaMismatch(detail: String): Boolean {
    return detail.contains("28444", ignoreCase = true) ||
        detail.contains("developer console", ignoreCase = true) ||
        detail.contains("16:", ignoreCase = true) ||
        detail.contains("cannot find a matching credential", ignoreCase = true) ||
        detail.contains("sha", ignoreCase = true) ||
        detail.contains("signature", ignoreCase = true) ||
        detail.contains("reauth", ignoreCase = true)
}

private fun isNetworkError(detail: String): Boolean {
    return detail.contains("network", ignoreCase = true) ||
        detail.contains("timeout", ignoreCase = true) ||
        detail.contains("unable to resolve host", ignoreCase = true) ||
        detail.contains("connection", ignoreCase = true)
}

private fun buildFailureInfo(
    context: Context,
    userMessage: String,
    errorType: String,
    rawDetail: String
): AuthFailureInfo {
    val sha1 = getAppSigningSha1(context) ?: "Tidak terbaca"
    val diagnostic = buildString {
        appendLine("Tipe: $errorType")
        appendLine("Detail: $rawDetail")
        appendLine("Package: ${context.packageName}")
        append("SHA-1 APK: $sha1")
    }
    return AuthFailureInfo(message = userMessage, diagnosticDetail = diagnostic)
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
