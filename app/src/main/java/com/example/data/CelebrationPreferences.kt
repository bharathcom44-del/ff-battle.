package com.example.data

import android.content.Context

object CelebrationPreferences {
    private const val PREFS_NAME = "ff_battle_celebrations"
    private const val KEY_CLAIMED_PRIZE_TXS = "claimed_prize_tx_ids"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getClaimedPrizeTxIds(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_CLAIMED_PRIZE_TXS, emptySet())?.toSet() ?: emptySet()

    fun markPrizeClaimed(context: Context, txId: String): Set<String> {
        val updated = getClaimedPrizeTxIds(context).toMutableSet().apply { add(txId) }
        prefs(context).edit().putStringSet(KEY_CLAIMED_PRIZE_TXS, updated).apply()
        return updated
    }
}
