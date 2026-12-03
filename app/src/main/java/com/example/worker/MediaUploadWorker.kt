package com.example.worker

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.io.File
import java.io.FileOutputStream
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.local.AppDatabase
import com.example.data.local.UploadQueueStatus
import com.example.data.model.FamilyMedia
import com.example.data.remote.DriveBackendClient
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

class MediaUploadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val dao = AppDatabase.getInstance(applicationContext).pendingUploadDao()
        val backend = DriveBackendClient()
        val currentUser = Firebase.auth.currentUser
        if (currentUser == null) {
            return Result.retry()
        }

        val queue = dao.getActionableUploads()
        if (queue.isEmpty()) return Result.success()

        val db = FirebaseFirestore.getInstance(
            applicationContext.getString(R.string.firestore_database_id)
        )
        var anyRetryNeeded = false

        for (item in queue) {
            if (item.createdBy != currentUser.uid) continue

            dao.updateState(item.id, UploadQueueStatus.MENGUNGGAH.name, 0, null)
            val uri = Uri.parse(item.localUri)
            val rawSizeBytes = resolveFileSize(uri)
            val optimizedTemp = prepareOptimizedImageIfNeeded(uri, item.mimeType, rawSizeBytes)
            val uploadLength = optimizedTemp?.length() ?: rawSizeBytes
            val uploadMime = if (optimizedTemp != null) "image/jpeg" else item.mimeType

            val uploadResult = try {
                backend.uploadMedia(
                    familyId = item.familyId,
                    folderKey = item.folderKey,
                    driveFolderId = item.driveFolderId,
                    caption = item.caption,
                    fileName = item.fileName,
                    mimeType = uploadMime,
                    contentLength = uploadLength,
                    openStream = {
                        if (optimizedTemp != null) optimizedTemp.inputStream()
                        else applicationContext.contentResolver.openInputStream(uri)
                    },
                    onProgress = { _ -> }
                )
            } finally {
                optimizedTemp?.delete()
            }

            uploadResult.fold(
                onSuccess = { driveResponse ->
                    val memberUids = item.memberUidsCsv.split(",")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .ifEmpty { listOf(currentUser.uid) }

                    val mediaDoc = FamilyMedia(
                        familyId = item.familyId,
                        createdBy = currentUser.uid,
                        memberUids = memberUids,
                        albumId = item.albumId,
                        folderKey = item.folderKey,
                        fileName = driveResponse.fileName,
                        mediaType = item.mediaType,
                        driveFileId = driveResponse.driveFileId,
                        mimeType = driveResponse.mimeType,
                        capturedAtMillis = item.createdAtMillis,
                        caption = item.caption,
                        driveFolderId = driveResponse.driveFolderId ?: item.driveFolderId,
                        thumbnailUrl = backend.mediaViewUrl(driveResponse.driveFileId),
                        sizeBytes = driveResponse.sizeBytes
                    )

                    try {
                        db.collection("family_media")
                            .document()
                            .set(mediaDoc.toCreateMap())
                            .await()

                        if (item.albumId.isNotBlank()) {
                            db.collection("family_albums")
                                .document(item.albumId)
                                .update(
                                    mapOf(
                                        "mediaCount" to FieldValue.increment(1L),
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                                .await()
                        }

                        // Only mark completed after Cloud Drive & Firestore metadata succeed
                        dao.updateState(item.id, UploadQueueStatus.SELESAI.name, 100, null)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        handleFirestoreError(e, OperationType.CREATE, "family_media")
                        dao.markFailed(
                            item.id,
                            UploadQueueStatus.GAGAL.name,
                            0,
                            e.localizedMessage ?: "Gagal menyimpan metadata memori"
                        )
                        anyRetryNeeded = true
                    }
                },
                onFailure = { err ->
                    dao.markFailed(
                        item.id,
                        UploadQueueStatus.GAGAL.name,
                        0,
                        err.localizedMessage ?: "Gagal mengunggah ke Google Drive"
                    )
                    anyRetryNeeded = true
                }
            )
        }

        return if (anyRetryNeeded) Result.retry() else Result.success()
    }

    private fun prepareOptimizedImageIfNeeded(
        uri: Uri,
        mimeType: String,
        sizeBytes: Long
    ): File? {
        if (!mimeType.startsWith("image/") || (sizeBytes in 1L..3_500_000L)) {
            return null
        }
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            applicationContext.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > 2048) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = applicationContext.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            val outFile = File(applicationContext.cacheDir, "opt_${System.currentTimeMillis()}.jpg")
            var quality = 88
            while (quality >= 60) {
                FileOutputStream(outFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, quality, fos)
                }
                if (outFile.length() <= 3_500_000L) break
                quality -= 10
            }
            bitmap.recycle()
            if (outFile.exists() && outFile.length() > 0L) outFile else null
        }.getOrNull()
    }

    private fun resolveFileSize(uri: Uri): Long {
        return try {
            applicationContext.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (idx >= 0) cursor.getLong(idx) else -1L
                    } else -1L
                } ?: -1L
        } catch (_: Exception) {
            -1L
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "our_little_home_media_upload"

        fun enqueue(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<MediaUploadWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                request
            )
        }
    }
}
