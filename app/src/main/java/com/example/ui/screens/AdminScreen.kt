package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.EntryType
import com.example.data.INITIAL_ADMIN_EMAIL
import com.example.data.MatchFormat
import com.example.data.MatchMode
import com.example.data.Tournament
import com.example.data.TournamentRegistration
import com.example.data.TournamentStatus
import com.example.data.UserProfile
import com.example.ui.components.EmptyArenaState
import com.example.ui.components.LiveRadarPulseBadge
import com.example.ui.components.MiniStatTile
import com.example.ui.components.StatusPill
import com.example.ui.components.TagBadge
import com.example.ui.components.rememberBattleSfx
import com.example.ui.state.UiState
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceContainer
import com.example.ui.theme.CoralFlame
import com.example.ui.theme.CyberGold
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonMint
import com.example.ui.theme.OnNeonMint
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AdminScreen(
    tournamentsState: UiState<List<Tournament>>,
    playersState: UiState<List<UserProfile>>,
    paymentConfig: com.example.data.PaymentConfig?,
    paymentRequestsState: UiState<List<com.example.data.PaymentRequest>>,
    withdrawRequestsState: UiState<List<com.example.data.WithdrawRequest>>,
    activeRegistrations: List<TournamentRegistration>,
    actionBusy: Boolean,
    openCreateInitially: Boolean,
    onCreateConsumed: () -> Unit,
    openPaymentsInitially: Boolean = false,
    onPaymentsConsumed: () -> Unit = {},
    onEnsurePlayersLoaded: () -> Unit,
    onEnsurePaymentsLoaded: () -> Unit,
    onEnsureWithdrawsLoaded: () -> Unit,
    onObserveRegistrations: (String) -> Unit,
    onCreateTournament: (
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
        scheduledDate: String,
        onDone: () -> Unit,
    ) -> Unit,
    onUpdateStatus: (String, TournamentStatus) -> Unit,
    onSaveRoom: (String, String, String, String, Boolean, () -> Unit) -> Unit,
    onPublishWinner: (Tournament, String, String, String, String, TournamentRegistration?, Long, Long, () -> Unit) -> Unit,
    onDeleteTournament: (String, () -> Unit) -> Unit,
    onAdjustCoins: (UserProfile, Long, Boolean, String, () -> Unit) -> Unit,
    onTogglePlayerStatus: (UserProfile) -> Unit,
    onSavePaymentConfig: (String, String, String, String, Long, Long, Long, Long, Long, Boolean, Boolean, Boolean) -> Unit,
    onApprovePayment: (com.example.data.PaymentRequest, String) -> Unit,
    onRejectPayment: (com.example.data.PaymentRequest, String) -> Unit,
    onMarkWithdrawPaid: (com.example.data.WithdrawRequest, String, String) -> Unit,
    onRejectWithdraw: (com.example.data.WithdrawRequest, String) -> Unit,
    onOpenLiveSpectator: (Tournament) -> Unit = {},
    onMessage: (String) -> Unit,
) {
    val sfx = rememberBattleSfx()
    var selectedTab by remember { mutableIntStateOf(if (openPaymentsInitially) 1 else 0) } // 0 = Matches, 1 = Payments, 2 = Players
    var showCreateDialog by remember { mutableStateOf(openCreateInitially) }
    var roomTarget by remember { mutableStateOf<Tournament?>(null) }
    var winnerTarget by remember { mutableStateOf<Tournament?>(null) }
    var deleteTarget by remember { mutableStateOf<Tournament?>(null) }
    var coinTarget by remember { mutableStateOf<UserProfile?>(null) }
    var playerSearch by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        onEnsurePlayersLoaded()
        onEnsurePaymentsLoaded()
        onEnsureWithdrawsLoaded()
    }
    LaunchedEffect(openCreateInitially) {
        if (openCreateInitially) {
            showCreateDialog = true
            onCreateConsumed()
        }
    }
    LaunchedEffect(openPaymentsInitially) {
        if (openPaymentsInitially) {
            selectedTab = 1
            onPaymentsConsumed()
        }
    }

    val tournaments = (tournamentsState as? UiState.Success)?.data ?: emptyList()
    val players = (playersState as? UiState.Success)?.data ?: emptyList()
    val allRequests = (paymentRequestsState as? UiState.Success)?.data ?: emptyList()
    val allWithdraws = (withdrawRequestsState as? UiState.Success)?.data ?: emptyList()
    val pendingPayments =
        allRequests.count { it.parsedStatus == com.example.data.PaymentRequestStatus.PENDING } +
            allWithdraws.count { it.parsedStatus == com.example.data.WithdrawStatus.PENDING }
    val liveCount = tournaments.count { it.parsedStatus == TournamentStatus.LIVE }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaBackground),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("OWNER ADMIN PANEL", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text("Exclusive control: UPI, QR, matches & players.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Button(
                    onClick = { showCreateDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CoralFlame, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("admin_create_button"),
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("CREATE", style = MaterialTheme.typography.labelLarge)
                }
            }

            // 4 Summary KPI tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MiniStatTile("PLAYERS", players.size.toString(), SkyCyan, Modifier.weight(1f))
                MiniStatTile("MATCHES", tournaments.size.toString(), ElectricIndigo, Modifier.weight(1f))
                MiniStatTile("LIVE", liveCount.toString(), NeonMint, Modifier.weight(1f))
                MiniStatTile("PENDING", pendingPayments.toString(), CyberGold, Modifier.weight(1f))
            }

            // Sub-tabs: Matches | Payments | Players
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ArenaSurfaceContainer)
                    .padding(4.dp),
            ) {
                val tabs = listOf(
                    "MATCHES",
                    if (pendingPayments > 0) "UPI ($pendingPayments)" else "UPI / QR",
                    "PLAYERS",
                )
                tabs.forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (active) ElectricIndigo else Color.Transparent)
                            .clickable { selectedTab = idx }
                            .testTag("admin_tab_$idx"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) Color.White else TextSecondary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        if (selectedTab == 1) {
            AdminPaymentsSection(
                paymentConfig = paymentConfig,
                requestsState = paymentRequestsState,
                withdrawRequestsState = withdrawRequestsState,
                actionBusy = actionBusy,
                onSaveConfig = onSavePaymentConfig,
                onApproveRequest = onApprovePayment,
                onRejectRequest = onRejectPayment,
                onMarkWithdrawPaid = onMarkWithdrawPaid,
                onRejectWithdraw = onRejectWithdraw,
                onMessage = onMessage,
            )
        } else if (selectedTab == 0) {
            if (tournamentsState is UiState.Loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = NeonMint)
                }
            } else if (tournaments.isEmpty()) {
                EmptyArenaState(
                    icon = Icons.Rounded.SportsEsports,
                    title = "No Tournaments Created",
                    subtitle = "Tap CREATE to launch your first BR or CS tournament.",
                    action = {
                        Button(
                            onClick = { showCreateDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonMint, contentColor = OnNeonMint),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("CREATE TOURNAMENT", style = MaterialTheme.typography.labelLarge)
                        }
                    },
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(tournaments, key = { it.id }) { t ->
                        AdminTournamentCard(
                            tournament = t,
                            onRoomClick = {
                                sfx.click()
                                roomTarget = t
                            },
                            onStatusToggle = { next ->
                                sfx.confirm()
                                onUpdateStatus(t.id, next)
                            },
                            onWinnerClick = {
                                sfx.click()
                                onObserveRegistrations(t.id)
                                winnerTarget = t
                            },
                            onLiveScoresClick = {
                                sfx.click()
                                onOpenLiveSpectator(t)
                            },
                            onDeleteClick = {
                                sfx.click()
                                deleteTarget = t
                            },
                        )
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                OutlinedTextField(
                    value = playerSearch,
                    onValueChange = { playerSearch = it },
                    placeholder = { Text("Search IGN, UID, or email...", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = TextSecondary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonMint,
                        unfocusedBorderColor = ArenaBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = ArenaSurfaceContainer,
                        unfocusedContainerColor = ArenaSurfaceContainer,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                )

                when (playersState) {
                    is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = NeonMint)
                    }
                    is UiState.Error -> EmptyArenaState(
                        icon = Icons.Rounded.Group,
                        title = "Couldn't Load Players",
                        subtitle = playersState.message,
                    )
                    is UiState.Success -> {
                        val query = playerSearch.trim().lowercase()
                        val filtered = players.filter { p ->
                            query.isEmpty() ||
                                p.ign.lowercase().contains(query) ||
                                p.ffUid.contains(query) ||
                                p.email.lowercase().contains(query)
                        }
                        if (filtered.isEmpty()) {
                            EmptyArenaState(
                                icon = Icons.Rounded.Group,
                                title = "No Players Found",
                                subtitle = "Registered players will appear here automatically.",
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(filtered, key = { it.userId }) { player ->
                                    AdminPlayerCard(
                                        player = player,
                                        onCoinsClick = { coinTarget = player },
                                        onToggleStatus = { onTogglePlayerStatus(player) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateTournamentDialog(
            busy = actionBusy,
            onDismiss = { showCreateDialog = false },
            onCreate = { title, mode, format, mapName, entryType, entryFee, prizePool, perKill, maxSlots, schedule, rules, scheduledDate ->
                onCreateTournament(
                    title, mode, format, mapName, entryType, entryFee, prizePool, perKill, maxSlots, schedule, rules, scheduledDate
                ) { showCreateDialog = false }
            },
        )
    }

    roomTarget?.let { target ->
        ManageRoomDialog(
            tournament = target,
            busy = actionBusy,
            onDismiss = { roomTarget = null },
            onSave = { id, pass, note, release ->
                onSaveRoom(target.id, id, pass, note, release) { roomTarget = null }
            },
        )
    }

    winnerTarget?.let { target ->
        PublishWinnerDialog(
            tournament = target,
            registrations = activeRegistrations,
            busy = actionBusy,
            onDismiss = { winnerTarget = null },
            onPublish = { winner, team, runner, mvp, reg, kills, prize ->
                onPublishWinner(target, winner, team, runner, mvp, reg, kills, prize) { winnerTarget = null }
            },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = ArenaSurface,
            title = { Text("Delete Tournament?", color = TextPrimary) },
            text = { Text("Remove \"${target.title}\" from FF Battle?", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = { onDeleteTournament(target.id) { deleteTarget = null } },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralFlame, contentColor = Color.White),
                ) { Text("DELETE") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("CANCEL", color = TextSecondary) }
            },
        )
    }

    coinTarget?.let { player ->
        AdjustCoinsDialog(
            player = player,
            busy = actionBusy,
            onDismiss = { coinTarget = null },
            onSubmit = { amount, credit, reason ->
                onAdjustCoins(player, amount, credit, reason) { coinTarget = null }
            },
        )
    }
}

@Composable
private fun AdminTournamentCard(
    tournament: Tournament,
    onRoomClick: () -> Unit,
    onStatusToggle: (TournamentStatus) -> Unit,
    onWinnerClick: () -> Unit,
    onLiveScoresClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    Surface(
        color = ArenaSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ArenaBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(tournament.parsedStatus)
                    TagBadge("${tournament.mode} • ${tournament.format}", SkyCyan)
                    TagBadge(if (tournament.roomReleased) "ROOM ON" else "NO ROOM", if (tournament.roomReleased) NeonMint else TextMuted)
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(Icons.Rounded.Delete, "Delete tournament", tint = CoralFlame, modifier = Modifier.size(20.dp))
                }
            }

            Column {
                Text(tournament.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val entryLabel = if (tournament.entryType.equals("PAID", ignoreCase = true) && tournament.entryFee > 0L) {
                    "Entry ${tournament.entryFee} C"
                } else {
                    "Entry FREE"
                }
                Text(
                    "${tournament.mapName} • ${tournament.scheduleText} • Slots ${tournament.filledSlots}/${tournament.maxSlots}\n$entryLabel • Prize ${tournament.prizePool} C • Per Kill ${tournament.perKillPrize} C",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onRoomClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Icon(Icons.Rounded.VpnKey, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ROOM", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }

                if (tournament.parsedStatus != TournamentStatus.COMPLETED) {
                    val nextStatus = if (tournament.parsedStatus == TournamentStatus.UPCOMING) TournamentStatus.LIVE else TournamentStatus.UPCOMING
                    Button(
                        onClick = { onStatusToggle(nextStatus) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonMint, contentColor = OnNeonMint),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (nextStatus == TournamentStatus.LIVE) "GO LIVE" else "PAUSE", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }

                Button(
                    onClick = onWinnerClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyberGold, contentColor = Color(0xFF211800)),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Icon(Icons.Rounded.EmojiEvents, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("WINNER", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }

            Button(
                onClick = onLiveScoresClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArenaSurfaceContainer,
                    contentColor = CoralFlame,
                ),
                border = BorderStroke(1.dp, CoralFlame.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_live_scores_${tournament.id}"),
            ) {
                LiveRadarPulseBadge(size = 15.dp, color = CoralFlame)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "LIVE SCORES & TRACKER",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun AdminPlayerCard(
    player: UserProfile,
    onCoinsClick: () -> Unit,
    onToggleStatus: () -> Unit,
) {
    Surface(
        color = ArenaSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (player.accountActive) ArenaBorder else CoralFlame.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val isOwner = player.email.equals(INITIAL_ADMIN_EMAIL, ignoreCase = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(player.ign, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        TagBadge(if (player.accountActive) "ACTIVE" else "BANNED", if (player.accountActive) NeonMint else CoralFlame)
                        if (isOwner) TagBadge("OWNER", ElectricIndigo)
                    }
                    Text("UID: ${player.ffUid} • ${player.email}", style = MaterialTheme.typography.bodySmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    text = "${player.walletBalance} C",
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.titleSmall,
                    color = CyberGold,
                    fontWeight = FontWeight.Bold,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "M:${player.matchesPlayed}  W:${player.wins}  K:${player.totalKills}",
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onCoinsClick,
                        shape = RoundedCornerShape(9.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SkyCyan, contentColor = Color(0xFF041A24)),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Rounded.MonetizationOn, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("COINS", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    if (!player.email.equals(INITIAL_ADMIN_EMAIL, ignoreCase = true)) {
                        Button(
                            onClick = onToggleStatus,
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (player.accountActive) CoralFlame else NeonMint,
                                contentColor = if (player.accountActive) Color.White else OnNeonMint,
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(
                                if (player.accountActive) Icons.Rounded.Block else Icons.Rounded.CheckCircle,
                                null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (player.accountActive) "BAN" else "UNBAN", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
