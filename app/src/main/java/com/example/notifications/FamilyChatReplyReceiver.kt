package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.example.core.FirestoreProvider
import com.example.data.local.FamilyNotificationTracker
import com.example.data.model.ChatMessageType
import com.example.data.model.CoupleChatMessage
import com.example.data.model.FamilyMember
import com.example.data.remote.DriveBackendClient
import com.example.data.repository.MediaHomeJournalRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class FamilyChatReplyReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REPLY_COUPLE_CHAT) return
        val remoteInput = RemoteInput.getResultsFromIntent(intent) ?: return
        val replyText = remoteInput.getCharSequence(KEY_TEXT_REPLY)
            ?.toString()
            ?.trim()
            ?.take(2000)
            ?.takeIf { it.isNotBlank() }
            ?: return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val user = Firebase.auth.currentUser ?: return@launch
                val uid = user.uid
                val db = FirestoreProvider.getDatabase(appContext)
                val memberSnap = db.collection("family_members").document(uid).get().await()
                val member = memberSnap.toObject(
                    FamilyMember::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: return@launch

                val familyId = member.familyId.ifBlank { return@launch }
                val memberUids = (member.memberUids + uid).distinct()
                val senderName = member.displayName.ifBlank { user.displayName ?: "Pasangan" }
                val roleLabel = member.relationLabel?.takeIf { it.isNotBlank() } ?: "Pasangan"

                val repo = MediaHomeJournalRepository(
                    db = db,
                    auth = Firebase.auth,
                    driveBackend = DriveBackendClient()
                )
                val sendRes = repo.sendCoupleChat(
                    CoupleChatMessage(
                        familyId = familyId,
                        createdBy = uid,
                        memberUids = memberUids,
                        senderName = senderName,
                        senderRoleLabel = roleLabel,
                        message = replyText,
                        messageType = ChatMessageType.TEXT.name,
                        sentAtMillis = System.currentTimeMillis().coerceAtLeast(1L)
                    )
                )
                if (sendRes.isSuccess) {
                    repo.sendFamilyNotification(
                        familyId = familyId,
                        recipientUids = memberUids,
                        title = "Pesan dari $senderName 💕",
                        body = replyText.take(120),
                        moduleKey = "couple_chat",
                        senderName = senderName,
                        messageType = ChatMessageType.TEXT.name
                    )
                    FamilyNotificationTracker(appContext).appendAndGetRecentChatLines(
                        senderName = "Anda",
                        text = replyText,
                        timestampMillis = System.currentTimeMillis()
                    )
                    FamilyChatNotificationManager.showCoupleChatRepliedUpdate(
                        context = appContext,
                        replyText = replyText
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_REPLY_COUPLE_CHAT = "com.sofyan.ourlittlehome.ACTION_REPLY_COUPLE_CHAT"
        const val KEY_TEXT_REPLY = "key_couple_chat_reply"
    }
}
