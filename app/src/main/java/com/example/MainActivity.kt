package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FFBattleRepository
import com.example.data.Tournament
import com.example.data.UserMatchEntry
import com.example.data.authStateFlow
import com.example.data.signOutUser
import com.example.notifications.NotificationPreferences
import com.example.notifications.RoomNotificationHelper
import com.example.ui.components.rememberBattleSfx
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CompleteProfileScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.LiveSpectatorScreen
import com.example.ui.screens.MyMatchesScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ScheduleCalendarScreen
import com.example.ui.screens.TournamentDetailSheet
import com.example.ui.screens.WalletScreen
import com.example.ui.state.UiState
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceContainer
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.FFBattleTheme
import com.example.ui.theme.NeonMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.viewmodel.FFBattleViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.messaging

private enum class ArenaTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME("Arena", Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports, "nav_home"),
    MATCHES("Matches", Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents, "nav_matches"),
    WALLET("Wallet", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_wallet"),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
    ADMIN("Admin", Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin"),
}

class MainActivity : ComponentActivity() {
    private val deepLinkTournamentId = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RoomNotificationHelper.ensureChannel(this)
        deepLinkTournamentId.value = intent?.getStringExtra(RoomNotificationHelper.EXTRA_TOURNAMENT_ID)
        enableEdgeToEdge()
        setContent {
            FFBattleTheme {
                FFBattleRoot(
                    deepLinkTournamentId = deepLinkTournamentId.value,
                    onConsumeDeepLink = { deepLinkTournamentId.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(RoomNotificationHelper.EXTRA_TOURNAMENT_ID)?.let { tid ->
            deepLinkTournamentId.value = tid
        }
    }
}

@Composable
private fun FFBattleRoot(
    deepLinkTournamentId: String?,
    onConsumeDeepLink: () -> Unit,
) {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedArena(
                currentUserId = user.uid,
                userDisplayName = user.displayName ?: "",
                userEmail = user.email ?: "",
                emailVerified = user.isEmailVerified,
                deepLinkTournamentId = deepLinkTournamentId,
                onConsumeDeepLink = onConsumeDeepLink,
            )
        }
    }
}

@Composable
private fun AuthenticatedArena(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String,
    emailVerified: Boolean,
    deepLinkTournamentId: String?,
    onConsumeDeepLink: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: FFBattleViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                FFBattleViewModel(
                    repository = FFBattleRepository(db),
                    currentUserId = currentUserId,
                    userEmail = userEmail,
                    emailVerified = emailVerified,
                )
            }
        },
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val tournamentsState by viewModel.tournamentsState.collectAsStateWithLifecycle()
    val myMatchesState by viewModel.myMatchesState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val paymentConfigState by viewModel.paymentConfigState.collectAsStateWithLifecycle()
    val myPaymentRequestsState by viewModel.myPaymentRequestsState.collectAsStateWithLifecycle()
    val myWithdrawRequestsState by viewModel.myWithdrawRequestsState.collectAsStateWithLifecycle()
    val allPaymentRequestsState by viewModel.allPaymentRequestsState.collectAsStateWithLifecycle()
    val allWithdrawRequestsState by viewModel.allWithdrawRequestsState.collectAsStateWithLifecycle()
    val allPlayersState by viewModel.allPlayersState.collectAsStateWithLifecycle()
    val activeRoomCreds by viewModel.activeRoomCreds.collectAsStateWithLifecycle()
    val activeRoomLoading by viewModel.activeRoomLoading.collectAsStateWithLifecycle()
    val activeTournamentRegs by viewModel.activeTournamentRegs.collectAsStateWithLifecycle()
    val leaderboardMetric by viewModel.selectedLeaderboardMetric.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val liveScoresState by viewModel.liveScoresState.collectAsStateWithLifecycle()
    val rewardCelebration by viewModel.rewardCelebration.collectAsStateWithLifecycle()
    val actionBusy by viewModel.actionBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val sfx = rememberBattleSfx()
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(ArenaTab.HOME) }
    var selectedTournamentId by remember { mutableStateOf<String?>(null) }
    var liveSpectatorTournamentId by remember { mutableStateOf<String?>(null) }
    var showLeaderboard by remember { mutableStateOf(false) }
    var showCalendar by remember { mutableStateOf(false) }
    var openAdminCreate by remember { mutableStateOf(false) }
    var openAdminScanner by remember { mutableStateOf(false) }

    LaunchedEffect(liveSpectatorTournamentId) {
        val tid = liveSpectatorTournamentId
        if (tid != null) {
            viewModel.observeLiveScoresForTournament(tid)
        } else {
            viewModel.stopObservingLiveScores()
        }
    }

    LaunchedEffect(deepLinkTournamentId) {
        val tid = deepLinkTournamentId ?: return@LaunchedEffect
        selectedTournamentId = tid
        onConsumeDeepLink()
    }

    LaunchedEffect(currentUserId) {
        if (NotificationPreferences.isAlertsEnabled(context)) {
            NotificationPreferences.updateGlobalTopicSubscription(true)
        }
        NotificationPreferences.getCachedToken(context)?.let { cached ->
            viewModel.registerFcmToken(cached)
        }
        try {
            Firebase.messaging.token.addOnSuccessListener { token ->
                if (token.isNotBlank()) {
                    NotificationPreferences.saveCachedToken(context, token)
                    viewModel.registerFcmToken(token)
                }
            }
        } catch (_: Exception) {
        }
    }

    LaunchedEffect(feedback) {
        val msg = feedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    val doSignOut: () -> Unit = {
        signOutUser(credentialManager, scope)
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ArenaBackground),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = NeonMint)
            }
        }

        is UiState.Error -> {
            CompleteProfileScreen(
                suggestedName = userDisplayName,
                email = userEmail,
                isBusy = actionBusy,
                errorText = pState.message,
                onSubmit = { ign, ffUid, team -> viewModel.createProfile(ign, ffUid, team) },
                onSignOut = doSignOut,
            )
        }

        is UiState.Success -> {
            val profile = pState.data
            if (profile == null) {
                CompleteProfileScreen(
                    suggestedName = userDisplayName,
                    email = userEmail,
                    isBusy = actionBusy,
                    errorText = feedback,
                    onSubmit = { ign, ffUid, team -> viewModel.createProfile(ign, ffUid, team) },
                    onSignOut = doSignOut,
                )
            } else {
                val isAdmin = viewModel.isUserAdmin(profile)
                val tabs = remember(isAdmin) {
                    if (isAdmin) ArenaTab.entries else ArenaTab.entries.filter { it != ArenaTab.ADMIN }
                }
                if (currentTab == ArenaTab.ADMIN && !isAdmin) {
                    currentTab = ArenaTab.HOME
                }

                if (currentTab != ArenaTab.HOME) {
                    BackHandler { currentTab = ArenaTab.HOME }
                }

                val tournaments = (tournamentsState as? UiState.Success)?.data ?: emptyList()
                val myMatches = (myMatchesState as? UiState.Success)?.data ?: emptyList()
                val paymentConfig = (paymentConfigState as? UiState.Success)?.data
                val matchesByTournament = remember(myMatches) { myMatches.associateBy { it.tournamentId } }
                val joinedIds = remember(myMatches) { myMatches.map { it.tournamentId }.toSet() }
                val selectedTournament = remember(tournaments, selectedTournamentId) {
                    selectedTournamentId?.let { id -> tournaments.firstOrNull { it.id == id } }
                }
                val liveSpectatorTournament = remember(tournaments, liveSpectatorTournamentId) {
                    liveSpectatorTournamentId?.let { id -> tournaments.firstOrNull { it.id == id } }
                }
                val showingSubScreen = showLeaderboard || showCalendar || liveSpectatorTournament != null

                LaunchedEffect(profile.userId) {
                    viewModel.ensureMyLeaderboardEntry(profile)
                }

                // Subscribe to joined tournament topics & fire alert when room credentials release
                LaunchedEffect(tournaments, joinedIds) {
                    if (joinedIds.isEmpty()) return@LaunchedEffect
                    val alertsOn = NotificationPreferences.isAlertsEnabled(context)
                    if (alertsOn) {
                        joinedIds.forEach { NotificationPreferences.subscribeToTournamentTopic(it) }
                    }
                    tournaments.forEach { t ->
                        if (joinedIds.contains(t.id) && t.roomReleased &&
                            !NotificationPreferences.hasAlertedRoomRelease(context, t.id)
                        ) {
                            NotificationPreferences.markRoomReleaseAlerted(context, t.id)
                            if (alertsOn) {
                                RoomNotificationHelper.showRoomAlert(
                                    context = context,
                                    title = "Room ID Released: ${t.title}",
                                    body = "Room ID & Password for ${t.mapName} (${t.scheduleText}) are ready! Tap to join.",
                                    tournamentId = t.id,
                                )
                            }
                            viewModel.emitFeedback("Room ID & Password released for ${t.title}!")
                        }
                    }
                }

                val openMatchEntry: (UserMatchEntry) -> Unit = { entry ->
                    selectedTournamentId = entry.tournamentId
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ArenaBackground),
                ) {
                    val useRail = maxWidth >= 600.dp

                    Scaffold(
                        containerColor = ArenaBackground,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            if (!useRail && !showingSubScreen) {
                                NavigationBar(
                                    containerColor = ArenaSurface,
                                    tonalElevation = 0.dp,
                                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                                ) {
                                    tabs.forEach { tab ->
                                        val selected = currentTab == tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = {
                                                sfx.tab()
                                                currentTab = tab
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label,
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = tab.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1,
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = NeonMint,
                                                selectedTextColor = NeonMint,
                                                unselectedIconColor = TextMuted,
                                                unselectedTextColor = TextMuted,
                                                indicatorColor = ElectricIndigo.copy(alpha = 0.25f),
                                            ),
                                            modifier = Modifier.testTag(tab.testTag),
                                        )
                                    }
                                }
                            }
                        },
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                        ) {
                            if (useRail && !showingSubScreen) {
                                NavigationRail(
                                    containerColor = ArenaSurface,
                                    modifier = Modifier.statusBarsPadding(),
                                ) {
                                    tabs.forEach { tab ->
                                        val selected = currentTab == tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = {
                                                sfx.tab()
                                                currentTab = tab
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label,
                                                )
                                            },
                                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = NeonMint,
                                                selectedTextColor = NeonMint,
                                                unselectedIconColor = TextMuted,
                                                unselectedTextColor = TextMuted,
                                                indicatorColor = ArenaSurfaceContainer,
                                            ),
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                if (liveSpectatorTournament != null) {
                                    LiveSpectatorScreen(
                                        tournament = liveSpectatorTournament,
                                        scoresState = liveScoresState,
                                        isAdmin = isAdmin,
                                        actionBusy = actionBusy,
                                        onBack = { liveSpectatorTournamentId = null },
                                        onSeedFromRegistrations = { viewModel.seedLiveScores(liveSpectatorTournament.id) },
                                        onUpsertScore = { entryId, playerUid, ign, teamName, slot, kills, rank, status, quiet ->
                                            viewModel.upsertLiveScore(
                                                tournamentId = liveSpectatorTournament.id,
                                                entryId = entryId,
                                                playerUid = playerUid,
                                                ign = ign,
                                                teamName = teamName,
                                                slotNumber = slot,
                                                kills = kills,
                                                survivalRank = rank,
                                                aliveStatus = status,
                                                quiet = quiet,
                                            )
                                        },
                                        onDeleteScore = { entryId ->
                                            viewModel.deleteLiveScore(liveSpectatorTournament.id, entryId)
                                        },
                                    )
                                } else if (showCalendar) {
                                    ScheduleCalendarScreen(
                                        tournaments = tournaments,
                                        joinedTournamentIds = joinedIds,
                                        actionBusy = actionBusy,
                                        onBack = { showCalendar = false },
                                        onSelectTournament = { selectedTournamentId = it.id },
                                        onPreRegister = { t ->
                                            viewModel.joinTournament(t, profile, profile.teamName)
                                        },
                                        onWatchLive = { t ->
                                            showCalendar = false
                                            liveSpectatorTournamentId = t.id
                                        },
                                    )
                                } else if (showLeaderboard) {
                                    LeaderboardScreen(
                                        currentUser = profile,
                                        isAdmin = isAdmin,
                                        selectedMetric = leaderboardMetric,
                                        leaderboardState = leaderboardState,
                                        actionBusy = actionBusy,
                                        onSelectMetric = { viewModel.selectLeaderboardMetric(it) },
                                        onSyncLeaderboard = { viewModel.syncAllPlayersToLeaderboard() },
                                        onBack = { showLeaderboard = false },
                                    )
                                } else when (currentTab) {
                                    ArenaTab.HOME -> HomeScreen(
                                        profile = profile,
                                        isAdmin = isAdmin,
                                        tournamentsState = tournamentsState,
                                        joinedTournamentIds = joinedIds,
                                        onTournamentClick = { selectedTournamentId = it.id },
                                        onWalletClick = { currentTab = ArenaTab.WALLET },
                                        onLeaderboardClick = { showLeaderboard = true },
                                        onCalendarClick = { showCalendar = true },
                                        onOpenLiveSpectator = { liveSpectatorTournamentId = it.id },
                                        onAdminCreateClick = {
                                            openAdminCreate = true
                                            currentTab = ArenaTab.ADMIN
                                        },
                                    )

                                    ArenaTab.MATCHES -> MyMatchesScreen(
                                        matchesState = myMatchesState,
                                        tournaments = tournaments,
                                        onOpenTournament = openMatchEntry,
                                        onExploreClick = { currentTab = ArenaTab.HOME },
                                    )

                                    ArenaTab.WALLET -> WalletScreen(
                                        profile = profile,
                                        paymentConfig = paymentConfig,
                                        myRequestsState = myPaymentRequestsState,
                                        myWithdrawRequestsState = myWithdrawRequestsState,
                                        transactionsState = transactionsState,
                                        actionBusy = actionBusy,
                                        onCopied = { viewModel.emitFeedback(it) },
                                        onSubmitPaymentRequest = { amount, utr, payerUpi, onDone ->
                                            viewModel.submitPaymentRequest(
                                                profile = profile,
                                                amount = amount,
                                                utrNumber = utr,
                                                payerUpi = payerUpi,
                                                config = paymentConfig,
                                                onDone = onDone,
                                            )
                                        },
                                        onSubmitWithdrawRequest = { amount, upiId, accountName, onDone ->
                                            viewModel.submitWithdrawRequest(
                                                profile = profile,
                                                amount = amount,
                                                upiId = upiId,
                                                accountName = accountName,
                                                config = paymentConfig,
                                                onDone = onDone,
                                            )
                                        },
                                        isAdmin = isAdmin,
                                        onOpenAdminScanner = {
                                            openAdminScanner = true
                                            currentTab = ArenaTab.ADMIN
                                        },
                                        rewardCelebration = rewardCelebration,
                                        onTriggerCelebration = { title, amt ->
                                            viewModel.triggerCelebration(title, amt)
                                        },
                                        onClearCelebration = { viewModel.clearCelebration() },
                                    )

                                    ArenaTab.PROFILE -> ProfileScreen(
                                        profile = profile,
                                        isAdmin = isAdmin,
                                        actionBusy = actionBusy,
                                        onUpdateProfile = { ign, ffUid, team, onDone ->
                                            viewModel.updateProfile(ign, ffUid, team, onDone)
                                        },
                                        onOpenLeaderboard = { showLeaderboard = true },
                                        onOpenAdminPanel = { currentTab = ArenaTab.ADMIN },
                                        onCopied = { viewModel.emitFeedback(it) },
                                        onSignOut = doSignOut,
                                    )

                                    ArenaTab.ADMIN -> if (isAdmin) {
                                        AdminScreen(
                                            tournamentsState = tournamentsState,
                                            playersState = allPlayersState,
                                            paymentConfig = paymentConfig,
                                            paymentRequestsState = allPaymentRequestsState,
                                            withdrawRequestsState = allWithdrawRequestsState,
                                            activeRegistrations = activeTournamentRegs,
                                            actionBusy = actionBusy,
                                            openCreateInitially = openAdminCreate,
                                            onCreateConsumed = { openAdminCreate = false },
                                            openPaymentsInitially = openAdminScanner,
                                            onPaymentsConsumed = { openAdminScanner = false },
                                            onEnsurePlayersLoaded = { viewModel.ensureAdminPlayersLoaded() },
                                            onEnsurePaymentsLoaded = { viewModel.ensureAdminPaymentsLoaded() },
                                            onEnsureWithdrawsLoaded = { viewModel.ensureAdminWithdrawsLoaded() },
                                            onObserveRegistrations = { viewModel.observeRegistrationsForTournament(it) },
                                            onCreateTournament = { title, mode, format, mapName, entryType, entryFee, prizePool, perKill, maxSlots, schedule, rules, scheduledDate, onDone ->
                                                viewModel.createTournament(
                                                    title, mode, format, mapName, entryType, entryFee, prizePool, perKill, maxSlots, schedule, rules, scheduledDate, onDone
                                                )
                                            },
                                            onUpdateStatus = { id, status -> viewModel.updateTournamentStatus(id, status) },
                                            onSaveRoom = { id, roomId, roomPass, note, release, onDone ->
                                                viewModel.saveRoomCredentials(id, roomId, roomPass, note, release, onDone)
                                            },
                                            onPublishWinner = { t, w, team, r, mvp, reg, kills, prize, onDone ->
                                                viewModel.publishWinner(t, w, team, r, mvp, reg, kills, prize, onDone)
                                            },
                                            onDeleteTournament = { id, onDone -> viewModel.deleteTournament(id, onDone) },
                                            onAdjustCoins = { p, amt, credit, reason, onDone ->
                                                viewModel.adjustPlayerCoins(p, amt, credit, reason, onDone)
                                            },
                                            onTogglePlayerStatus = { viewModel.togglePlayerStatus(it) },
                                            onSavePaymentConfig = { upiId, payeeName, qrBase64, instructions, minD, maxD, minW, maxW, coinInr, payEnabled, wdEnabled, bonusEnabled ->
                                                viewModel.savePaymentConfig(
                                                    upiId = upiId,
                                                    payeeName = payeeName,
                                                    qrBase64 = qrBase64,
                                                    instructions = instructions,
                                                    minDeposit = minD,
                                                    maxDeposit = maxD,
                                                    minWithdraw = minW,
                                                    maxWithdraw = maxW,
                                                    coinValueInr = coinInr,
                                                    paymentsEnabled = payEnabled,
                                                    withdrawEnabled = wdEnabled,
                                                    dailyBonusEnabled = false,
                                                )
                                            },
                                            onApprovePayment = { req, note ->
                                                viewModel.approvePaymentRequest(req, note)
                                            },
                                            onRejectPayment = { req, note ->
                                                viewModel.rejectPaymentRequest(req, note)
                                            },
                                            onMarkWithdrawPaid = { wreq, utr, note ->
                                                viewModel.markWithdrawPaid(wreq, utr, note)
                                            },
                                            onRejectWithdraw = { wreq, note ->
                                                viewModel.rejectWithdrawAndRefund(wreq, note)
                                            },
                                            onOpenLiveSpectator = { t ->
                                                liveSpectatorTournamentId = t.id
                                            },
                                            onMessage = { viewModel.emitFeedback(it) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (selectedTournament != null) {
                        TournamentDetailSheet(
                            tournament = selectedTournament,
                            profile = profile,
                            matchEntry = matchesByTournament[selectedTournament.id],
                            isAdmin = isAdmin,
                            roomCreds = activeRoomCreds,
                            roomLoading = activeRoomLoading,
                            actionBusy = actionBusy,
                            onLoadRoom = { viewModel.loadRoomCredentials(selectedTournament.id) },
                            onJoin = { team ->
                                viewModel.joinTournament(selectedTournament, profile, team)
                            },
                            onCopied = { viewModel.emitFeedback(it) },
                            onOpenLiveSpectator = {
                                val tid = selectedTournament.id
                                selectedTournamentId = null
                                liveSpectatorTournamentId = tid
                            },
                            onDismiss = { selectedTournamentId = null },
                        )
                    }
                }
            }
        }
    }
}
