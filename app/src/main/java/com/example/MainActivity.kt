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
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CompleteProfileScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyMatchesScreen
import com.example.ui.screens.ProfileScreen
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
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FFBattleTheme {
                FFBattleRoot()
            }
        }
    }
}

@Composable
private fun FFBattleRoot() {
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
    val actionBusy by viewModel.actionBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(ArenaTab.HOME) }
    var selectedTournamentId by remember { mutableStateOf<String?>(null) }
    var openAdminCreate by remember { mutableStateOf(false) }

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
                            if (!useRail) {
                                NavigationBar(
                                    containerColor = ArenaSurface,
                                    tonalElevation = 0.dp,
                                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                                ) {
                                    tabs.forEach { tab ->
                                        val selected = currentTab == tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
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
                            if (useRail) {
                                NavigationRail(
                                    containerColor = ArenaSurface,
                                    modifier = Modifier.statusBarsPadding(),
                                ) {
                                    tabs.forEach { tab ->
                                        val selected = currentTab == tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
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
                                when (currentTab) {
                                    ArenaTab.HOME -> HomeScreen(
                                        profile = profile,
                                        isAdmin = isAdmin,
                                        tournamentsState = tournamentsState,
                                        joinedTournamentIds = joinedIds,
                                        onTournamentClick = { selectedTournamentId = it.id },
                                        onWalletClick = { currentTab = ArenaTab.WALLET },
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
                                        onClaimDailyBonus = { viewModel.claimDailyBonus(profile) },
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
                                    )

                                    ArenaTab.PROFILE -> ProfileScreen(
                                        profile = profile,
                                        isAdmin = isAdmin,
                                        actionBusy = actionBusy,
                                        onUpdateProfile = { ign, ffUid, team, onDone ->
                                            viewModel.updateProfile(ign, ffUid, team, onDone)
                                        },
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
                                            onEnsurePlayersLoaded = { viewModel.ensureAdminPlayersLoaded() },
                                            onEnsurePaymentsLoaded = { viewModel.ensureAdminPaymentsLoaded() },
                                            onEnsureWithdrawsLoaded = { viewModel.ensureAdminWithdrawsLoaded() },
                                            onObserveRegistrations = { viewModel.observeRegistrationsForTournament(it) },
                                            onCreateTournament = { title, mode, format, mapName, entryType, entryFee, prizePool, perKill, maxSlots, schedule, rules, onDone ->
                                                viewModel.createTournament(
                                                    title, mode, format, mapName, entryType, entryFee, prizePool, perKill, maxSlots, schedule, rules, onDone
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
                                            onSavePaymentConfig = { upiId, payeeName, qrBase64, instructions, minD, maxD, minW, maxW, payEnabled, wdEnabled, bonusEnabled ->
                                                viewModel.savePaymentConfig(
                                                    upiId = upiId,
                                                    payeeName = payeeName,
                                                    qrBase64 = qrBase64,
                                                    instructions = instructions,
                                                    minDeposit = minD,
                                                    maxDeposit = maxD,
                                                    minWithdraw = minW,
                                                    maxWithdraw = maxW,
                                                    paymentsEnabled = payEnabled,
                                                    withdrawEnabled = wdEnabled,
                                                    dailyBonusEnabled = bonusEnabled,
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
                            onDismiss = { selectedTournamentId = null },
                        )
                    }
                }
            }
        }
    }
}
