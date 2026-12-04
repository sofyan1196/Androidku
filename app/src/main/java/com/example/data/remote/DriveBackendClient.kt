package com.example.data.remote

import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import okio.BufferedSink
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import java.io.InputStream
import java.util.concurrent.TimeUnit

class ProgressStreamRequestBody(
    private val mediaType: MediaType?,
    private val contentLength: Long,
    private val openStream: () -> InputStream?,
    private val onProgress: (Int) -> Unit
) : RequestBody() {
    override fun contentType(): MediaType? = mediaType
    override fun contentLength(): Long = contentLength

    override fun writeTo(sink: BufferedSink) {
        val stream = openStream() ?: throw IllegalStateException("File lokal tidak dapat dibuka")
        stream.use { input ->
            val buffer = ByteArray(8192)
            var uploaded = 0L
            var lastReported = -1
            var read: Int
            while (input.read(buffer).also { read = it } != -1) {
                sink.write(buffer, 0, read)
                uploaded += read
                if (contentLength > 0) {
                    val percent = ((uploaded * 100) / contentLength).toInt().coerceIn(0, 100)
                    if (percent != lastReported) {
                        lastReported = percent
                        onProgress(percent)
                    }
                }
            }
        }
    }
}

class DriveBackendClient {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttp: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC
                else HttpLoggingInterceptor.Level.NONE
            }
        )
        .build()

    fun isConfigured(): Boolean = normalizedBaseUrl() != null

    fun mediaViewUrl(driveFileId: String): String? {
        val base = normalizedBaseUrl() ?: return null
        return "${base}drive/media/$driveFileId"
    }

    fun mediaDownloadUrl(driveFileId: String): String? {
        val base = normalizedBaseUrl() ?: return null
        return "${base}drive/download/$driveFileId"
    }

    private fun normalizedBaseUrl(): String? {
        val raw = BuildConfig.CLOUD_RUN_DRIVE_BASE_URL.trim()
        if (raw.isBlank() || !raw.startsWith("http")) return null
        return if (raw.endsWith("/")) raw else "$raw/"
    }

    private fun createApi(): DriveApiService {
        val baseUrl = normalizedBaseUrl()
            ?: throw IllegalStateException(
                "URL backend Drive belum dikonfigurasi. Isi CLOUD_RUN_DRIVE_BASE_URL (URL Render gratis atau Cloud Run) di panel Secrets AI Studio."
            )
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(DriveApiService::class.java)
    }

    private suspend fun requireBearerToken(): String {
        val user = Firebase.auth.currentUser
            ?: throw IllegalStateException("Silakan masuk dengan akun Google terlebih dahulu.")
        val token = user.getIdToken(false).await().token
            ?: throw IllegalStateException("Token autentikasi Firebase tidak tersedia.")
        return "Bearer $token"
    }

    suspend fun connectDrive(familyId: String): Result<DriveConnectResponse> = runBackendCall {
        val res = createApi().connectDrive(requireBearerToken(), DriveConnectRequest(familyId))
        if (res.isSuccessful && res.body() != null) res.body()!!
        else throw IllegalStateException("Gagal memulai OAuth Google Drive (HTTP ${res.code()}).")
    }

    suspend fun disconnectDrive(familyId: String): Result<Unit> = runBackendCall {
        val res = createApi().disconnectDrive(requireBearerToken(), DriveConnectRequest(familyId))
        if (!res.isSuccessful) throw IllegalStateException("Gagal memutuskan Google Drive (HTTP ${res.code()}).")
    }

    suspend fun getDriveStatus(familyId: String): Result<DriveStatusResponse> = runBackendCall {
        val res = createApi().getDriveStatus(requireBearerToken(), familyId)
        if (res.isSuccessful && res.body() != null) res.body()!!
        else throw IllegalStateException("Gagal memeriksa koneksi Google Drive (HTTP ${res.code()}).")
    }

    suspend fun createFolders(familyId: String): Result<DriveCreateFoldersResponse> = runBackendCall {
        val res = createApi().createFolders(requireBearerToken(), DriveCreateFoldersRequest(familyId))
        if (res.isSuccessful && res.body() != null) res.body()!!
        else throw IllegalStateException("Gagal menyinkronkan folder Drive (HTTP ${res.code()}).")
    }

    suspend fun uploadMedia(
        familyId: String,
        folderKey: String,
        driveFolderId: String?,
        caption: String?,
        fileName: String,
        mimeType: String,
        contentLength: Long,
        openStream: () -> InputStream?,
        onProgress: (Int) -> Unit
    ): Result<DriveUploadResponse> = runBackendCall {
        val textPlain = "text/plain".toMediaTypeOrNull()
        val body = ProgressStreamRequestBody(
            mediaType = mimeType.toMediaTypeOrNull(),
            contentLength = contentLength,
            openStream = openStream,
            onProgress = onProgress
        )
        val filePart = MultipartBody.Part.createFormData("file", fileName, body)
        val res = createApi().uploadMedia(
            bearerToken = requireBearerToken(),
            familyId = familyId.toRequestBody(textPlain),
            folderKey = folderKey.toRequestBody(textPlain),
            driveFolderId = driveFolderId?.toRequestBody(textPlain),
            caption = caption?.toRequestBody(textPlain),
            file = filePart
        )
        if (res.isSuccessful && res.body() != null) res.body()!!
        else throw IllegalStateException("Unggah ke Google Drive gagal (HTTP ${res.code()}).")
    }

    suspend fun deleteMedia(familyId: String, driveFileId: String): Result<Unit> = runBackendCall {
        val res = createApi().deleteMedia(requireBearerToken(), driveFileId, familyId)
        if (!res.isSuccessful) throw IllegalStateException("Gagal menghapus file Drive (HTTP ${res.code()}).")
    }

    suspend fun bootstrapFamily(familyName: String, displayName: String): Result<FamilyBootstrapResponse> =
        runBackendCall {
            val res = createApi().bootstrapFamily(
                requireBearerToken(),
                FamilyBootstrapRequest(familyName, displayName)
            )
            if (res.isSuccessful && res.body() != null) res.body()!!
            else throw IllegalStateException("Aktivasi keluarga di backend gagal (HTTP ${res.code()}).")
        }

    suspend fun dispatchPushNotification(
        familyId: String,
        recipientUids: List<String>,
        title: String,
        body: String,
        moduleKey: String,
        senderName: String = "",
        messageType: String = "",
        notificationId: String = ""
    ): Result<Unit> {
        if (!isConfigured()) return Result.success(Unit)
        return runBackendCall {
            val res = createApi().dispatchPushNotification(
                requireBearerToken(),
                PushNotificationDispatchRequest(
                    familyId = familyId,
                    recipientUids = recipientUids,
                    title = title,
                    body = body,
                    moduleKey = moduleKey,
                    senderName = senderName,
                    messageType = messageType,
                    notificationId = notificationId
                )
            )
            if (!res.isSuccessful) {
                throw IllegalStateException("Relay push notification gagal (HTTP ${res.code()}).")
            }
        }
    }

    suspend fun downloadMediaToCache(
        cacheFile: File,
        familyId: String,
        driveFileId: String
    ): Result<File> = runBackendCall {
        if (cacheFile.exists() && cacheFile.length() > 0L) return@runBackendCall cacheFile
        val base = normalizedBaseUrl()
            ?: throw IllegalStateException("URL backend Drive belum dikonfigurasi.")
        val url = "${base}drive/media/$driveFileId?familyId=$familyId"
        val request = Request.Builder()
            .url(url)
            .header("Authorization", requireBearerToken())
            .get()
            .build()
        cacheFile.parentFile?.mkdirs()
        val tempFile = File(cacheFile.parentFile, "${cacheFile.name}.tmp")
        okHttp.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Gagal mengunduh media chat (HTTP ${response.code}).")
            }
            val body = response.body ?: throw IllegalStateException("Media kosong.")
            body.byteStream().use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }
        if (tempFile.exists() && tempFile.length() > 0L) {
            tempFile.renameTo(cacheFile)
            cacheFile
        } else {
            tempFile.delete()
            throw IllegalStateException("Media chat gagal disimpan ke cache lokal.")
        }
    }

    private suspend inline fun <T> runBackendCall(block: () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
