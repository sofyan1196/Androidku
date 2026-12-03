package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingUploadDao {
    @Query("SELECT * FROM pending_media_uploads WHERE familyId = :familyId ORDER BY createdAtMillis DESC")
    fun observeByFamily(familyId: String): Flow<List<PendingUploadEntity>>

    @Query("SELECT COUNT(*) FROM pending_media_uploads WHERE familyId = :familyId AND status != 'SELESAI'")
    fun observePendingCount(familyId: String): Flow<Int>

    @Query("SELECT * FROM pending_media_uploads WHERE status IN ('MENUNGGU', 'GAGAL') ORDER BY createdAtMillis ASC")
    suspend fun getActionableUploads(): List<PendingUploadEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: PendingUploadEntity)

    @Query("UPDATE pending_media_uploads SET status = :status, progress = :progress, errorMessage = :errorMessage WHERE id = :id")
    suspend fun updateState(id: String, status: String, progress: Int, errorMessage: String?)

    @Query("UPDATE pending_media_uploads SET status = :status, progress = :progress, retryCount = retryCount + 1, errorMessage = :errorMessage WHERE id = :id")
    suspend fun markFailed(id: String, status: String, progress: Int, errorMessage: String?)

    @Query("DELETE FROM pending_media_uploads WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM pending_media_uploads WHERE familyId = :familyId AND status = 'SELESAI'")
    suspend fun clearCompleted(familyId: String)
}
