package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.EntryType
import com.example.data.FFBattleRepository
import com.example.data.INITIAL_ADMIN_EMAIL
import com.example.data.LeaderboardEntry
import com.example.data.LeaderboardMetric
import com.example.data.MatchFormat
import com.example.data.MatchMode
import com.example.data.RoomCredentials
import com.example.data.Tournament
import com.example.data.TournamentRegistration
import com.example.data.TournamentStatus
import com.example.data.UserMatchEntry
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.data.unwrapFirestoreError
import com.example.data.AliveStatus
import com.example.data.LiveScoreEntry
import com.example.notifications.NotificationPreferences
import com.example.ui.state.UiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RewardCelebrationEvent(
    val id: Int,
    val title: String,
    val amount: Long,
)

class FFBattleViewModel(
    private val repository: FFBattleRepository,
    val currentUserId: String,
    private val userEmail: String,
    private val emailVerified: Boolean,
) : ViewModel() {

    private val isBootstrappedAdmin: Boolean =
        emailVerified && userEmail.equals(INITIAL_ADMIN_EMAIL, ignoreCase = true)

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val tournamentsState: StateFlow<UiState<List<Tournament>>> = repository.observeTournaments()
        .map<List<Tournament>, UiState<List<Tournament>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            emit(UiState.Error(root.message ?: "Failed to load tournaments"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val myMatchesState: StateFlow<UiState<List<UserMatchEntry>>> = repository.observeUserMatches(currentUserId)
        .map<List<UserMatchEntry>, UiState<List<UserMatchEntry>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            emit(UiState.Error(root.message ?: "Failed to load matches"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val transactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        repository.observeTransactions(currentUserId)
            .map<List<WalletTransaction>, UiState<List<WalletTransaction>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error) ?: throw error
                emit(UiState.Error(root.message ?: "Failed to load transactions"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val paymentConfigState: StateFlow<UiState<com.example.data.PaymentConfig?>> =
        repository.observePaymentConfig()
            .map<com.example.data.PaymentConfig?, UiState<com.example.data.PaymentConfig?>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error) ?: throw error
                emit(UiState.Error(root.message ?: "Failed to load payment settings"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val myPaymentRequestsState: StateFlow<UiState<List<com.example.data.PaymentRequest>>> =
        repository.observeMyPaymentRequests(currentUserId)
            .map<List<com.example.data.PaymentRequest>, UiState<List<com.example.data.PaymentRequest>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error) ?: throw error
                emit(UiState.Error(root.message ?: "Failed to load payment requests"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val myWithdrawRequestsState: StateFlow<UiState<List<com.example.data.WithdrawRequest>>> =
        repository.observeMyWithdrawRequests(currentUserId)
            .map<List<com.example.data.WithdrawRequest>, UiState<List<com.example.data.WithdrawRequest>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error) ?: throw error
                emit(UiState.Error(root.message ?: "Failed to load withdraw requests"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    private val _allPlayersState = MutableStateFlow<UiState<List<UserProfile>>>(UiState.Loading)
    val allPlayersState: StateFlow<UiState<List<UserProfile>>> = _allPlayersState.asStateFlow()

    private val _allPaymentRequestsState =
        MutableStateFlow<UiState<List<com.example.data.PaymentRequest>>>(UiState.Loading)
    val allPaymentRequestsState: StateFlow<UiState<List<com.example.data.PaymentRequest>>> =
        _allPaymentRequestsState.asStateFlow()

    private val _allWithdrawRequestsState =
        MutableStateFlow<UiState<List<com.example.data.WithdrawRequest>>>(UiState.Loading)
    val allWithdrawRequestsState: StateFlow<UiState<List<com.example.data.WithdrawRequest>>> =
        _allWithdrawRequestsState.asStateFlow()

    private var adminPlayersStarted = false
    private var adminPaymentsStarted = false
    private var adminWithdrawsStarted = false

    private val _activeRoomCreds = MutableStateFlow<RoomCredentials?>(null)
    val activeRoomCreds: StateFlow<RoomCredentials?> = _activeRoomCreds.asStateFlow()

    private val _activeRoomLoading = MutableStateFlow(false)
    val activeRoomLoading: StateFlow<Boolean> = _activeRoomLoading.asStateFlow()

    private val _activeTournamentRegs = MutableStateFlow<List<TournamentRegistration>>(emptyList())
    val activeTournamentRegs: StateFlow<List<TournamentRegistration>> = _activeTournamentRegs.asStateFlow()

    private val _actionBusy = MutableStateFlow(false)
    val actionBusy: StateFlow<Boolean> = _actionBusy.asStateFlow()

    private val _selectedLeaderboardMetric = MutableStateFlow(LeaderboardMetric.WINNINGS)
    val selectedLeaderboardMetric: StateFlow<LeaderboardMetric> = _selectedLeaderboardMetric.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        _selectedLeaderboardMetric
            .flatMapLatest { metric ->
                repository.observeLeaderboard(metric)
                    .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
                    .catch { error ->
                        val root = unwrapFirestoreError(error) ?: throw error
                        emit(UiState.Error(root.message ?: "Failed to load leaderboard"))
                    }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    private val _rewardCelebration = MutableStateFlow<RewardCelebrationEvent?>(null)
    val rewardCelebration: StateFlow<RewardCelebrationEvent?> = _rewardCelebration.asStateFlow()
    private var nextCelebrationId = 1

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _liveScoresState = MutableStateFlow<UiState<List<LiveScoreEntry>>>(UiState.Loading)
    val liveScoresState: StateFlow<UiState<List<LiveScoreEntry>>> = _liveScoresState.asStateFlow()
    private var liveScoresJob: Job? = null
    private var regsJob: Job? = null

    private var leaderboardEnsuredForUser = false

    init {
        if (isBootstrappedAdmin) {
            ensureAdminPlayersLoaded()
            ensureAdminPaymentsLoaded()
            ensureAdminWithdrawsLoaded()
        }
    }

    // Strict single-owner lock: ONLY verified bharatchourasiya920@gmail.com has Admin access.
    fun isUserAdmin(@Suppress("UNUSED_PARAMETER") profile: UserProfile?): Boolean =
        isBootstrappedAdmin

    fun ensureAdminPlayersLoaded() {
        if (!isBootstrappedAdmin || adminPlayersStarted) return
        adminPlayersStarted = true
        viewModelScope.launch {
            repository.observeAllPlayers()
                .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    emit(UiState.Error(root.message ?: "Unable to load players"))
                }
                .collect { _allPlayersState.value = it }
        }
    }

    fun ensureAdminPaymentsLoaded() {
        if (!isBootstrappedAdmin || adminPaymentsStarted) return
        adminPaymentsStarted = true
        viewModelScope.launch {
            repository.observeAllPaymentRequests()
                .map<List<com.example.data.PaymentRequest>, UiState<List<com.example.data.PaymentRequest>>> { UiState.Success(it) }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    emit(UiState.Error(root.message ?: "Unable to load payment requests"))
                }
                .collect { _allPaymentRequestsState.value = it }
        }
    }

    fun ensureAdminWithdrawsLoaded() {
        if (!isBootstrappedAdmin || adminWithdrawsStarted) return
        adminWithdrawsStarted = true
        viewModelScope.launch {
            repository.observeAllWithdrawRequests()
                .map<List<com.example.data.WithdrawRequest>, UiState<List<com.example.data.WithdrawRequest>>> { UiState.Success(it) }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    emit(UiState.Error(root.message ?: "Unable to load withdraw requests"))
                }
                .collect { _allWithdrawRequestsState.value = it }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun emitFeedback(message: String) {
        _feedbackMessage.value = message
    }

    fun loadRoomCredentials(tournamentId: String) {
        _activeRoomLoading.value = true
        _activeRoomCreds.value = null
        viewModelScope.launch {
            repository.getRoomCredentials(tournamentId)
                .onSuccess { _activeRoomCreds.value = it }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to load room details" }
            _activeRoomLoading.value = false
        }
    }

    fun observeRegistrationsForTournament(tournamentId: String) {
        regsJob?.cancel()
        _activeTournamentRegs.value = emptyList()
        regsJob = viewModelScope.launch {
            repository.observeTournamentRegistrations(tournamentId)
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    _feedbackMessage.value = root.message ?: "Could not load players"
                }
                .collect { _activeTournamentRegs.value = it }
        }
    }

    fun observeLiveScoresForTournament(tournamentId: String) {
        liveScoresJob?.cancel()
        _liveScoresState.value = UiState.Loading
        liveScoresJob = viewModelScope.launch {
            repository.observeLiveScores(tournamentId)
                .map<List<LiveScoreEntry>, UiState<List<LiveScoreEntry>>> { UiState.Success(it) }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    emit(UiState.Error(root.message ?: "Failed to load live scores"))
                }
                .collect { _liveScoresState.value = it }
        }
    }

    fun stopObservingLiveScores() {
        liveScoresJob?.cancel()
        liveScoresJob = null
    }

    fun upsertLiveScore(
        tournamentId: String,
        entryId: String?,
        playerUid: String,
        ign: String,
        teamName: String,
        slotNumber: Long,
        kills: Long,
        survivalRank: Long,
        aliveStatus: AliveStatus,
        quiet: Boolean = false,
        onDone: () -> Unit = {},
    ) {
        if (!isBootstrappedAdmin) return
        viewModelScope.launch {
            repository.upsertLiveScore(
                tournamentId = tournamentId,
                entryId = entryId,
                playerUid = playerUid,
                ign = ign,
                teamName = teamName,
                slotNumber = slotNumber,
                kills = kills,
                survivalRank = survivalRank,
                aliveStatus = aliveStatus,
            )
                .onSuccess {
                    if (!quiet) _feedbackMessage.value = "Updated live score for $ign"
                    onDone()
                }
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "Failed to update live score"
                }
        }
    }

    fun seedLiveScores(tournamentId: String) {
        if (!isBootstrappedAdmin || _actionBusy.value) return
        _actionBusy.value = true
        viewModelScope.launch {
            repository.seedLiveScoresFromRegistrations(tournamentId)
                .onSuccess { added ->
                    _feedbackMessage.value = if (added > 0) {
                        "Imported $added joined player(s) to live tracker!"
                    } else {
                        "No new joined players to import."
                    }
                }
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "Failed to import players."
                }
            _actionBusy.value = false
        }
    }

    fun deleteLiveScore(tournamentId: String, entryId: String) {
        if (!isBootstrappedAdmin) return
        runAction(successMessage = "Removed player from live tracker.") {
            repository.deleteLiveScore(tournamentId, entryId)
        }
    }

    fun createProfile(ign: String, ffUid: String, teamName: String) {
        runAction(
            successMessage = "Welcome to FF Battle! +500 Coins added to your wallet.",
        ) { repository.createPlayerProfile(ign, ffUid, teamName) }
    }

    fun updateProfile(ign: String, ffUid: String, teamName: String, onDone: () -> Unit = {}) {
        runAction(successMessage = "Profile updated successfully.", onSuccess = onDone) {
            repository.updatePlayerProfile(ign, ffUid, teamName)
        }
    }

    fun selectLeaderboardMetric(metric: LeaderboardMetric) {
        _selectedLeaderboardMetric.value = metric
    }

    fun ensureMyLeaderboardEntry(profile: UserProfile) {
        if (leaderboardEnsuredForUser) return
        leaderboardEnsuredForUser = true
        viewModelScope.launch {
            repository.ensureMyLeaderboardEntry(profile)
        }
    }

    fun syncAllPlayersToLeaderboard() {
        if (!isBootstrappedAdmin || _actionBusy.value) return
        _actionBusy.value = true
        viewModelScope.launch {
            repository.syncAllPlayersToLeaderboard()
                .onSuccess { count ->
                    _feedbackMessage.value = "Leaderboard synced for $count player(s)!"
                }
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "Failed to sync leaderboard."
                }
            _actionBusy.value = false
        }
    }

    fun registerFcmToken(token: String) {
        viewModelScope.launch {
            repository.registerFcmToken(token)
        }
    }

    fun triggerCelebration(title: String, amount: Long) {
        _rewardCelebration.value = RewardCelebrationEvent(
            id = nextCelebrationId++,
            title = title,
            amount = amount,
        )
    }

    fun clearCelebration() {
        _rewardCelebration.value = null
    }

    fun claimDailyBonus(profile: UserProfile) {
        runAction(
            successMessage = "+100 Daily Bonus Coins added!",
            onSuccess = {
                triggerCelebration("Daily Bonus Claimed", com.example.data.DAILY_BONUS_COINS)
            },
        ) {
            repository.claimDailyBonus(profile)
        }
    }

    fun joinTournament(
        tournament: Tournament,
        profile: UserProfile,
        teamName: String,
        onDone: () -> Unit = {},
    ) {
        if (_actionBusy.value) return
        _actionBusy.value = true
        viewModelScope.launch {
            repository.joinTournament(tournament, profile, teamName)
                .onSuccess { slot ->
                    NotificationPreferences.subscribeToTournamentTopic(tournament.id)
                    _feedbackMessage.value = "Joined ${tournament.title} (Slot #$slot)! Room alerts enabled."
                    loadRoomCredentials(tournament.id)
                    onDone()
                }
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "Could not join tournament."
                }
            _actionBusy.value = false
        }
    }

    fun createTournament(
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
        onDone: () -> Unit = {},
    ) {
        runAction(successMessage = "Tournament created!", onSuccess = onDone) {
            repository.createTournament(
                title = title,
                mode = mode,
                format = format,
                mapName = mapName,
                entryType = entryType,
                entryFee = entryFee,
                prizePool = prizePool,
                perKillPrize = perKillPrize,
                maxSlots = maxSlots,
                scheduleText = scheduleText,
                rulesText = rulesText,
                scheduledDate = scheduledDate,
            )
        }
    }

    fun updateTournamentStatus(tournamentId: String, status: TournamentStatus) {
        runAction(successMessage = "Status updated to ${status.label}.") {
            repository.updateTournamentStatus(tournamentId, status)
        }
    }

    fun saveRoomCredentials(
        tournamentId: String,
        roomId: String,
        roomPassword: String,
        note: String,
        releaseToPlayers: Boolean,
        onDone: () -> Unit = {},
    ) {
        runAction(
            successMessage = if (releaseToPlayers) "Room ID & Password released to players!" else "Room details saved.",
            onSuccess = {
                loadRoomCredentials(tournamentId)
                onDone()
            },
        ) {
            repository.updateRoomCredentials(tournamentId, roomId, roomPassword, note, releaseToPlayers)
        }
    }

    fun publishWinner(
        tournament: Tournament,
        winnerName: String,
        winnerTeam: String,
        runnerUpName: String,
        mvpName: String,
        winnerReg: TournamentRegistration?,
        winnerKills: Long,
        prizeCoins: Long,
        onDone: () -> Unit = {},
    ) {
        runAction(successMessage = "Result published! Winner: $winnerName", onSuccess = onDone) {
            repository.publishTournamentWinner(
                tournament = tournament,
                winnerName = winnerName,
                winnerTeam = winnerTeam,
                runnerUpName = runnerUpName,
                mvpName = mvpName,
                winnerReg = winnerReg,
                winnerKills = winnerKills,
                prizeCoins = prizeCoins,
            )
        }
    }

    fun deleteTournament(tournamentId: String, onDone: () -> Unit = {}) {
        runAction(successMessage = "Tournament deleted.", onSuccess = onDone) {
            repository.deleteTournament(tournamentId)
        }
    }

    fun adjustPlayerCoins(
        player: UserProfile,
        amount: Long,
        credit: Boolean,
        reason: String,
        onDone: () -> Unit = {},
    ) {
        val verb = if (credit) "added to" else "deducted from"
        runAction(successMessage = "$amount Coins $verb ${player.ign}.", onSuccess = onDone) {
            repository.adjustPlayerCoins(player, amount, credit, reason)
        }
    }

    fun togglePlayerStatus(player: UserProfile) {
        val activate = !player.accountActive
        runAction(
            successMessage = if (activate) "${player.ign} unbanned." else "${player.ign} suspended.",
        ) {
            repository.setPlayerStatus(player.userId, activate)
        }
    }

    fun savePaymentConfig(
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
        onDone: () -> Unit = {},
    ) {
        if (!isBootstrappedAdmin) {
            _feedbackMessage.value = "Only the app owner can update payment settings."
            return
        }
        runAction(
            successMessage = "Your UPI, QR & Withdraw settings are live for all players!",
            onSuccess = onDone,
        ) {
            repository.savePaymentConfig(
                upiId = upiId,
                payeeName = payeeName,
                qrBase64 = qrBase64,
                instructions = instructions,
                minDeposit = minDeposit,
                maxDeposit = maxDeposit,
                minWithdraw = minWithdraw,
                maxWithdraw = maxWithdraw,
                paymentsEnabled = paymentsEnabled,
                withdrawEnabled = withdrawEnabled,
                dailyBonusEnabled = dailyBonusEnabled,
            )
        }
    }

    fun submitPaymentRequest(
        profile: UserProfile,
        amount: Long,
        utrNumber: String,
        payerUpi: String,
        config: com.example.data.PaymentConfig?,
        onDone: () -> Unit = {},
    ) {
        runAction(
            successMessage = "Payment request submitted! Coins will be added after owner verification.",
            onSuccess = onDone,
        ) {
            repository.submitPaymentRequest(profile, amount, utrNumber, payerUpi, config)
        }
    }

    fun approvePaymentRequest(
        request: com.example.data.PaymentRequest,
        adminNote: String,
    ) {
        if (!isBootstrappedAdmin) {
            _feedbackMessage.value = "Only the app owner can approve payments."
            return
        }
        runAction(successMessage = "Approved! +${request.amount} Coins added to ${request.ign}.") {
            repository.approvePaymentRequest(request, adminNote)
        }
    }

    fun rejectPaymentRequest(
        request: com.example.data.PaymentRequest,
        adminNote: String,
    ) {
        if (!isBootstrappedAdmin) {
            _feedbackMessage.value = "Only the app owner can reject payments."
            return
        }
        runAction(successMessage = "Payment request rejected.") {
            repository.rejectPaymentRequest(request, adminNote)
        }
    }

    fun submitWithdrawRequest(
        profile: UserProfile,
        amount: Long,
        upiId: String,
        accountName: String,
        config: com.example.data.PaymentConfig?,
        onDone: () -> Unit = {},
    ) {
        runAction(
            successMessage = "Withdrawal requested! Owner will send ₹$amount to $upiId.",
            onSuccess = onDone,
        ) {
            repository.submitWithdrawRequest(profile, amount, upiId, accountName, config)
        }
    }

    fun markWithdrawPaid(
        request: com.example.data.WithdrawRequest,
        payoutUtr: String,
        adminNote: String,
    ) {
        if (!isBootstrappedAdmin) {
            _feedbackMessage.value = "Only the app owner can mark withdrawals paid."
            return
        }
        runAction(successMessage = "Marked PAID: ₹${request.amount} sent to ${request.ign}.") {
            repository.markWithdrawPaid(request, payoutUtr, adminNote)
        }
    }

    fun rejectWithdrawAndRefund(
        request: com.example.data.WithdrawRequest,
        adminNote: String,
    ) {
        if (!isBootstrappedAdmin) {
            _feedbackMessage.value = "Only the app owner can reject withdrawals."
            return
        }
        runAction(successMessage = "Rejected & refunded +${request.amount} Coins to ${request.ign}.") {
            repository.rejectWithdrawAndRefund(request, adminNote)
        }
    }

    private fun runAction(
        successMessage: String,
        onSuccess: () -> Unit = {},
        block: suspend () -> Result<Unit>,
    ) {
        if (_actionBusy.value) return
        _actionBusy.value = true
        viewModelScope.launch {
            block()
                .onSuccess {
                    _feedbackMessage.value = successMessage
                    onSuccess()
                }
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "Action failed. Please try again."
                }
            _actionBusy.value = false
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
