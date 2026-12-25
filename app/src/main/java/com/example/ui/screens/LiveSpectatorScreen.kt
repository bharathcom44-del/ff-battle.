package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AliveStatus
import com.example.data.LiveScoreEntry
import com.example.data.SpectatorSort
import com.example.data.Tournament
import com.example.data.TournamentStatus
import com.example.ui.components.BooyahCrownBadge
import com.example.ui.components.KillReticleBadge
import com.example.ui.components.LiveRadarPulseBadge
import com.example.ui.components.RankTierShieldBadge
import com.example.ui.components.SquadModeEmblem
import com.example.ui.components.rememberBattleSfx
import com.example.ui.state.UiState
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceContainer
import com.example.ui.theme.ArenaSurfaceHigh
import com.example.ui.theme.BattleAmber
import com.example.ui.theme.BattleGradients
import com.example.ui.theme.CoralFlame
import com.example.ui.theme.CoralFlameDark
import com.example.ui.theme.CyberGold
import com.example.ui.theme.CyberGoldDark
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.NeonMint
import com.example.ui.theme.NeonMintDark
import com.example.ui.theme.OnNeonMint
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LiveSpectatorScreen(
    tournament: Tournament,
    scoresState: UiState<List<LiveScoreEntry>>,
    isAdmin: Boolean,
    actionBusy: Boolean,
    onBack: () -> Unit,
    onSeedFromRegistrations: () -> Unit,
    onUpsertScore: (
        entryId: String?,
        playerUid: String,
        ign: String,
        teamName: String,
        slotNumber: Long,
        kills: Long,
        survivalRank: Long,
        aliveStatus: AliveStatus,
        quiet: Boolean,
    ) -> Unit,
    onDeleteScore: (entryId: String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val sfx = rememberBattleSfx()

    var sortMode by remember { mutableStateOf(SpectatorSort.POINTS) }
    var showAddDialog by remember { mutableStateOf(false) }

    val neonBorder = BattleGradients.rememberAnimatedNeonBorderBrush(
        colors = listOf(CoralFlame, BattleAmber, CyberGold, NeonMint, CoralFlame),
        durationMs = 3400,
    )

    Scaffold(
        containerColor = ArenaBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ArenaSurface)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        sfx.click()
                        onBack()
                    },
                    modifier = Modifier.testTag("spectator_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (tournament.parsedStatus == TournamentStatus.LIVE) {
                            LiveRadarPulseBadge(size = 16.dp, color = CoralFlame)
                        } else {
                            BooyahCrownBadge(size = 18.dp)
                        }
                        Text(
                            text = if (tournament.parsedStatus == TournamentStatus.LIVE) {
                                "LIVE SPECTATOR"
                            } else {
                                "SCORE TRACKER"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                        )
                    }
                    Text(
                        text = "${tournament.title} · ${tournament.mapName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isAdmin) {
                    IconButton(
                        onClick = {
                            sfx.click()
                            showAddDialog = true
                        },
                        modifier = Modifier.testTag("spectator_add_entry_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add player live score",
                            tint = NeonMint,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .align(Alignment.CenterHorizontally),
                contentAlignment = Alignment.TopCenter,
            ) {
                val entries = (scoresState as? UiState.Success)?.data.orEmpty()
                val sorted = remember(entries, sortMode) {
                    when (sortMode) {
                        SpectatorSort.RANK -> entries.sortedWith(
                            compareBy<LiveScoreEntry> {
                                when (it.parsedAliveStatus) {
                                    AliveStatus.WINNER -> 0
                                    AliveStatus.ALIVE -> 1
                                    AliveStatus.ELIMINATED -> 2
                                }
                            }.thenBy { if (it.survivalRank > 0L) it.survivalRank else 999L }
                                .thenByDescending { it.kills }
                        )
                        SpectatorSort.KILLS -> entries.sortedWith(
                            compareByDescending<LiveScoreEntry> { it.kills }
                                .thenByDescending { it.points }
                                .thenBy { it.slotNumber }
                        )
                        SpectatorSort.POINTS -> entries.sortedWith(
                            compareByDescending<LiveScoreEntry> { it.points }
                                .thenByDescending { it.kills }
                                .thenBy { if (it.survivalRank > 0L) it.survivalRank else 999L }
                        )
                    }
                }

                val aliveCount = entries.count {
                    it.parsedAliveStatus == AliveStatus.ALIVE || it.parsedAliveStatus == AliveStatus.WINNER
                }
                val totalKills = entries.sumOf { it.kills }
                val leader = sorted.firstOrNull()

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Live Hero Telemetry Banner
                    item(key = "hero_banner") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 1.5.dp,
                                    brush = neonBorder,
                                    shape = RoundedCornerShape(20.dp),
                                ),
                            shape = RoundedCornerShape(20.dp),
                            color = Color.Transparent,
                        ) {
                            Column(
                                modifier = Modifier
                                    .background(BattleGradients.SpectatorHeaderBrush)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        SquadModeEmblem(format = tournament.format, size = 22.dp, tint = NeonMint)
                                        Text(
                                            text = "${tournament.mode} · ${tournament.format}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = NeonMint,
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (tournament.parsedStatus == TournamentStatus.LIVE) {
                                            CoralFlameDark
                                        } else {
                                            ArenaSurfaceHigh
                                        },
                                    ) {
                                        Text(
                                            text = if (tournament.parsedStatus == TournamentStatus.LIVE) {
                                                "LIVE FEED"
                                            } else {
                                                tournament.status
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (tournament.parsedStatus == TournamentStatus.LIVE) {
                                                CoralFlame
                                            } else {
                                                TextSecondary
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    SpectatorKpiTile(
                                        label = "ALIVE",
                                        value = "$aliveCount/${entries.size.coerceAtLeast(tournament.filledSlots.toInt())}",
                                        accent = NeonMint,
                                        modifier = Modifier.weight(1f),
                                    )
                                    SpectatorKpiTile(
                                        label = "TOTAL KILLS",
                                        value = totalKills.toString(),
                                        accent = CoralFlame,
                                        modifier = Modifier.weight(1f),
                                    )
                                    SpectatorKpiTile(
                                        label = "PRIZE POOL",
                                        value = "${tournament.prizePool}",
                                        accent = CyberGold,
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                if (leader != null) {
                                    HorizontalDivider(color = ArenaBorder.copy(alpha = 0.6f))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        BooyahCrownBadge(size = 26.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "CURRENT LEADER",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CyberGold,
                                            )
                                            Text(
                                                text = leader.ign + if (leader.teamName.isNotBlank()) " · ${leader.teamName}" else "",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Text(
                                            text = "${leader.points} PTS",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = CyberGold,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Admin quick action toolbar
                    if (isAdmin) {
                        item(key = "admin_toolbar") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = {
                                        sfx.confirm()
                                        onSeedFromRegistrations()
                                    },
                                    enabled = !actionBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricIndigo,
                                        contentColor = Color.White,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("spectator_import_players_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.GroupAdd,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Import Joined", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        sfx.click()
                                        showAddDialog = true
                                    },
                                    border = BorderStroke(1.dp, NeonMint),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonMint),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("spectator_add_player_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Player", maxLines = 1)
                                }
                            }
                        }
                    }

                    // Sort Toggle Bar
                    item(key = "sort_tabs") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ArenaSurfaceContainer)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SpectatorSort.entries.forEach { tab ->
                                val selected = sortMode == tab
                                val bg by animateColorAsState(
                                    targetValue = if (selected) NeonMint else Color.Transparent,
                                    label = "spectator_sort_bg",
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bg)
                                        .clickable {
                                            sfx.tab()
                                            sortMode = tab
                                        }
                                        .testTag("spectator_sort_${tab.name.lowercase()}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = tab.label.uppercase(),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) OnNeonMint else TextSecondary,
                                    )
                                }
                            }
                        }
                    }

                    // Body states
                    when (scoresState) {
                        is UiState.Loading -> {
                            item(key = "loading") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 48.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(color = NeonMint)
                                }
                            }
                        }
                        is UiState.Error -> {
                            item(key = "error") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = CoralFlameDark,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = scoresState.message,
                                        color = TextPrimary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(16.dp),
                                    )
                                }
                            }
                        }
                        is UiState.Success -> {
                            if (sorted.isEmpty()) {
                                item(key = "empty") {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = ArenaSurfaceContainer,
                                        border = BorderStroke(1.dp, ArenaBorder),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(28.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.SportsEsports,
                                                contentDescription = null,
                                                tint = TextMuted,
                                                modifier = Modifier.size(44.dp),
                                            )
                                            Text(
                                                text = "No Live Scores Yet",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary,
                                            )
                                            Text(
                                                text = if (isAdmin) {
                                                    "Tap 'Import Joined' to load registered players into the live scoreboard or add a player manually."
                                                } else {
                                                    "Live kill counts and survival rankings will appear here in real time once the room admin begins tracking."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                            )
                                        }
                                    }
                                }
                            } else {
                                itemsIndexed(
                                    items = sorted,
                                    key = { _, item -> item.id.ifBlank { "${item.slotNumber}_${item.ign}" } },
                                ) { index, entry ->
                                    SpectatorScoreCard(
                                        position = index + 1,
                                        entry = entry,
                                        isAdmin = isAdmin,
                                        onKillDelta = { delta ->
                                            val newKills = (entry.kills + delta).coerceIn(0L, 100L)
                                            if (newKills != entry.kills) {
                                                sfx.click()
                                                onUpsertScore(
                                                    entry.id,
                                                    entry.playerUid,
                                                    entry.ign,
                                                    entry.teamName,
                                                    entry.slotNumber,
                                                    newKills,
                                                    entry.survivalRank,
                                                    entry.parsedAliveStatus,
                                                    true,
                                                )
                                            }
                                        },
                                        onRankDelta = { delta ->
                                            val newRank = (entry.survivalRank + delta).coerceIn(0L, 100L)
                                            if (newRank != entry.survivalRank) {
                                                sfx.click()
                                                onUpsertScore(
                                                    entry.id,
                                                    entry.playerUid,
                                                    entry.ign,
                                                    entry.teamName,
                                                    entry.slotNumber,
                                                    entry.kills,
                                                    newRank,
                                                    entry.parsedAliveStatus,
                                                    true,
                                                )
                                            }
                                        },
                                        onStatusChange = { newStatus ->
                                            sfx.confirm()
                                            val autoRank = if (newStatus == AliveStatus.WINNER) 1L else entry.survivalRank
                                            onUpsertScore(
                                                entry.id,
                                                entry.playerUid,
                                                entry.ign,
                                                entry.teamName,
                                                entry.slotNumber,
                                                entry.kills,
                                                autoRank,
                                                newStatus,
                                                true,
                                            )
                                        },
                                        onDelete = {
                                            sfx.click()
                                            onDeleteScore(entry.id)
                                        },
                                    )
                                }
                            }
                        }
                    }

                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }

    if (showAddDialog) {
        val nextSlot = ((scoresState as? UiState.Success)?.data?.maxOfOrNull { it.slotNumber } ?: 0L) + 1L
        AddLiveScoreDialog(
            defaultSlot = nextSlot.coerceIn(1L, 100L),
            onDismiss = { showAddDialog = false },
            onSave = { ign, team, slot, kills, rank, status ->
                sfx.confirm()
                onUpsertScore(null, "", ign, team, slot, kills, rank, status, false)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun SpectatorKpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = ArenaSurface.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SpectatorScoreCard(
    position: Int,
    entry: LiveScoreEntry,
    isAdmin: Boolean,
    onKillDelta: (Long) -> Unit,
    onRankDelta: (Long) -> Unit,
    onStatusChange: (AliveStatus) -> Unit,
    onDelete: () -> Unit,
) {
    val status = entry.parsedAliveStatus
    val statusColor = when (status) {
        AliveStatus.WINNER -> CyberGold
        AliveStatus.ALIVE -> NeonMint
        AliveStatus.ELIMINATED -> CoralFlame
    }
    val statusBg = when (status) {
        AliveStatus.WINNER -> CyberGoldDark
        AliveStatus.ALIVE -> NeonMintDark
        AliveStatus.ELIMINATED -> CoralFlameDark
    }
    val cardBrush = when {
        status == AliveStatus.WINNER || position == 1 -> BattleGradients.ChampionGoldBrush
        position == 2 -> Brush.horizontalGradient(listOf(ArenaSurfaceHigh, ArenaSurfaceContainer))
        else -> Brush.horizontalGradient(listOf(ArenaSurfaceContainer, ArenaSurface))
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = if (position == 1 || status == AliveStatus.WINNER) 1.5.dp else 1.dp,
            color = if (status == AliveStatus.WINNER) CyberGold else if (position == 1) NeonMint.copy(alpha = 0.65f) else ArenaBorder,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .background(cardBrush)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Rank shield
                Box(contentAlignment = Alignment.Center) {
                    RankTierShieldBadge(rank = position, size = 34.dp)
                    Text(
                        text = "#$position",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = entry.ign,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (status == AliveStatus.ELIMINATED) TextSecondary else TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (status == AliveStatus.WINNER) {
                            BooyahCrownBadge(size = 18.dp)
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "SLOT #${entry.slotNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SkyCyan,
                        )
                        if (entry.teamName.isNotBlank()) {
                            Text(
                                text = entry.teamName,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Status badge
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusBg,
                ) {
                    Text(
                        text = status.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // Live Stats Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    KillReticleBadge(size = 18.dp, tint = CoralFlame)
                    Text(
                        text = "${entry.kills} Kills",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Groups,
                        contentDescription = null,
                        tint = SkyCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (entry.survivalRank > 0L) "Rank #${entry.survivalRank}" else "Surviving",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EmojiEvents,
                        contentDescription = null,
                        tint = CyberGold,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "${entry.points} PTS",
                        style = MaterialTheme.typography.titleSmall,
                        color = CyberGold,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Admin live control bar
            if (isAdmin) {
                HorizontalDivider(color = ArenaBorder.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Kills stepper
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("K:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        IconButton(
                            onClick = { onKillDelta(-1) },
                            modifier = Modifier.testTag("score_kill_minus_${entry.slotNumber}"),
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease kills", tint = CoralFlame, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = { onKillDelta(1) },
                            modifier = Modifier.testTag("score_kill_plus_${entry.slotNumber}"),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Increase kills", tint = NeonMint, modifier = Modifier.size(18.dp))
                        }
                    }

                    // Survival rank stepper
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("R:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        IconButton(
                            onClick = { onRankDelta(-1) },
                            modifier = Modifier.testTag("score_rank_minus_${entry.slotNumber}"),
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Improve rank", tint = SkyCyan, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = { onRankDelta(1) },
                            modifier = Modifier.testTag("score_rank_plus_${entry.slotNumber}"),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Increase rank number", tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("score_delete_${entry.slotNumber}"),
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove player", tint = TextMuted, modifier = Modifier.size(18.dp))
                    }
                }

                // Status cycle pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AliveStatus.entries.forEach { st ->
                        val active = st == status
                        val pillColor = when (st) {
                            AliveStatus.WINNER -> CyberGold
                            AliveStatus.ALIVE -> NeonMint
                            AliveStatus.ELIMINATED -> CoralFlame
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) pillColor.copy(alpha = 0.22f) else ArenaSurface,
                            border = BorderStroke(1.dp, if (active) pillColor else ArenaBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onStatusChange(st) }
                                .testTag("score_status_${st.name.lowercase()}_${entry.slotNumber}"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = st.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) pillColor else TextMuted,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddLiveScoreDialog(
    defaultSlot: Long,
    onDismiss: () -> Unit,
    onSave: (
        ign: String,
        teamName: String,
        slotNumber: Long,
        kills: Long,
        survivalRank: Long,
        aliveStatus: AliveStatus,
    ) -> Unit,
) {
    var ign by remember { mutableStateOf("") }
    var teamName by remember { mutableStateOf("") }
    var slotText by remember { mutableStateOf(defaultSlot.toString()) }
    var killsText by remember { mutableStateOf("0") }
    var rankText by remember { mutableStateOf("0") }
    var status by remember { mutableStateOf(AliveStatus.ALIVE) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaSurface,
        title = { Text("Add Live Score Entry", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = ign,
                    onValueChange = { ign = it; errorMsg = null },
                    label = { Text("Player IGN") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("live_entry_ign_input"),
                )
                OutlinedTextField(
                    value = teamName,
                    onValueChange = { teamName = it },
                    label = { Text("Team / Squad (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = slotText,
                        onValueChange = { slotText = it.filter(Char::isDigit) },
                        label = { Text("Slot #") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = killsText,
                        onValueChange = { killsText = it.filter(Char::isDigit) },
                        label = { Text("Kills") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = rankText,
                        onValueChange = { rankText = it.filter(Char::isDigit) },
                        label = { Text("Rank") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AliveStatus.entries.forEach { st ->
                        val selected = status == st
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) NeonMintDark else ArenaSurfaceContainer,
                            border = BorderStroke(1.dp, if (selected) NeonMint else ArenaBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable { status = st },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = st.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) NeonMint else TextSecondary,
                                )
                            }
                        }
                    }
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, color = CoralFlame, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = ign.trim()
                    if (clean.length !in 2..30) {
                        errorMsg = "IGN must be 2–30 characters."
                        return@Button
                    }
                    onSave(
                        clean,
                        teamName.trim(),
                        slotText.toLongOrNull()?.coerceIn(1L, 100L) ?: defaultSlot,
                        killsText.toLongOrNull()?.coerceIn(0L, 100L) ?: 0L,
                        rankText.toLongOrNull()?.coerceIn(0L, 100L) ?: 0L,
                        status,
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonMint, contentColor = OnNeonMint),
                modifier = Modifier.testTag("live_entry_save_button"),
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
    )
}
