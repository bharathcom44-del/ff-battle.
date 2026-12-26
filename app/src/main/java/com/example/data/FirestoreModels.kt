package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class MatchMode(val label: String) {
    BR("Battle Royale"),
    CS("Clash Squad"),
    ;

    companion object {
        fun fromRaw(raw: String?): MatchMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BR
    }
}

enum class MatchFormat(val label: String) {
    SOLO("Solo"),
    DUO("Duo"),
    SQUAD("Squad"),
    ;

    companion object {
        fun fromRaw(raw: String?): MatchFormat =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SQUAD
    }
}

enum class EntryType(val label: String) {
    FREE("Free"),
    PAID("Paid"),
    ;

    companion object {
        fun fromRaw(raw: String?): EntryType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FREE
    }
}

enum class TournamentStatus(val label: String) {
    UPCOMING("Upcoming"),
    LIVE("Live"),
    COMPLETED("Completed"),
    ;

    companion object {
        fun fromRaw(raw: String?): TournamentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UPCOMING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val ign: String = "",
    val ffUid: String = "",
    val teamName: String = "",
    val role: String = "player",
    val accountStatus: String = "active",
    val walletBalance: Long = 0L,
    val matchesPlayed: Long = 0L,
    val wins: Long = 0L,
    val totalKills: Long = 0L,
    val totalEarned: Long = 0L,
    val lastBonusDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val effectiveAdmin: Boolean
        get() = role.equals("admin", ignoreCase = true)

    val accountActive: Boolean
        get() = accountStatus.equals("active", ignoreCase = true)
}

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "DEPOSIT",
    val direction: String = "CREDIT",
    val amount: Long = 0L,
    val title: String = "",
    val referenceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Tournament(
    @DocumentId val id: String = "",
    val title: String = "",
    val mode: String = "BR",
    val format: String = "SQUAD",
    val mapName: String = "Bermuda",
    val entryType: String = "FREE",
    val entryFee: Long = 0L,
    val prizePool: Long = 0L,
    val perKillPrize: Long = 0L,
    val maxSlots: Long = 48L,
    val filledSlots: Long = 0L,
    val scheduleText: String = "",
    val scheduledDate: String = "",
    val status: String = "UPCOMING",
    val rulesText: String = "",
    val roomReleased: Boolean = false,
    val winnerName: String = "",
    val winnerTeam: String = "",
    val runnerUpName: String = "",
    val mvpName: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedMode: MatchMode get() = MatchMode.fromRaw(mode)
    val parsedFormat: MatchFormat get() = MatchFormat.fromRaw(format)
    val parsedEntryType: EntryType get() = EntryType.fromRaw(entryType)
    val parsedStatus: TournamentStatus get() = TournamentStatus.fromRaw(status)
    val remainingSlots: Long get() = (maxSlots - filledSlots).coerceAtLeast(0L)

    /**
     * Resolves an ISO `yyyy-MM-dd` date for calendar grouping.
     * Uses explicit [scheduledDate] if valid, otherwise infers from [scheduleText] or creation time.
     */
    fun effectiveScheduledDate(): String {
        val raw = scheduledDate.trim()
        if (raw.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) return raw

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        val lower = scheduleText.lowercase(Locale.US)
        return when {
            "tomorrow" in lower -> {
                cal.add(Calendar.DAY_OF_YEAR, 1)
                sdf.format(cal.time)
            }
            "today" in lower || "tonight" in lower || "now" in lower -> {
                sdf.format(cal.time)
            }
            createdAt != null -> {
                sdf.format(Date(createdAt.toDate().time))
            }
            else -> sdf.format(cal.time)
        }
    }
}

@Keep
@IgnoreExtraProperties
data class RoomCredentials(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val roomPassword: String = "",
    val note: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TournamentRegistration(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tournamentId: String = "",
    val ign: String = "",
    val ffUid: String = "",
    val teamName: String = "",
    val slotNumber: Long = 1L,
    val kills: Long = 0L,
    val rank: Long = 0L,
    val prizeAwarded: Long = 0L,
    val status: String = "JOINED",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserMatchEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tournamentId: String = "",
    val tournamentTitle: String = "",
    val mode: String = "BR",
    val format: String = "SQUAD",
    val mapName: String = "",
    val entryFee: Long = 0L,
    val prizePool: Long = 0L,
    val scheduleText: String = "",
    val slotNumber: Long = 1L,
    val matchStatus: String = "UPCOMING",
    val kills: Long = 0L,
    val rank: Long = 0L,
    val prizeAwarded: Long = 0L,
    val winnerName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedStatus: TournamentStatus get() = TournamentStatus.fromRaw(matchStatus)
    val parsedMode: MatchMode get() = MatchMode.fromRaw(mode)
    val parsedFormat: MatchFormat get() = MatchFormat.fromRaw(format)
}

enum class PaymentRequestStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    ;

    companion object {
        fun fromRaw(raw: String?): PaymentRequestStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class PaymentConfig(
    @DocumentId val id: String = "",
    val upiId: String = "",
    val payeeName: String = "",
    val qrBase64: String = "",
    val instructions: String = "",
    val minDeposit: Long = 10L,
    val maxDeposit: Long = 10000L,
    val minWithdraw: Long = 50L,
    val maxWithdraw: Long = 5000L,
    val coinValueInr: Long = 1L,
    val paymentsEnabled: Boolean = true,
    val withdrawEnabled: Boolean = true,
    val dailyBonusEnabled: Boolean = false,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val configured: Boolean
        get() = upiId.isNotBlank() || qrBase64.isNotBlank()

    val effectiveCoinValueInr: Long
        get() = coinValueInr.coerceIn(1L, 1000L)
}

@Keep
@IgnoreExtraProperties
data class PaymentRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ign: String = "",
    val ffUid: String = "",
    val email: String = "",
    val amount: Long = 0L,
    val utrNumber: String = "",
    val payerUpi: String = "",
    val status: String = "PENDING",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedStatus: PaymentRequestStatus
        get() = PaymentRequestStatus.fromRaw(status)
}

enum class WithdrawStatus(val label: String) {
    PENDING("Pending"),
    PAID("Paid"),
    REJECTED("Rejected"),
    ;

    companion object {
        fun fromRaw(raw: String?): WithdrawStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class WithdrawRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ign: String = "",
    val ffUid: String = "",
    val email: String = "",
    val amount: Long = 0L,
    val upiId: String = "",
    val accountName: String = "",
    val status: String = "PENDING",
    val payoutUtr: String = "",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedStatus: WithdrawStatus
        get() = WithdrawStatus.fromRaw(status)
}

enum class LeaderboardMetric(val label: String, val firestoreField: String, val unit: String) {
    WINNINGS("Winnings", "totalEarned", "Coins"),
    KILLS("Kills", "totalKills", "Kills"),
    WINS("Wins", "wins", "Wins"),
}

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ign: String = "",
    val teamName: String = "",
    val totalEarned: Long = 0L,
    val totalKills: Long = 0L,
    val wins: Long = 0L,
    val matchesPlayed: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun scoreFor(metric: LeaderboardMetric): Long = when (metric) {
        LeaderboardMetric.WINNINGS -> totalEarned
        LeaderboardMetric.KILLS -> totalKills
        LeaderboardMetric.WINS -> wins
    }
}

enum class AliveStatus(val label: String) {
    ALIVE("Alive"),
    ELIMINATED("Eliminated"),
    WINNER("Booyah!"),
    ;

    companion object {
        fun fromRaw(raw: String?): AliveStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ALIVE
    }
}

enum class SpectatorSort(val label: String) {
    RANK("Survival"),
    KILLS("Kills"),
    POINTS("Points"),
}

@Keep
@IgnoreExtraProperties
data class LiveScoreEntry(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val playerUid: String = "",
    val ign: String = "",
    val teamName: String = "",
    val slotNumber: Long = 1L,
    val kills: Long = 0L,
    val survivalRank: Long = 0L,
    val aliveStatus: String = "ALIVE",
    val points: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedAliveStatus: AliveStatus
        get() = AliveStatus.fromRaw(aliveStatus)
}

/**
 * Standard Free Fire esports point formula: placement points + 1 pt per elimination.
 */
fun computeBattlePoints(kills: Long, survivalRank: Long, status: AliveStatus): Long {
    val placementPts = when {
        status == AliveStatus.WINNER || survivalRank == 1L -> 12L
        survivalRank == 2L -> 9L
        survivalRank == 3L -> 8L
        survivalRank == 4L -> 7L
        survivalRank == 5L -> 6L
        survivalRank == 6L -> 5L
        survivalRank == 7L -> 4L
        survivalRank == 8L -> 3L
        survivalRank == 9L -> 2L
        survivalRank == 10L -> 1L
        else -> 0L
    }
    return (placementPts + kills.coerceAtLeast(0L)).coerceIn(0L, 10000L)
}

const val INITIAL_ADMIN_EMAIL = "bharatchourasiya920@gmail.com"
const val WELCOME_BONUS_COINS = 0L
const val DAILY_BONUS_COINS = 0L
const val DEFAULT_COIN_VALUE_INR = 1L
