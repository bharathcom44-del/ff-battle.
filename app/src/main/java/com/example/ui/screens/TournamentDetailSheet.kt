package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MatchFormat
import com.example.data.MatchMode
import com.example.data.RoomCredentials
import com.example.data.Tournament
import com.example.data.TournamentStatus
import com.example.data.UserMatchEntry
import com.example.data.UserProfile
import com.example.ui.components.ArenaDrawableImage
import com.example.ui.components.CopyableCredentialBox
import com.example.ui.components.LiveRadarPulseBadge
import com.example.ui.components.MiniStatTile
import com.example.ui.components.SlotProgressBar
import com.example.ui.components.StatusPill
import com.example.ui.components.TagBadge
import com.example.ui.components.rememberBattleSfx
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceContainer
import com.example.ui.theme.BattleGradients
import com.example.ui.theme.CoralFlame
import com.example.ui.theme.CyberGold
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.NeonMint
import com.example.ui.theme.OnNeonMint
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentDetailSheet(
    tournament: Tournament,
    profile: UserProfile,
    matchEntry: UserMatchEntry?,
    isAdmin: Boolean,
    roomCreds: RoomCredentials?,
    roomLoading: Boolean,
    actionBusy: Boolean,
    onLoadRoom: () -> Unit,
    onJoin: (teamName: String) -> Unit,
    onCopied: (String) -> Unit,
    onOpenLiveSpectator: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val sfx = rememberBattleSfx()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isJoined = matchEntry != null
    val canAccessRoom = isJoined || isAdmin
    var selectedTab by remember {
        mutableIntStateOf(
            when {
                tournament.parsedStatus == TournamentStatus.COMPLETED -> 2
                canAccessRoom && tournament.roomReleased -> 1
                else -> 0
            }
        )
    }
    var teamName by remember(profile.teamName) { mutableStateOf(profile.teamName) }
    val artRes = if (tournament.parsedMode == MatchMode.BR) R.drawable.img_mode_br else R.drawable.img_mode_cs

    LaunchedEffect(tournament.id, canAccessRoom) {
        if (canAccessRoom) {
            onLoadRoom()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ArenaSurface,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
        ) {
            // Hero Image Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp),
            ) {
                ArenaDrawableImage(
                    resId = artRes,
                    contentDescription = tournament.title,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ArenaBackground.copy(alpha = 0.25f),
                                    ArenaSurface.copy(alpha = 0.96f),
                                )
                            )
                        ),
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .background(ArenaBackground.copy(alpha = 0.6f), RoundedCornerShape(50)),
                ) {
                    Icon(Icons.Rounded.Close, "Close", tint = Color.White)
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(tournament.parsedStatus)
                        TagBadge(tournament.parsedMode.name, if (tournament.parsedMode == MatchMode.BR) CyberGold else SkyCyan)
                        TagBadge(tournament.parsedFormat.name, ElectricIndigo)
                        TagBadge(
                            if (tournament.entryFee == 0L) "FREE" else "${tournament.entryFee} COINS",
                            if (tournament.entryFee == 0L) NeonMint else CoralFlame,
                        )
                    }
                    Text(
                        text = tournament.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary,
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Quick meta row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.Map, null, tint = SkyCyan, modifier = Modifier.size(16.dp))
                        Text(tournament.mapName, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.Schedule, null, tint = NeonMint, modifier = Modifier.size(16.dp))
                        Text(tournament.scheduleText, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }

                // 3 Stat Tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MiniStatTile("PRIZE POOL", tournament.prizePool.toString(), CyberGold, Modifier.weight(1f))
                    MiniStatTile("PER KILL", tournament.perKillPrize.toString(), SkyCyan, Modifier.weight(1f))
                    MiniStatTile(
                        "ENTRY",
                        if (tournament.entryFee == 0L) "FREE" else tournament.entryFee.toString(),
                        if (tournament.entryFee == 0L) NeonMint else CoralFlame,
                        Modifier.weight(1f),
                    )
                }

                SlotProgressBar(filled = tournament.filledSlots, max = tournament.maxSlots)

                // Inner Tabs: Overview / Room / Results
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ArenaSurfaceContainer)
                        .padding(4.dp),
                ) {
                    listOf("OVERVIEW", "ROOM ID", "RESULTS").forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) ElectricIndigo else Color.Transparent)
                                .clickable {
                                    sfx.tab()
                                    selectedTab = idx
                                }
                                .testTag("detail_tab_${idx}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color.White else TextSecondary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                when (selectedTab) {
                    0 -> {
                        // Overview & Rules
                        Surface(
                            color = ArenaSurfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ArenaBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Rounded.Shield, null, tint = NeonMint, modifier = Modifier.size(18.dp))
                                    Text("MATCH RULES & FAIR PLAY", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                }
                                HorizontalDivider(color = ArenaBorder)
                                val rules = tournament.rulesText.ifBlank {
                                    "• No emulators, panels, or third-party scripts.\n" +
                                        "• Join the custom room at least 10 minutes before match time.\n" +
                                        "• Use the exact IGN & UID saved in your FF Battle profile.\n" +
                                        "• Prizes are awarded in virtual FF Battle Coins after admin verification."
                                }
                                Text(rules, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }

                        if (!isJoined && tournament.parsedStatus == TournamentStatus.UPCOMING && tournament.remainingSlots > 0L) {
                            if (tournament.parsedFormat != MatchFormat.SOLO) {
                                OutlinedTextField(
                                    value = teamName,
                                    onValueChange = { teamName = it.take(40) },
                                    label = { Text("Team / Squad Name") },
                                    leadingIcon = { Icon(Icons.Rounded.Groups, null, tint = CyberGold) },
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
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            Surface(
                                color = ArenaSurfaceContainer,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ArenaBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text("Registering as", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                        Text("${profile.ign}  •  UID ${profile.ffUid}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Wallet", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                        Text("${profile.walletBalance} Coins", style = MaterialTheme.typography.titleSmall, color = CyberGold)
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        // Private Room ID & Password
                        when {
                            !canAccessRoom -> {
                                Surface(
                                    color = ArenaSurfaceContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, CoralFlame.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(Icons.Rounded.Lock, null, tint = CoralFlame, modifier = Modifier.size(34.dp))
                                        Text("ROOM LOCKED", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                        Text(
                                            "Join this tournament to unlock the private Custom Room ID and Password.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary,
                                        )
                                    }
                                }
                            }

                            roomLoading -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(color = NeonMint)
                                }
                            }

                            roomCreds == null || roomCreds.roomId.isBlank() -> {
                                Surface(
                                    color = ArenaSurfaceContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(Icons.Rounded.VpnKey, null, tint = ElectricIndigo, modifier = Modifier.size(32.dp))
                                        Text("Room Not Released Yet", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                        Text(
                                            "The admin will publish Room ID & Password here 10-15 mins before match start.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary,
                                        )
                                    }
                                }
                            }

                            else -> {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (matchEntry != null) {
                                        TagBadge("YOUR SLOT: #${matchEntry.slotNumber}", NeonMint)
                                    }
                                    CopyableCredentialBox("Room ID", roomCreds.roomId, onCopied)
                                    CopyableCredentialBox("Password", roomCreds.roomPassword, onCopied)
                                    if (roomCreds.note.isNotBlank()) {
                                        Text(
                                            text = "Note: ${roomCreds.note}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        // Winner & Results
                        if (tournament.winnerName.isBlank()) {
                            Surface(
                                color = ArenaSurfaceContainer,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, ArenaBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Rounded.EmojiEvents, null, tint = CyberGold, modifier = Modifier.size(34.dp))
                                    Text("Results Pending", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                    Text(
                                        "Winner, runner-up, and MVP will be posted once the match finishes.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                    )
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                ResultHighlightCard(
                                    title = "CHAMPION (#1)",
                                    name = tournament.winnerName,
                                    subtitle = tournament.winnerTeam.ifBlank { "Prize Pool: ${tournament.prizePool} Coins" },
                                    accent = CyberGold,
                                    icon = Icons.Rounded.EmojiEvents,
                                )
                                if (tournament.runnerUpName.isNotBlank()) {
                                    ResultHighlightCard(
                                        title = "RUNNER UP (#2)",
                                        name = tournament.runnerUpName,
                                        subtitle = "Second Place Finisher",
                                        accent = SkyCyan,
                                        icon = Icons.Rounded.MilitaryTech,
                                    )
                                }
                                if (tournament.mvpName.isNotBlank()) {
                                    ResultHighlightCard(
                                        title = "MVP / MOST KILLS",
                                        name = tournament.mvpName,
                                        subtitle = "Top Eliminator",
                                        accent = CoralFlame,
                                        icon = Icons.Rounded.Star,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Live Spectator Score Tracker shortcut
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        1.dp,
                        if (tournament.parsedStatus == TournamentStatus.LIVE) CoralFlame else ElectricIndigo.copy(alpha = 0.65f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            sfx.click()
                            onOpenLiveSpectator()
                        }
                        .testTag("detail_open_live_tracker"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (tournament.parsedStatus == TournamentStatus.LIVE) {
                                    BattleGradients.LiveRadarCardBrush
                                } else {
                                    BattleGradients.CyberSurfaceBrush
                                }
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            LiveRadarPulseBadge(
                                size = 18.dp,
                                color = if (tournament.parsedStatus == TournamentStatus.LIVE) CoralFlame else NeonMint,
                            )
                            Column {
                                Text(
                                    text = "LIVE SPECTATOR TRACKER",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                )
                                Text(
                                    text = "Real-time kills, survival ranks & points",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                        Text(
                            text = if (isAdmin) "MANAGE" else "OPEN",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (tournament.parsedStatus == TournamentStatus.LIVE) CoralFlame else NeonMint,
                        )
                    }
                }

                // Bottom Action CTA
                when {
                    isJoined -> {
                        Surface(
                            color = NeonMint.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, NeonMint.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = NeonMint, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "REGISTERED • SLOT #${matchEntry?.slotNumber ?: 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NeonMint,
                                )
                            }
                        }
                    }

                    tournament.parsedStatus == TournamentStatus.UPCOMING && tournament.remainingSlots > 0L -> {
                        val hasEnoughCoins = tournament.entryFee == 0L || profile.walletBalance >= tournament.entryFee
                        Button(
                            onClick = {
                                sfx.confirm()
                                onJoin(teamName)
                            },
                            enabled = !actionBusy && hasEnoughCoins && profile.accountActive,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (tournament.entryFee == 0L) NeonMint else CoralFlame,
                                contentColor = if (tournament.entryFee == 0L) OnNeonMint else Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("join_tournament_button"),
                        ) {
                            if (actionBusy) {
                                CircularProgressIndicator(Modifier.size(22.dp), Color.White, strokeWidth = 2.5.dp)
                            } else {
                                if (tournament.entryFee > 0L) {
                                    Icon(Icons.Rounded.MonetizationOn, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(
                                    text = when {
                                        !profile.accountActive -> "ACCOUNT SUSPENDED"
                                        !hasEnoughCoins -> "NEED ${tournament.entryFee} COINS"
                                        tournament.entryFee == 0L -> "JOIN FREE TOURNAMENT"
                                        else -> "JOIN FOR ${tournament.entryFee} COINS"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ResultHighlightCard(
    title: String,
    name: String,
    subtitle: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
) {
    Surface(
        color = ArenaSurfaceContainer,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                color = accent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = accent, modifier = Modifier.size(24.dp))
                }
            }
            Column {
                Text(title, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
                Text(name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
    }
}
