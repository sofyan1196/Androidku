package com.example.notifications

import android.util.Log
import com.example.core.FirestoreProvider
import com.example.data.local.ActiveChatScreenState
import com.example.data.local.AppPreferencesRepository
import com.example.data.local.FamilyNotificationTracker
import com.example.data.repository.AuthFamilyRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class FamilyFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val user = Firebase.auth.currentUser ?: return
        serviceScope.launch {
            runCatching {
                val db = FirestoreProvider.getDatabase(applicationContext)
                AuthFamilyRepository(db).registerFcmToken(user.uid, token)
            }.onFailure { err ->
                Log.w("FamilyFCM", "Gagal menyimpan token FCM baru", err)
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val data = remoteMessage.data
        val moduleKey = data["moduleKey"] ?: "couple_chat"
        val messageType = data["messageType"]
        val title = data["title"]?.takeIf { it.isNotBlank() }
            ?: remoteMessage.notification?.title
            ?: "Our Little Home"
        val body = data["body"]?.takeIf { it.isNotBlank() }
            ?: remoteMessage.notification?.body
            ?: "Ada kabar hangat untuk keluarga kita."
        val senderName = data["senderName"]?.takeIf { it.isNotBlank() } ?: title
        val notifId = data["notificationId"]?.takeIf { it.isNotBlank() }
            ?: "fcm_${moduleKey}_${title.hashCode()}_${body.hashCode()}"

        val tracker = FamilyNotificationTracker(applicationContext)
        if (tracker.hasNotified(notifId)) return

        serviceScope.launch {
            val prefs = runCatching {
                AppPreferencesRepository(applicationContext).preferencesFlow.first()
            }.getOrNull()

            if (prefs != null && !FamilyChatNotificationManager.isCategoryEnabled(prefs, moduleKey, messageType)) {
                return@launch
            }

            if ((moduleKey == "couple_chat" || moduleKey == "miss_you" || moduleKey == "date_invite") &&
                ActiveChatScreenState.isViewingCoupleChat()
            ) {
                tracker.markNotified(notifId)
                return@launch
            }

            tracker.markNotified(notifId)
            when (moduleKey.lowercase()) {
                "miss_you" -> {
                    FamilyChatNotificationManager.showCoupleChatMessageNotification(
                        context = applicationContext,
                        senderName = senderName,
                        body = body,
                        isMissYou = true
                    )
                }
                "couple_chat", "date_invite" -> {
                    FamilyChatNotificationManager.showCoupleChatMessageNotification(
                        context = applicationContext,
                        senderName = senderName,
                        body = body,
                        isMissYou = false
                    )
                }
                else -> {
                    FamilyChatNotificationManager.showFamilyEventNotification(
                        context = applicationContext,
                        eventKey = notifId,
                        moduleKey = moduleKey,
                        title = title,
                        body = body
                    )
                }
            }
        }
    }
}
