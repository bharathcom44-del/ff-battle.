package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FFBattleRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified &&
            user.email.equals(INITIAL_ADMIN_EMAIL, ignoreCase = true)
    }

    private fun todayIsoDate(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    // ---- Observations ----

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreError(error) ?: throw error
                if (unwrapped is Exception && auth.currentUser?.uid == userId) {
                    handleFirestoreError(unwrapped, OperationType.GET, "users/$userId")
                }
                throw error
            }

    fun observeTournaments(): Flow<List<Tournament>> =
        db.collection("tournaments")
            .snapshots()
            .map { snap ->
                snap.toObjects(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareBy<Tournament> {
                            when (it.parsedStatus) {
                                TournamentStatus.LIVE -> 0
                                TournamentStatus.UPCOMING -> 1
                                TournamentStatus.COMPLETED -> 2
                            }
                        }.thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreError(error) ?: throw error
                if (unwrapped is Exception && auth.currentUser != null) {
                    handleFirestoreError(unwrapped, OperationType.LIST, "tournaments")
                }
                throw error
            }

    fun observeUserMatches(userId: String): Flow<List<UserMatchEntry>> =
        db.collection("users").document(userId).collection("registrations")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserMatchEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreError(error) ?: throw error
                if (unwrapped is Exception && auth.currentUser?.uid == userId) {
                    handleFirestoreError(unwrapped, OperationType.LIST, "users/$userId/registrations")
                }
                throw error
            }

    fun observeTransactions(userId: String): Flow<List<WalletTransaction>> =
        db.collection("users").document(userId).collection("transactions")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreError(error) ?: throw error
                if (unwrapped is Exception && auth.currentUser?.uid == userId) {
                    handleFirestoreError(unwrapped, OperationType.LIST, "users/$userId/transactions")
                }
                throw error
            }

    fun observeAllPlayers(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreError(error) ?: throw error
                if (unwrapped is Exception && auth.currentUser != null) {
                    handleFirestoreError(unwrapped, OperationType.LIST, "users")
                }
                throw error
            }

    fun observeTournamentRegistrations(tournamentId: String): Flow<List<TournamentRegistration>> =
        db.collection("tournaments").document(tournamentId).collection("registrations")
            .snapshots()
            .map { snap ->
                snap.toObjects(TournamentRegistration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.slotNumber }
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreError(error) ?: throw error
                if (unwrapped is Exception && auth.currentUser != null) {
                    handleFirestoreError(unwrapped, OperationType.LIST, "tournaments/$tournamentId/registrations")
                }
                throw error
            }

    // ---- One-shot reads ----

    suspend fun getRoomCredentials(tournamentId: String): Result<RoomCredentials?> {
        val path = "tournaments/$tournamentId/private/room"
        return try {
            requireUserId()
            val snap = db.collection("tournaments").document(tournamentId)
                .collection("private").document("room")
                .get()
                .await()
            if (!snap.exists()) {
                Result.success(null)
            } else {
                Result.success(
                    snap.toObject(RoomCredentials::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                Result.success(null)
            } else {
                handleFirestoreError(e, OperationType.GET, path)
                Result.failure(e)
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    // ---- Player Profile & Registration ----

    suspend fun createPlayerProfile(
        ign: String,
        ffUid: String,
        teamName: String,
    ): Result<Unit> {
        val cleanIgn = ign.trim()
        val cleanUid = ffUid.trim()
        val cleanTeam = teamName.trim()
        if (cleanIgn.length !in 2..30) {
            return Result.failure(IllegalArgumentException("In-Game Name must be 2 to 30 characters."))
        }
        if (cleanUid.length !in 4..20 || !cleanUid.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Free Fire UID must be 4 to 20 digits."))
        }
        if (cleanTeam.length > 40) {
            return Result.failure(IllegalArgumentException("Team name must be 40 characters or less."))
        }

        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Please sign in with Google first."))
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val role = if (isCurrentUserAdmin()) "admin" else "player"
            val displayName = (user.displayName?.trim()?.take(60)?.takeIf { it.isNotEmpty() }) ?: cleanIgn
            val email = (user.email ?: "").take(120)

            val profilePayload = mutableMapOf<String, Any>(
                "userId" to uid,
                "displayName" to displayName,
                "email" to email,
                "ign" to cleanIgn,
                "ffUid" to cleanUid,
                "role" to role,
                "accountStatus" to "active",
                "walletBalance" to WELCOME_BONUS_COINS,
                "matchesPlayed" to 0L,
                "wins" to 0L,
                "totalKills" to 0L,
                "totalEarned" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (cleanTeam.isNotEmpty()) {
                profilePayload["teamName"] = cleanTeam
            }

            val txRef = db.collection("users").document(uid).collection("transactions").document()
            val txPayload = mapOf(
                "userId" to uid,
                "type" to "WELCOME",
                "direction" to "CREDIT",
                "amount" to WELCOME_BONUS_COINS,
                "title" to "Welcome Bonus Coins",
                "createdAt" to FieldValue.serverTimestamp(),
            )

            val batch = db.batch()
            batch.set(db.collection("users").document(uid), profilePayload)
            batch.set(txRef, txPayload)
            val lbPayload = mutableMapOf<String, Any>(
                "userId" to uid,
                "ign" to cleanIgn,
                "totalEarned" to 0L,
                "totalKills" to 0L,
                "wins" to 0L,
                "matchesPlayed" to 0L,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (cleanTeam.isNotEmpty()) {
                lbPayload["teamName"] = cleanTeam
            }
            batch.set(db.collection("leaderboard").document(uid), lbPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlayerProfile(
        ign: String,
        ffUid: String,
        teamName: String,
    ): Result<Unit> {
        val cleanIgn = ign.trim()
        val cleanUid = ffUid.trim()
        val cleanTeam = teamName.trim()
        if (cleanIgn.length !in 2..30) {
            return Result.failure(IllegalArgumentException("In-Game Name must be 2 to 30 characters."))
        }
        if (cleanUid.length !in 4..20 || !cleanUid.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Free Fire UID must be 4 to 20 digits."))
        }
        if (cleanTeam.length > 40) {
            return Result.failure(IllegalArgumentException("Team name must be 40 characters or less."))
        }
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val userRef = db.collection("users").document(uid)
            val lbRef = db.collection("leaderboard").document(uid)
            val lbExists = try { lbRef.get().await().exists() } catch (_: Exception) { false }
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "ign" to cleanIgn,
                    "ffUid" to cleanUid,
                    "teamName" to cleanTeam,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (lbExists) {
                batch.update(
                    lbRef,
                    mapOf(
                        "ign" to cleanIgn,
                        "teamName" to cleanTeam,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Wallet Daily Bonus ----

    suspend fun claimDailyBonus(profile: UserProfile): Result<Unit> {
        val today = todayIsoDate()
        if (profile.lastBonusDate == today) {
            return Result.failure(IllegalStateException("Daily bonus already claimed today!"))
        }
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val userRef = db.collection("users").document(uid)
            val txRef = userRef.collection("transactions").document()
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "walletBalance" to profile.walletBalance + DAILY_BONUS_COINS,
                    "lastBonusDate" to today,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to "DAILY_BONUS",
                    "direction" to "CREDIT",
                    "amount" to DAILY_BONUS_COINS,
                    "title" to "Daily Check-In Bonus",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Join Tournament (Atomic Batch) ----

    suspend fun joinTournament(
        tournament: Tournament,
        profile: UserProfile,
        teamNameOverride: String,
    ): Result<Long> {
        if (!profile.accountActive) {
            return Result.failure(IllegalStateException("Your account is suspended. Contact admin."))
        }
        if (tournament.parsedStatus != TournamentStatus.UPCOMING) {
            return Result.failure(IllegalStateException("Registration is closed for this tournament."))
        }
        if (tournament.filledSlots >= tournament.maxSlots) {
            return Result.failure(IllegalStateException("Tournament is already full."))
        }
        if (tournament.entryFee > 0L && profile.walletBalance < tournament.entryFee) {
            return Result.failure(
                IllegalStateException("Insufficient coins. Need ${tournament.entryFee} Coins.")
            )
        }

        val cleanTeam = teamNameOverride.trim().ifEmpty { profile.teamName.trim() }.take(40)
        var path = "tournaments/${tournament.id}/registrations"
        return try {
            val uid = requireUserId()
            path = "tournaments/${tournament.id}/registrations/$uid"
            val tournamentRef = db.collection("tournaments").document(tournament.id)
            val regRef = tournamentRef.collection("registrations").document(uid)
            val userRef = db.collection("users").document(uid)
            val userMatchRef = userRef.collection("registrations").document(tournament.id)
            val slotNumber = (tournament.filledSlots + 1L).coerceAtMost(tournament.maxSlots)

            val regPayload = mutableMapOf<String, Any>(
                "userId" to uid,
                "tournamentId" to tournament.id,
                "ign" to profile.ign,
                "ffUid" to profile.ffUid,
                "slotNumber" to slotNumber,
                "kills" to 0L,
                "rank" to 0L,
                "prizeAwarded" to 0L,
                "status" to "JOINED",
                "createdAt" to FieldValue.serverTimestamp(),
            )
            if (cleanTeam.isNotEmpty()) {
                regPayload["teamName"] = cleanTeam
            }

            val userMatchPayload = mapOf(
                "userId" to uid,
                "tournamentId" to tournament.id,
                "tournamentTitle" to tournament.title,
                "mode" to tournament.mode,
                "format" to tournament.format,
                "mapName" to tournament.mapName,
                "entryFee" to tournament.entryFee,
                "prizePool" to tournament.prizePool,
                "scheduleText" to tournament.scheduleText,
                "slotNumber" to slotNumber,
                "matchStatus" to "UPCOMING",
                "kills" to 0L,
                "rank" to 0L,
                "prizeAwarded" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            val batch = db.batch()
            batch.set(regRef, regPayload)
            batch.set(userMatchRef, userMatchPayload)
            batch.update(
                tournamentRef,
                mapOf(
                    "filledSlots" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (tournament.entryFee > 0L) {
                batch.update(
                    userRef,
                    mapOf(
                        "walletBalance" to FieldValue.increment(-tournament.entryFee),
                        "matchesPlayed" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                val txRef = userRef.collection("transactions").document()
                batch.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "ENTRY_FEE",
                        "direction" to "DEBIT",
                        "amount" to tournament.entryFee,
                        "title" to "Joined: ${tournament.title}".take(80),
                        "referenceId" to tournament.id,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
            } else {
                batch.update(
                    userRef,
                    mapOf(
                        "matchesPlayed" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            val lbRef = db.collection("leaderboard").document(uid)
            val lbExists = try { lbRef.get().await().exists() } catch (_: Exception) { false }
            if (lbExists) {
                batch.update(
                    lbRef,
                    mapOf(
                        "matchesPlayed" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(slotNumber)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- Admin: Tournament Management ----

    suspend fun createTournament(
        title: String,
        mode: MatchMode,
        format: MatchFormat,
        mapName: String,
        entryType: EntryType,
        entryFee: Long,
        prizePool: Long,
        perKillPrize: Long,
        maxSlots: Long,
        scheduleText: String,
        rulesText: String,
        scheduledDate: String = "",
    ): Result<Unit> {
        val cleanTitle = title.trim()
        val cleanMap = mapName.trim()
        val cleanSchedule = scheduleText.trim()
        val cleanRules = rulesText.trim()
        val cleanDate = scheduledDate.trim().take(10)
        if (cleanTitle.length !in 3..80) {
            return Result.failure(IllegalArgumentException("Title must be 3 to 80 characters."))
        }
        if (cleanMap.length !in 2..40) {
            return Result.failure(IllegalArgumentException("Map name must be 2 to 40 characters."))
        }
        if (maxSlots !in 2..100) {
            return Result.failure(IllegalArgumentException("Max slots must be between 2 and 100."))
        }
        if (cleanSchedule.length !in 3..50) {
            return Result.failure(IllegalArgumentException("Schedule must be 3 to 50 characters."))
        }
        val effectiveFee = if (entryType == EntryType.FREE) 0L else entryFee.coerceIn(1L, 100000L)

        val path = "tournaments"
        return try {
            val uid = requireUserId()
            val payload = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "mode" to mode.name,
                "format" to format.name,
                "mapName" to cleanMap,
                "entryType" to entryType.name,
                "entryFee" to effectiveFee,
                "prizePool" to prizePool.coerceIn(0L, 1000000L),
                "perKillPrize" to perKillPrize.coerceIn(0L, 100000L),
                "maxSlots" to maxSlots,
                "filledSlots" to 0L,
                "scheduleText" to cleanSchedule,
                "status" to TournamentStatus.UPCOMING.name,
                "roomReleased" to false,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (cleanDate.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) {
                payload["scheduledDate"] = cleanDate
            }
            if (cleanRules.isNotEmpty()) {
                payload["rulesText"] = cleanRules.take(500)
            }
            db.collection(path).document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTournamentStatus(tournamentId: String, status: TournamentStatus): Result<Unit> {
        val path = "tournaments/$tournamentId"
        return try {
            requireUserId()
            db.collection("tournaments").document(tournamentId).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRoomCredentials(
        tournamentId: String,
        roomId: String,
        roomPassword: String,
        note: String,
        releaseToPlayers: Boolean,
    ): Result<Unit> {
        val cleanId = roomId.trim()
        val cleanPass = roomPassword.trim()
        val cleanNote = note.trim()
        if (cleanId.isEmpty() || cleanPass.isEmpty()) {
            return Result.failure(IllegalArgumentException("Both Room ID and Password are required."))
        }
        val path = "tournaments/$tournamentId/private/room"
        return try {
            requireUserId()
            val tRef = db.collection("tournaments").document(tournamentId)
            val roomRef = tRef.collection("private").document("room")
            val roomPayload = mutableMapOf<String, Any>(
                "roomId" to cleanId.take(40),
                "roomPassword" to cleanPass.take(40),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (cleanNote.isNotEmpty()) {
                roomPayload["note"] = cleanNote.take(200)
            }
            val batch = db.batch()
            batch.set(roomRef, roomPayload)
            batch.update(
                tRef,
                mapOf(
                    "roomReleased" to releaseToPlayers,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun publishTournamentWinner(
        tournament: Tournament,
        winnerName: String,
        winnerTeam: String,
        runnerUpName: String,
        mvpName: String,
        winnerReg: TournamentRegistration?,
        winnerKills: Long,
        prizeCoins: Long,
    ): Result<Unit> {
        val cleanWinner = winnerName.trim()
        if (cleanWinner.isEmpty()) {
            return Result.failure(IllegalArgumentException("Winner IGN is required."))
        }
        val path = "tournaments/${tournament.id}"
        return try {
            requireUserId()
            val batch = db.batch()
            val tUpdate = mutableMapOf<String, Any>(
                "status" to TournamentStatus.COMPLETED.name,
                "winnerName" to cleanWinner.take(60),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (winnerTeam.isNotBlank()) tUpdate["winnerTeam"] = winnerTeam.trim().take(60)
            if (runnerUpName.isNotBlank()) tUpdate["runnerUpName"] = runnerUpName.trim().take(60)
            if (mvpName.isNotBlank()) tUpdate["mvpName"] = mvpName.trim().take(60)

            val tRef = db.collection("tournaments").document(tournament.id)
            batch.update(tRef, tUpdate)

            if (winnerReg != null) {
                val safeKills = winnerKills.coerceIn(0L, 100L)
                val safePrize = prizeCoins.coerceIn(0L, 1000000L)
                batch.update(
                    tRef.collection("registrations").document(winnerReg.userId),
                    mapOf(
                        "status" to "WINNER",
                        "rank" to 1L,
                        "kills" to safeKills,
                        "prizeAwarded" to safePrize,
                    )
                )
                val userRef = db.collection("users").document(winnerReg.userId)
                batch.update(
                    userRef.collection("registrations").document(tournament.id),
                    mapOf(
                        "matchStatus" to TournamentStatus.COMPLETED.name,
                        "rank" to 1L,
                        "kills" to safeKills,
                        "prizeAwarded" to safePrize,
                        "winnerName" to cleanWinner.take(60),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                val userStats = mutableMapOf<String, Any>(
                    "wins" to FieldValue.increment(1L),
                    "totalKills" to FieldValue.increment(safeKills),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (safePrize > 0L) {
                    userStats["walletBalance"] = FieldValue.increment(safePrize)
                    userStats["totalEarned"] = FieldValue.increment(safePrize)
                    batch.set(
                        userRef.collection("transactions").document(),
                        mapOf(
                            "userId" to winnerReg.userId,
                            "type" to "PRIZE",
                            "direction" to "CREDIT",
                            "amount" to safePrize,
                            "title" to "Winner: ${tournament.title}".take(80),
                            "referenceId" to tournament.id,
                            "createdAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                batch.update(userRef, userStats)
                val lbRef = db.collection("leaderboard").document(winnerReg.userId)
                val lbExists = try { lbRef.get().await().exists() } catch (_: Exception) { false }
                if (lbExists) {
                    val lbUpdate = mutableMapOf<String, Any>(
                        "wins" to FieldValue.increment(1L),
                        "totalKills" to FieldValue.increment(safeKills),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    if (safePrize > 0L) {
                        lbUpdate["totalEarned"] = FieldValue.increment(safePrize)
                    }
                    batch.update(lbRef, lbUpdate)
                } else {
                    val userSnap = try { userRef.get().await() } catch (_: Exception) { null }
                    val baseWins = userSnap?.getLong("wins") ?: 0L
                    val baseKills = userSnap?.getLong("totalKills") ?: 0L
                    val baseEarned = userSnap?.getLong("totalEarned") ?: 0L
                    val baseMatches = userSnap?.getLong("matchesPlayed") ?: 1L
                    val lbPayload = mutableMapOf<String, Any>(
                        "userId" to winnerReg.userId,
                        "ign" to (userSnap?.getString("ign") ?: winnerReg.ign).take(30),
                        "totalEarned" to (baseEarned + safePrize),
                        "totalKills" to (baseKills + safeKills),
                        "wins" to (baseWins + 1L),
                        "matchesPlayed" to baseMatches.coerceAtLeast(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    val team = (userSnap?.getString("teamName") ?: winnerReg.teamName).trim().take(40)
                    if (team.isNotEmpty()) lbPayload["teamName"] = team
                    batch.set(lbRef, lbPayload)
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTournament(tournamentId: String): Result<Unit> {
        val path = "tournaments/$tournamentId"
        return try {
            requireUserId()
            db.collection("tournaments").document(tournamentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Admin: Player Management ----

    suspend fun adjustPlayerCoins(
        player: UserProfile,
        amount: Long,
        credit: Boolean,
        reason: String,
    ): Result<Unit> {
        if (amount <= 0L || amount > 1000000L) {
            return Result.failure(IllegalArgumentException("Amount must be between 1 and 1,000,000."))
        }
        if (!credit && player.walletBalance < amount) {
            return Result.failure(IllegalArgumentException("Player only has ${player.walletBalance} Coins."))
        }
        val path = "users/${player.userId}"
        return try {
            requireUserId()
            val userRef = db.collection("users").document(player.userId)
            val delta = if (credit) amount else -amount
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "walletBalance" to FieldValue.increment(delta),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                userRef.collection("transactions").document(),
                mapOf(
                    "userId" to player.userId,
                    "type" to if (credit) "ADMIN_CREDIT" else "ADMIN_DEBIT",
                    "direction" to if (credit) "CREDIT" else "DEBIT",
                    "amount" to amount,
                    "title" to reason.trim().ifEmpty {
                        if (credit) "Admin Coin Credit" else "Admin Coin Adjustment"
                    }.take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setPlayerStatus(playerId: String, active: Boolean): Result<Unit> {
        val path = "users/$playerId"
        return try {
            requireUserId()
            db.collection("users").document(playerId).update(
                mapOf(
                    "accountStatus" to if (active) "active" else "banned",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Owner Payment Config (UPI ID + QR Scanner + Master Toggles) ----

    fun observePaymentConfig(): Flow<PaymentConfig?> =
        db.collection("appConfig").document("payment")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(PaymentConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreError(error) ?: throw error
                if (unwrapped is Exception && auth.currentUser != null) {
                    handleFirestoreError(unwrapped, OperationType.GET, "appConfig/payment")
                }
                throw error
            }

    suspend fun savePaymentConfig(
        upiId: String,
        payeeName: String,
        qrBase64: String,
        instructions: String,
        minDeposit: Long,
        maxDeposit: Long,
        minWithdraw: Long,
        maxWithdraw: Long,
        paymentsEnabled: Boolean,
        withdrawEnabled: Boolean,
        dailyBonusEnabled: Boolean,
    ): Result<Unit> {
        val cleanUpi = upiId.trim()
        val cleanPayee = payeeName.trim()
        val cleanNote = instructions.trim()
        if (cleanUpi.isNotEmpty() && !isValidUpiIdFormat(cleanUpi)) {
            return Result.failure(IllegalArgumentException("Enter a valid UPI ID (e.g. name@upi)."))
        }
        if (cleanPayee.isEmpty() || cleanPayee.length > 60) {
            return Result.failure(IllegalArgumentException("Payee name is required (max 60 chars)."))
        }
        if (minDeposit !in 1L..100000L || maxDeposit < minDeposit || maxDeposit > 1000000L) {
            return Result.failure(IllegalArgumentException("Enter valid min and max deposit limits."))
        }
        if (minWithdraw !in 1L..100000L || maxWithdraw < minWithdraw || maxWithdraw > 1000000L) {
            return Result.failure(IllegalArgumentException("Enter valid min and max withdraw limits."))
        }
        if (qrBase64.length > 450000) {
            return Result.failure(IllegalArgumentException("QR image is too large."))
        }
        val path = "appConfig/payment"
        return try {
            val uid = requireUserId()
            val payload = mutableMapOf<String, Any>(
                "upiId" to cleanUpi.take(100),
                "payeeName" to cleanPayee,
                "minDeposit" to minDeposit,
                "maxDeposit" to maxDeposit,
                "minWithdraw" to minWithdraw,
                "maxWithdraw" to maxWithdraw,
                "paymentsEnabled" to paymentsEnabled,
                "withdrawEnabled" to withdrawEnabled,
                "dailyBonusEnabled" to dailyBonusEnabled,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (qrBase64.isNotBlank()) payload["qrBase64"] = qrBase64
            if (cleanNote.isNotBlank()) payload["instructions"] = cleanNote.take(300)
            db.collection("appConfig").document("payment").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- UPI Payment Verification Requests ----

    fun observeMyPaymentRequests(userId: String): Flow<List<PaymentRequest>> =
        db.collection("paymentRequests")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(PaymentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreError(error) ?: throw error
                if (unwrapped is Exception && auth.currentUser?.uid == userId) {
                    handleFirestoreError(unwrapped, OperationType.LIST, "paymentRequests")
                }
                throw error
            }

    fun observeAllPaymentRequests(): Flow<List<PaymentRequest>> =
        db.collection("paymentRequests")
            .snapshots()
            .map { snap ->
                snap.toObjects(PaymentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareBy<PaymentRequest> {
                            when (it.parsedStatus) {
                                PaymentRequestStatus.PENDING -> 0
                                PaymentRequestStatus.APPROVED -> 1
                                PaymentRequestStatus.REJECTED -> 2
                            }
                        }.thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreError(error) ?: throw error
                if (unwrapped is Exception && auth.currentUser != null) {
                    handleFirestoreError(unwrapped, OperationType.LIST, "paymentRequests")
                }
                throw error
            }

    suspend fun submitPaymentRequest(
        profile: UserProfile,
        amount: Long,
        utrNumber: String,
        payerUpi: String,
        config: PaymentConfig?,
    ): Result<Unit> {
        val cleanUtr = utrNumber.trim().replace(" ", "")
        val cleanPayer = payerUpi.trim()
        val minAmt = config?.minDeposit ?: 10L
        val maxAmt = config?.maxDeposit ?: 100000L
        if (config != null && !config.paymentsEnabled) {
            return Result.failure(IllegalStateException("Payments are currently paused by the owner."))
        }
        if (amount !in minAmt..maxAmt) {
            return Result.failure(IllegalArgumentException("Amount must be between $minAmt and $maxAmt."))
        }
        if (cleanUtr.length !in 6..32) {
            return Result.failure(IllegalArgumentException("Enter a valid 6–32 character UTR / Reference ID."))
        }
        val path = "paymentRequests"
        return try {
            val uid = requireUserId()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "ign" to profile.ign,
                "ffUid" to profile.ffUid,
                "email" to profile.email,
                "amount" to amount,
                "utrNumber" to cleanUtr,
                "status" to PaymentRequestStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (cleanPayer.isNotBlank()) {
                payload["payerUpi"] = cleanPayer.take(100)
            }
            db.collection(path).document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun approvePaymentRequest(
        request: PaymentRequest,
        adminNote: String,
    ): Result<Unit> {
        if (request.parsedStatus != PaymentRequestStatus.PENDING) {
            return Result.failure(IllegalStateException("Request is already processed."))
        }
        val path = "paymentRequests/${request.id}"
        return try {
            requireUserId()
            val batch = db.batch()
            val reqUpdate = mutableMapOf<String, Any>(
                "status" to PaymentRequestStatus.APPROVED.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (adminNote.isNotBlank()) reqUpdate["adminNote"] = adminNote.trim().take(200)
            batch.update(db.collection("paymentRequests").document(request.id), reqUpdate)

            val userRef = db.collection("users").document(request.userId)
            batch.update(
                userRef,
                mapOf(
                    "walletBalance" to FieldValue.increment(request.amount),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                userRef.collection("transactions").document(),
                mapOf(
                    "userId" to request.userId,
                    "type" to "DEPOSIT",
                    "direction" to "CREDIT",
                    "amount" to request.amount,
                    "title" to "UPI Verified (UTR ${request.utrNumber.takeLast(6)})".take(80),
                    "referenceId" to request.id,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectPaymentRequest(
        request: PaymentRequest,
        adminNote: String,
    ): Result<Unit> {
        if (request.parsedStatus != PaymentRequestStatus.PENDING) {
            return Result.failure(IllegalStateException("Request is already processed."))
        }
        val path = "paymentRequests/${request.id}"
        return try {
            requireUserId()
            val update = mutableMapOf<String, Any>(
                "status" to PaymentRequestStatus.REJECTED.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (adminNote.isNotBlank()) update["adminNote"] = adminNote.trim().take(200)
            db.collection("paymentRequests").document(request.id).update(update).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Player UPI Withdrawal Requests ----

    fun observeMyWithdrawRequests(userId: String): Flow<List<WithdrawRequest>> =
        db.collection("withdrawRequests")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(WithdrawRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreError(error) ?: throw error
                if (unwrapped is Exception && auth.currentUser?.uid == userId) {
                    handleFirestoreError(unwrapped, OperationType.LIST, "withdrawRequests")
                }
                throw error
            }

    fun observeAllWithdrawRequests(): Flow<List<WithdrawRequest>> =
        db.collection("withdrawRequests")
            .snapshots()
            .map { snap ->
                snap.toObjects(WithdrawRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareBy<WithdrawRequest> {
                            when (it.parsedStatus) {
                                WithdrawStatus.PENDING -> 0
                                WithdrawStatus.PAID -> 1
                                WithdrawStatus.REJECTED -> 2
                            }
                        }.thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreError(error) ?: throw error
                if (unwrapped is Exception && auth.currentUser != null) {
                    handleFirestoreError(unwrapped, OperationType.LIST, "withdrawRequests")
                }
                throw error
            }

    suspend fun submitWithdrawRequest(
        profile: UserProfile,
        amount: Long,
        upiId: String,
        accountName: String,
        config: PaymentConfig?,
    ): Result<Unit> {
        val cleanUpi = upiId.trim()
        val cleanName = accountName.trim()
        val minW = config?.minWithdraw ?: 50L
        val maxW = config?.maxWithdraw ?: 5000L
        if (!profile.accountActive) {
            return Result.failure(IllegalStateException("Your account is suspended. Contact owner."))
        }
        if (config != null && !config.withdrawEnabled) {
            return Result.failure(IllegalStateException("Withdrawals are temporarily paused by the owner."))
        }
        if (amount !in minW..maxW) {
            return Result.failure(IllegalArgumentException("Withdrawal amount must be between $minW and $maxW."))
        }
        if (profile.walletBalance < amount) {
            return Result.failure(IllegalArgumentException("Insufficient coins. Available: ${profile.walletBalance}."))
        }
        if (!isValidUpiIdFormat(cleanUpi)) {
            return Result.failure(IllegalArgumentException("Enter a valid UPI ID (e.g. yourname@ybl)."))
        }
        val path = "withdrawRequests"
        return try {
            val uid = requireUserId()
            val reqRef = db.collection(path).document()
            val userRef = db.collection("users").document(uid)
            val txRef = userRef.collection("transactions").document()

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "ign" to profile.ign,
                "ffUid" to profile.ffUid,
                "email" to profile.email,
                "amount" to amount,
                "upiId" to cleanUpi.take(100),
                "status" to WithdrawStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (cleanName.isNotBlank()) {
                payload["accountName"] = cleanName.take(60)
            }

            val batch = db.batch()
            batch.set(reqRef, payload)
            batch.update(
                userRef,
                mapOf(
                    "walletBalance" to FieldValue.increment(-amount),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to "WITHDRAW",
                    "direction" to "DEBIT",
                    "amount" to amount,
                    "title" to "Withdraw to $cleanUpi".take(80),
                    "referenceId" to reqRef.id,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markWithdrawPaid(
        request: WithdrawRequest,
        payoutUtr: String,
        adminNote: String,
    ): Result<Unit> {
        if (request.parsedStatus != WithdrawStatus.PENDING) {
            return Result.failure(IllegalStateException("Request is already processed."))
        }
        val path = "withdrawRequests/${request.id}"
        return try {
            requireUserId()
            val update = mutableMapOf<String, Any>(
                "status" to WithdrawStatus.PAID.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (payoutUtr.isNotBlank()) update["payoutUtr"] = payoutUtr.trim().take(40)
            if (adminNote.isNotBlank()) update["adminNote"] = adminNote.trim().take(200)
            db.collection("withdrawRequests").document(request.id).update(update).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectWithdrawAndRefund(
        request: WithdrawRequest,
        adminNote: String,
    ): Result<Unit> {
        if (request.parsedStatus != WithdrawStatus.PENDING) {
            return Result.failure(IllegalStateException("Request is already processed."))
        }
        val path = "withdrawRequests/${request.id}"
        return try {
            requireUserId()
            val batch = db.batch()
            val reqUpdate = mutableMapOf<String, Any>(
                "status" to WithdrawStatus.REJECTED.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (adminNote.isNotBlank()) reqUpdate["adminNote"] = adminNote.trim().take(200)
            batch.update(db.collection("withdrawRequests").document(request.id), reqUpdate)

            val userRef = db.collection("users").document(request.userId)
            batch.update(
                userRef,
                mapOf(
                    "walletBalance" to FieldValue.increment(request.amount),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                userRef.collection("transactions").document(),
                mapOf(
                    "userId" to request.userId,
                    "type" to "REFUND",
                    "direction" to "CREDIT",
                    "amount" to request.amount,
                    "title" to "Withdrawal Refunded (${request.upiId})".take(80),
                    "referenceId" to request.id,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Global Leaderboard ----

    fun observeLeaderboard(metric: LeaderboardMetric): Flow<List<LeaderboardEntry>> =
        db.collection("leaderboard")
            .orderBy(metric.firestoreField, Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { snap ->
                snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreError(error) ?: throw error
                if (unwrapped is Exception && auth.currentUser != null) {
                    handleFirestoreError(unwrapped, OperationType.LIST, "leaderboard")
                }
                throw error
            }

    suspend fun ensureMyLeaderboardEntry(profile: UserProfile): Result<Unit> {
        val path = "leaderboard/${profile.userId}"
        return try {
            val uid = requireUserId()
            if (uid != profile.userId) return Result.success(Unit)
            val lbRef = db.collection("leaderboard").document(uid)
            val snap = lbRef.get().await()
            if (!snap.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "ign" to profile.ign.take(30),
                    "totalEarned" to if (isCurrentUserAdmin()) profile.totalEarned else 0L,
                    "totalKills" to if (isCurrentUserAdmin()) profile.totalKills else 0L,
                    "wins" to if (isCurrentUserAdmin()) profile.wins else 0L,
                    "matchesPlayed" to if (isCurrentUserAdmin()) profile.matchesPlayed else 0L,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (profile.teamName.isNotBlank()) {
                    payload["teamName"] = profile.teamName.trim().take(40)
                }
                lbRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncAllPlayersToLeaderboard(): Result<Int> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(IllegalStateException("Only the admin can sync leaderboard stats."))
        }
        val path = "leaderboard"
        return try {
            requireUserId()
            val usersSnap = db.collection("users").get().await()
            val players = usersSnap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            var count = 0
            players.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { p ->
                    val targetUid = p.userId.ifBlank { p.id }
                    if (targetUid.isBlank() || p.ign.trim().length < 2) return@forEach
                    val payload = mutableMapOf<String, Any>(
                        "userId" to targetUid,
                        "ign" to p.ign.trim().take(30),
                        "totalEarned" to p.totalEarned.coerceIn(0L, 100000000L),
                        "totalKills" to p.totalKills.coerceIn(0L, 1000000L),
                        "wins" to p.wins.coerceIn(0L, 100000L),
                        "matchesPlayed" to p.matchesPlayed.coerceIn(0L, 100000L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    if (p.teamName.isNotBlank()) {
                        payload["teamName"] = p.teamName.trim().take(40)
                    }
                    batch.set(db.collection("leaderboard").document(targetUid), payload)
                    count++
                }
                batch.commit().await()
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- FCM Token Storage ----

    suspend fun registerFcmToken(token: String): Result<Unit> {
        val cleanToken = token.trim()
        if (cleanToken.length < 16) return Result.success(Unit)
        var path = "users/unknown/fcmTokens"
        return try {
            val uid = requireUserId()
            val tokenDocId = com.example.notifications.FFBattleMessagingService.hashTokenId(cleanToken)
            path = "users/$uid/fcmTokens/$tokenDocId"
            db.collection("users").document(uid)
                .collection("fcmTokens").document(tokenDocId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "token" to cleanToken.take(512),
                        "platform" to "android",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- Live Spectator Score Tracker ----

    fun observeLiveScores(tournamentId: String): Flow<List<LiveScoreEntry>> =
        db.collection("tournaments").document(tournamentId).collection("liveScores")
            .snapshots()
            .map { snap ->
                snap.toObjects(LiveScoreEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreError(error) ?: throw error
                if (unwrapped is Exception && auth.currentUser != null) {
                    handleFirestoreError(unwrapped, OperationType.LIST, "tournaments/$tournamentId/liveScores")
                }
                throw error
            }

    suspend fun upsertLiveScore(
        tournamentId: String,
        entryId: String?,
        playerUid: String,
        ign: String,
        teamName: String,
        slotNumber: Long,
        kills: Long,
        survivalRank: Long,
        aliveStatus: AliveStatus,
    ): Result<Unit> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(IllegalStateException("Only the owner admin can update live scores."))
        }
        val cleanIgn = ign.trim()
        if (cleanIgn.length !in 2..30) {
            return Result.failure(IllegalArgumentException("IGN must be 2 to 30 characters."))
        }
        val cleanTeam = teamName.trim().take(40)
        val safeSlot = slotNumber.coerceIn(1L, 100L)
        val safeKills = kills.coerceIn(0L, 100L)
        val safeRank = survivalRank.coerceIn(0L, 100L)
        val points = computeBattlePoints(safeKills, safeRank, aliveStatus)
        val colRef = db.collection("tournaments").document(tournamentId).collection("liveScores")
        val docRef = if (!entryId.isNullOrBlank()) colRef.document(entryId) else colRef.document()
        val path = "tournaments/$tournamentId/liveScores/${docRef.id}"
        return try {
            requireUserId()
            val payload = mutableMapOf<String, Any>(
                "tournamentId" to tournamentId,
                "ign" to cleanIgn,
                "slotNumber" to safeSlot,
                "kills" to safeKills,
                "survivalRank" to safeRank,
                "aliveStatus" to aliveStatus.name,
                "points" to points,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (playerUid.isNotBlank()) payload["playerUid"] = playerUid.take(128)
            if (cleanTeam.isNotEmpty()) payload["teamName"] = cleanTeam
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun seedLiveScoresFromRegistrations(tournamentId: String): Result<Int> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(IllegalStateException("Only the owner admin can import live entries."))
        }
        val path = "tournaments/$tournamentId/liveScores"
        return try {
            requireUserId()
            val tRef = db.collection("tournaments").document(tournamentId)
            val regSnap = tRef.collection("registrations").get().await()
            val regs = regSnap.toObjects(TournamentRegistration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (regs.isEmpty()) {
                return Result.success(0)
            }
            val existingIds = tRef.collection("liveScores").get().await().documents.map { it.id }.toSet()
            var added = 0
            val toAdd = regs.filter { it.userId.isNotBlank() && it.userId !in existingIds }
            toAdd.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { reg ->
                    val status = when {
                        reg.status.equals("WINNER", ignoreCase = true) -> AliveStatus.WINNER
                        else -> AliveStatus.ALIVE
                    }
                    val payload = mutableMapOf<String, Any>(
                        "tournamentId" to tournamentId,
                        "playerUid" to reg.userId.take(128),
                        "ign" to reg.ign.trim().take(30).ifEmpty { "Player" },
                        "slotNumber" to reg.slotNumber.coerceIn(1L, 100L),
                        "kills" to reg.kills.coerceIn(0L, 100L),
                        "survivalRank" to reg.rank.coerceIn(0L, 100L),
                        "aliveStatus" to status.name,
                        "points" to computeBattlePoints(reg.kills, reg.rank, status),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    if (reg.teamName.isNotBlank()) {
                        payload["teamName"] = reg.teamName.trim().take(40)
                    }
                    batch.set(tRef.collection("liveScores").document(reg.userId), payload)
                    added++
                }
                batch.commit().await()
            }
            Result.success(added)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLiveScore(tournamentId: String, entryId: String): Result<Unit> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(IllegalStateException("Only the owner admin can remove live entries."))
        }
        val path = "tournaments/$tournamentId/liveScores/$entryId"
        return try {
            requireUserId()
            db.collection("tournaments").document(tournamentId)
                .collection("liveScores").document(entryId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
