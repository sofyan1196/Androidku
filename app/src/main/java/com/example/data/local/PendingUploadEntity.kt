package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class UploadQueueStatus(val labelId: String) {
    MENUNGGU("Menunggu Jaringan"),
    MENGUNGGAH("Mengunggah"),
    GAGAL("Gagal (Siap Coba Ulang)"),
    SELESAI("Tersinkron ke Drive")
}

@Entity(tableName = "pending_media_uploads")
data class PendingUploadEntity(
    @PrimaryKey val id: String,
    val localUri: String,
    val familyId: String,
    val memberUidsCsv: String,
    val createdBy: String,
    val albumId: String,
    val folderKey: String,
    val driveFolderId: String?,
    val fileName: String,
    val mediaType: String,
    val mimeType: String,
    val caption: String?,
    val status: String = UploadQueueStatus.MENUNGGU.name,
    val progress: Int = 0,
    val retryCount: Int = 0,
    val errorMessage: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)
