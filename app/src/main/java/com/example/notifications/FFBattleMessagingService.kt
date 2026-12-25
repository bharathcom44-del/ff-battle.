package com.example.notifications

import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import java.security.MessageDigest

class FFBattleMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        NotificationPreferences.saveCachedToken(applicationContext, token)
        persistTokenForCurrentUser(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        if (!NotificationPreferences.isAlertsEnabled(applicationContext)) return

        val data = message.data
        val tournamentId = data["tournamentId"]
        val title = message.notification?.title
            ?: data["title"]
            ?: "FF Battle Room Alert"
        val body = message.notification?.body
            ?: data["body"]
            ?: data["roomSchedule"]?.let { "Room ID & Password release update: $it" }
            ?: "Open FF Battle to view your tournament Room ID & Password."

        RoomNotificationHelper.showRoomAlert(
            context = applicationContext,
            title = title,
            body = body,
            tournamentId = tournamentId,
        )
    }

    private fun persistTokenForCurrentUser(token: String) {
        val uid = Firebase.auth.currentUser?.uid ?: return
        try {
            val databaseId = getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            val tokenDocId = hashTokenId(token)
            db.collection("users").document(uid)
                .collection("fcmTokens").document(tokenDocId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "token" to token.take(512),
                        "platform" to "android",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
        } catch (e: Exception) {
            Log.w("FCM", "Unable to store FCM token right now: ${e.message}")
        }
    }

    companion object {
        fun hashTokenId(token: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(token.toByteArray(Charsets.UTF_8))
            return digest.take(16).joinToString("") { "%02x".format(it) }
        }
    }
}
