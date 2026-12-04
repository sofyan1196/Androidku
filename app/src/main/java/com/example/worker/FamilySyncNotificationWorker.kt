package com.example.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.core.FirestoreProvider
import com.example.data.local.ActiveChatScreenState
import com.example.data.local.AppPreferencesRepository
import com.example.data.local.FamilyNotificationTracker
import com.example.data.model.AlshamiraTimeCapsule
import com.example.data.model.AppNotification
import com.example.data.model.ChatMessageType
import com.example.data.model.CoupleChatMessage
import com.example.data.model.CouplePresence
import com.example.notifications.FamilyAlarmManager
import com.example.notifications.FamilyChatNotificationManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

class FamilySyncNotificationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val user = Firebase.auth.currentUser ?: return Result.success()
        if (!FamilyAlarmManager.hasNotificationPermission(applicationContext)) {
            return Result.success()
        }

        val uid = user.uid
        val db = FirestoreProvider.getDatabase(applicationContext)
        val tracker = FamilyNotificationTracker(applicationContext)
        val prefs = runCatching {
            AppPreferencesRepository(applicationContext).preferencesFlow.first()
        }.getOrNull()

        val now = System.currentTimeMillis()
        val recentWindowStart = now - 7L * 86_400_000L
        var notifiedCoupleChats = 0

        // 1. Cek pesan Couple Chat terbaru yang belum dibaca dan belum dinotifikasikan
        runCatching {
            val chatSnap = db.collection("couple_chats")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            val chats = chatSnap.toObjects(
                CoupleChatMessage::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedBy { it.sentAtMillis }

            val lastChatSeen = maxOf(tracker.getLastChatSeenMillis(uid), recentWindowStart)
            for (chat in chats) {
                if (chat.createdBy == uid || chat.readByPartner) continue
                if (chat.sentAtMillis <= lastChatSeen) continue
                val key = "chat_${chat.id}"
                if (tracker.hasNotified(key)) continue
                val enabled = prefs == null || FamilyChatNotificationManager.isCategoryEnabled(
                    prefs,
                    moduleKey = "couple_chat",
                    messageType = chat.messageType
                )
                tracker.markNotified(key)
                tracker.updateLastChatSeenMillis(uid, chat.sentAtMillis)
                if (enabled && !ActiveChatScreenState.isViewingCoupleChat()) {
                    FamilyChatNotificationManager.showCoupleChatMessageNotification(
                        context = applicationContext,
                        senderName = chat.senderName.ifBlank { "Pasangan" },
                        body = formatChatPreview(chat),
                        timestampMillis = chat.sentAtMillis,
                        isMissYou = false
                    )
                    notifiedCoupleChats++
                }
            }
        }

        // 2. Cek Sinyal Rindu (Miss You heartbeat pulse) pasangan
        runCatching {
            val presenceSnap = db.collection("couple_presence")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            val presences = presenceSnap.toObjects(
                CouplePresence::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val lastMissYou = maxOf(tracker.getLastMissYouMillis(uid), now - 86_400_000L)
            for (p in presences) {
                if (p.uid == uid) continue
                if (p.missYouPulseAtMillis <= lastMissYou) continue
                val key = "miss_${p.uid}_${p.missYouPulseAtMillis}"
                if (tracker.hasNotified(key)) continue
                val enabled = prefs == null || prefs.notifMissYouAndDateEnabled
                tracker.markNotified(key)
                tracker.updateLastMissYouMillis(uid, p.missYouPulseAtMillis)
                if (enabled && !ActiveChatScreenState.isViewingCoupleChat()) {
                    val sender = p.missYouSenderName?.takeIf { it.isNotBlank() } ?: p.displayName.ifBlank { "Pasangan" }
                    FamilyChatNotificationManager.showCoupleChatMessageNotification(
                        context = applicationContext,
                        senderName = sender,
                        body = "Mengirim peluk hangat & sinyal kangen untukmu. Ketuk untuk balas di Chat Berdua!",
                        timestampMillis = p.missYouPulseAtMillis,
                        isMissYou = true
                    )
                }
            }
        }

        // 3. Cek Kapsul Waktu Alshamira yang sudah mencapai waktu buka
        runCatching {
            val capsuleSnap = db.collection("alshamira_time_capsules")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            val capsules = capsuleSnap.toObjects(
                AlshamiraTimeCapsule::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            for (capsule in capsules) {
                if (capsule.openedByParents) continue
                if (capsule.unlockAtMillis > now) continue
                val key = "capsule_unlock_${capsule.id}"
                if (tracker.hasNotified(key)) continue
                val enabled = prefs == null || prefs.notifLoveAndCapsuleEnabled
                tracker.markNotified(key)
                if (enabled && !ActiveChatScreenState.isViewingRoute("time_capsule")) {
                    FamilyChatNotificationManager.showFamilyEventNotification(
                        context = applicationContext,
                        eventKey = key,
                        moduleKey = "time_capsule",
                        title = "Kapsul Waktu Alshamira Terbuka ✨",
                        body = "Surat \"${capsule.title}\" sudah waktunya dibuka bersama!"
                    )
                }
            }
        }

        // 4. Cek koleksi notifications (Love Corner, Vaksin/Kesehatan Alshamira, & fallback)
        runCatching {
            val notifSnap = db.collection("notifications")
                .whereEqualTo("recipientUid", uid)
                .whereEqualTo("readStatus", "UNREAD")
                .get()
                .await()
            val items = notifSnap.toObjects(
                AppNotification::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            for (item in items) {
                if (item.createdBy == uid) continue
                val key = "notif_${item.id}"
                if (tracker.hasNotified(key)) continue
                val isChatModule = item.moduleKey.equals("couple_chat", ignoreCase = true)
                if (isChatModule && notifiedCoupleChats > 0) {
                    tracker.markNotified(key)
                    continue
                }
                val enabled = prefs == null || FamilyChatNotificationManager.isCategoryEnabled(
                    prefs = prefs,
                    moduleKey = item.moduleKey
                )
                tracker.markNotified(key)
                if (!enabled) continue
                if (item.moduleKey.equals("miss_you", ignoreCase = true)) {
                    if (!ActiveChatScreenState.isViewingCoupleChat()) {
                        FamilyChatNotificationManager.showCoupleChatMessageNotification(
                            context = applicationContext,
                            senderName = item.title,
                            body = item.body,
                            isMissYou = true
                        )
                    }
                } else if (isChatModule || item.moduleKey.equals("date_invite", ignoreCase = true)) {
                    if (!ActiveChatScreenState.isViewingCoupleChat()) {
                        FamilyChatNotificationManager.showCoupleChatMessageNotification(
                            context = applicationContext,
                            senderName = item.title,
                            body = item.body,
                            isMissYou = false
                        )
                    }
                } else {
                    FamilyChatNotificationManager.showFamilyEventNotification(
                        context = applicationContext,
                        eventKey = key,
                        moduleKey = item.moduleKey,
                        title = item.title,
                        body = item.body
                    )
                }
            }
        }

        return Result.success()
    }

    private fun formatChatPreview(chat: CoupleChatMessage): String {
        return when (chat.messageType) {
            ChatMessageType.PHOTO.name -> "📷 Mengirim foto: ${chat.message}"
            ChatMessageType.VOICE.name -> "🎙️ ${chat.message}"
            ChatMessageType.DATE_INVITE.name -> "💌 Ajakan Kencan: ${chat.inviteTitle ?: chat.message}"
            ChatMessageType.DAILY_QUESTION.name -> "💬 Tanya Harian: ${chat.message}"
            ChatMessageType.STICKER.name -> "✨ Stiker: ${chat.message}"
            else -> chat.message
        }
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "olh_periodic_notif_sync"
        private const val IMMEDIATE_WORK_NAME = "olh_immediate_notif_sync"

        fun enqueuePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<FamilySyncNotificationWorker>(
                15,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun enqueueImmediate(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = OneTimeWorkRequestBuilder<FamilySyncNotificationWorker>()
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
