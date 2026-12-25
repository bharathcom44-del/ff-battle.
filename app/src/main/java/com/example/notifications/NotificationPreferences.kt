package com.example.notifications

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.messaging.messaging

object NotificationPreferences {
    private const val PREFS_NAME = "ff_battle_notifications"
    private const val KEY_ALERTS_ENABLED = "alerts_enabled"
    private const val KEY_ALERTED_ROOMS = "alerted_rooms"
    private const val KEY_FCM_TOKEN = "fcm_token"

    const val GLOBAL_ALERTS_TOPIC = "tournament_alerts"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isAlertsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ALERTS_ENABLED, true)

    fun setAlertsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ALERTS_ENABLED, enabled).apply()
        updateGlobalTopicSubscription(enabled)
    }

    fun hasAlertedRoomRelease(context: Context, tournamentId: String): Boolean {
        val alerted = prefs(context).getStringSet(KEY_ALERTED_ROOMS, emptySet()) ?: emptySet()
        return alerted.contains(tournamentId)
    }

    fun markRoomReleaseAlerted(context: Context, tournamentId: String) {
        val current = prefs(context).getStringSet(KEY_ALERTED_ROOMS, emptySet())?.toMutableSet()
            ?: mutableSetOf()
        current.add(tournamentId)
        prefs(context).edit().putStringSet(KEY_ALERTED_ROOMS, current).apply()
    }

    fun saveCachedToken(context: Context, token: String) {
        prefs(context).edit().putString(KEY_FCM_TOKEN, token).apply()
    }

    fun getCachedToken(context: Context): String? =
        prefs(context).getString(KEY_FCM_TOKEN, null)

    fun tournamentTopic(tournamentId: String): String {
        val sanitized = tournamentId.replace(Regex("[^a-zA-Z0-9\\-_.~%]"), "_").take(80)
        return "tournament_$sanitized"
    }

    fun updateGlobalTopicSubscription(enabled: Boolean) {
        try {
            val messaging = Firebase.messaging
            if (enabled) {
                messaging.subscribeToTopic(GLOBAL_ALERTS_TOPIC)
            } else {
                messaging.unsubscribeFromTopic(GLOBAL_ALERTS_TOPIC)
            }
        } catch (e: Exception) {
            Log.w("FCM", "Topic subscription update skipped: ${e.message}")
        }
    }

    fun subscribeToTournamentTopic(tournamentId: String) {
        try {
            Firebase.messaging.subscribeToTopic(tournamentTopic(tournamentId))
        } catch (e: Exception) {
            Log.w("FCM", "Tournament topic subscribe skipped: ${e.message}")
        }
    }

    fun unsubscribeFromTournamentTopic(tournamentId: String) {
        try {
            Firebase.messaging.unsubscribeFromTopic(tournamentTopic(tournamentId))
        } catch (e: Exception) {
            Log.w("FCM", "Tournament topic unsubscribe skipped: ${e.message}")
        }
    }
}
