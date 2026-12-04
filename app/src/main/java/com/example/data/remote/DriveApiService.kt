package com.example.data.remote

import com.squareup.moshi.JsonClass
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class DriveConnectRequest(
    val familyId: String
)

@JsonClass(generateAdapter = true)
data class DriveConnectResponse(
    val authUrl: String,
    val state: String
)

@JsonClass(generateAdapter = true)
data class DriveStatusResponse(
    val connected: Boolean,
    val driveEmail: String? = null,
    val rootFolderId: String? = null,
    val folderIds: Map<String, String> = emptyMap(),
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class DriveCreateFoldersRequest(
    val familyId: String
)

@JsonClass(generateAdapter = true)
data class DriveCreateFoldersResponse(
    val rootFolderId: String,
    val folderIds: Map<String, String>
)

@JsonClass(generateAdapter = true)
data class DriveUploadResponse(
    val driveFileId: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val driveFolderId: String? = null
)

@JsonClass(generateAdapter = true)
data class FamilyBootstrapRequest(
    val familyName: String,
    val displayName: String
)

@JsonClass(generateAdapter = true)
data class FamilyBootstrapResponse(
    val familyId: String,
    val role: String,
    val message: String? = null
)

interface DriveApiService {
    @POST("drive/connect")
    suspend fun connectDrive(
        @Header("Authorization") bearerToken: String,
        @Body request: DriveConnectRequest
    ): Response<DriveConnectResponse>

    @POST("drive/disconnect")
    suspend fun disconnectDrive(
        @Header("Authorization") bearerToken: String,
        @Body request: DriveConnectRequest
    ): Response<Unit>

    @GET("drive/status")
    suspend fun getDriveStatus(
        @Header("Authorization") bearerToken: String,
        @Query("familyId") familyId: String
    ): Response<DriveStatusResponse>

    @POST("drive/create-folders")
    suspend fun createFolders(
        @Header("Authorization") bearerToken: String,
        @Body request: DriveCreateFoldersRequest
    ): Response<DriveCreateFoldersResponse>

    @Multipart
    @POST("drive/upload")
    suspend fun uploadMedia(
        @Header("Authorization") bearerToken: String,
        @Part("familyId") familyId: RequestBody,
        @Part("folderKey") folderKey: RequestBody,
        @Part("driveFolderId") driveFolderId: RequestBody?,
        @Part("caption") caption: RequestBody?,
        @Part file: MultipartBody.Part
    ): Response<DriveUploadResponse>

    @DELETE("drive/media/{id}")
    suspend fun deleteMedia(
        @Header("Authorization") bearerToken: String,
        @Path("id") driveFileId: String,
        @Query("familyId") familyId: String
    ): Response<Unit>

    @POST("family/bootstrap")
    suspend fun bootstrapFamily(
        @Header("Authorization") bearerToken: String,
        @Body request: FamilyBootstrapRequest
    ): Response<FamilyBootstrapResponse>

    @POST("notifications/push")
    suspend fun dispatchPushNotification(
        @Header("Authorization") bearerToken: String,
        @Body request: PushNotificationDispatchRequest
    ): Response<Unit>
}

@JsonClass(generateAdapter = true)
data class PushNotificationDispatchRequest(
    val familyId: String,
    val recipientUids: List<String>,
    val title: String,
    val body: String,
    val moduleKey: String,
    val senderName: String = "",
    val messageType: String = "",
    val notificationId: String = ""
)
