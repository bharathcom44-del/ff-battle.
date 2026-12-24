package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.EntryType
import com.example.data.MatchFormat
import com.example.data.MatchMode
import com.example.data.Tournament
import com.example.data.TournamentStatus
import com.example.data.UserProfile
import com.example.ui.components.ArenaDrawableImage
import com.example.ui.components.CoinChip
import com.example.ui.components.EmptyArenaState
import com.example.ui.components.SlotProgressBar
import com.example.ui.components.StatusPill
import com.example.ui.components.TagBadge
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
fun HomeScreen(
    profile: UserProfile,
    isAdmin: Boolean,
    tournamentsState: UiState<List<Tournament>>,
    joinedTournamentIds: Set<String>,
    onTournamentClick: (Tournament) -> Unit,
    onWalletClick: () -> Unit,
    onAdminCreateClick: () -> Unit,
) {
    var statusFilter by remember { mutableStateOf<TournamentStatus?>(null) }
    var modeFilter by remember { mutableStateOf<MatchMode?>(null) }
    var formatFilter by remember { mutableStateOf<MatchFormat?>(null) }
    var entryFilter by remember { mutableStateOf<EntryType?>(null) }

    val allTournaments = (tournamentsState as? UiState.Success)?.data ?: emptyList()
    val liveMatch = remember(allTournaments) {
        allTournaments.firstOrNull { it.parsedStatus == TournamentStatus.LIVE }
    }
    val filteredTournaments = remember(allTournaments, statusFilter, modeFilter, formatFilter, entryFilter) {
        allTournaments.filter { t ->
            (statusFilter == null || t.parsedStatus == statusFilter) &&
                (modeFilter == null || t.parsedMode == modeFilter) &&
                (formatFilter == null || t.parsedFormat == formatFilter) &&
                (entryFilter == null || t.parsedEntryType == entryFilter)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaBackground),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Top Brand Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CoralFlame.copy(alpha = 0.6f)),
                        modifier = Modifier.size(40.dp),
                    ) {
                        ArenaDrawableImage(
                            resId = R.drawable.ff_battle_icon,
                            contentDescription = "FF Battle",
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Column {
                        Text(
                            text = "FF BATTLE",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Hello, ${profile.ign}",
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonMint,
                        )
                    }
                }
                CoinChip(
                    coins = profile.walletBalance,
                    onClick = onWalletClick,
                    modifier = Modifier.testTag("home_wallet_chip"),
                )
            }
        }

        // Hero Banner (inspired by Invader Esports reference)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(176.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable {
                        liveMatch?.let(onTournamentClick)
                    },
            ) {
                ArenaDrawableImage(
                    resId = R.drawable.img_hero_battle,
                    contentDescription = "Featured FF Battle Championship",
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    ArenaBackground.copy(alpha = 0.92f),
                                    ArenaBackground.copy(alpha = 0.55f),
                                    Color.Transparent,
                                )
                            )
                        ),
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TagBadge(
                            text = if (liveMatch != null) "LIVE NOW" else "ARENA OPEN",
                            color = if (liveMatch != null) NeonMint else CoralFlame,
                        )
                        TagBadge(text = "BR & CS", color = ElectricIndigo)
                    }
                    Column {
                        Text(
                            text = liveMatch?.title ?: "DAILY FF TOURNAMENTS",
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = liveMatch?.let {
                                "${it.mapName} • ${it.parsedFormat.label} • Prize ${it.prizePool} Coins"
                            } ?: "Solo, Duo & Squad custom rooms • Instant room ID & results",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 2,
                        )
                    }
                }
            }
        }

        // Live strip banner when a live match exists
        if (liveMatch != null) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onTournamentClick(liveMatch) }
                        .testTag("home_live_strip"),
                    color = ArenaSurfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NeonMint.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            StatusPill(TournamentStatus.LIVE)
                            Column {
                                Text(
                                    text = liveMatch.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${liveMatch.mapName} • ${liveMatch.filledSlots}/${liveMatch.maxSlots} players",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                        Text(
                            text = "VIEW",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonMint,
                        )
                    }
                }
            }
        }

        // Status Tabs (All / Upcoming / Live / Completed)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ArenaSurfaceContainer)
                    .padding(4.dp),
            ) {
                val tabs = listOf(
                    null to "All",
                    TournamentStatus.UPCOMING to "Upcoming",
                    TournamentStatus.LIVE to "Live",
                    TournamentStatus.COMPLETED to "Done",
                )
                tabs.forEach { (status, label) ->
                    val selected = statusFilter == status
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) ElectricIndigo else Color.Transparent)
                            .clickable { statusFilter = status }
                            .testTag("home_status_${label.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) Color.White else TextSecondary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Mode / Format / Entry Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val chipColors = FilterChipDefaults.filterChipColors(
                    containerColor = ArenaSurface,
                    labelColor = TextSecondary,
                    selectedContainerColor = NeonMint.copy(alpha = 0.18f),
                    selectedLabelColor = NeonMint,
                )
                MatchMode.entries.forEach { mode ->
                    FilterChip(
                        selected = modeFilter == mode,
                        onClick = { modeFilter = if (modeFilter == mode) null else mode },
                        label = { Text(mode.name, fontWeight = FontWeight.Bold) },
                        colors = chipColors,
                    )
                }
                MatchFormat.entries.forEach { fmt ->
                    FilterChip(
                        selected = formatFilter == fmt,
                        onClick = { formatFilter = if (formatFilter == fmt) null else fmt },
                        label = { Text(fmt.label) },
                        colors = chipColors,
                    )
                }
                EntryType.entries.forEach { entry ->
                    FilterChip(
                        selected = entryFilter == entry,
                        onClick = { entryFilter = if (entryFilter == entry) null else entry },
                        label = { Text(entry.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ArenaSurface,
                            labelColor = TextSecondary,
                            selectedContainerColor = if (entry == EntryType.FREE) {
                                NeonMint.copy(alpha = 0.18f)
                            } else {
                                CoralFlame.copy(alpha = 0.2f)
                            },
                            selectedLabelColor = if (entry == EntryType.FREE) NeonMint else CoralFlame,
                        ),
                    )
                }
            }
        }

        // Tournament List Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "TOURNAMENTS (${filteredTournaments.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                if (isAdmin) {
                    Surface(
                        color = CoralFlame.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CoralFlame.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .clickable(onClick = onAdminCreateClick)
                            .testTag("home_admin_quick_create"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = CoralFlame, modifier = Modifier.size(16.dp))
                            Text(
                                text = "CREATE",
                                style = MaterialTheme.typography.labelSmall,
                                color = CoralFlame,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        // Content States
        when (tournamentsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = NeonMint)
                    }
                }
            }

            is UiState.Error -> {
                item {
                    EmptyArenaState(
                        icon = Icons.Rounded.LocalFireDepartment,
                        title = "Couldn't Load Tournaments",
                        subtitle = tournamentsState.message,
                    )
                }
            }

            is UiState.Success -> {
                if (filteredTournaments.isEmpty()) {
                    item {
                        EmptyArenaState(
                            icon = Icons.Rounded.SportsEsports,
                            title = if (allTournaments.isEmpty()) "No Tournaments Live Yet" else "No Matches Found",
                            subtitle = if (allTournaments.isEmpty()) {
                                if (isAdmin) "Tap Create Tournament to launch your first BR or CS match."
                                else "Check back soon — new Solo, Duo & Squad rooms drop daily!"
                            } else {
                                "Try clearing one of the mode, format, or entry filters."
                            },
                            action = if (allTournaments.isEmpty() && isAdmin) {
                                {
                                    Button(
                                        onClick = onAdminCreateClick,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NeonMint,
                                            contentColor = OnNeonMint,
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("CREATE TOURNAMENT", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            } else null,
                        )
                    }
                } else {
                    items(filteredTournaments, key = { it.id }) { tournament ->
                        TournamentCard(
                            tournament = tournament,
                            joined = joinedTournamentIds.contains(tournament.id),
                            onClick = { onTournamentClick(tournament) },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TournamentCard(
    tournament: Tournament,
    joined: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val artRes = if (tournament.parsedMode == MatchMode.BR) R.drawable.img_mode_br else R.drawable.img_mode_cs
    val isFree = tournament.entryFee == 0L

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("tournament_card_${tournament.id}"),
        color = ArenaSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            when {
                joined -> NeonMint.copy(alpha = 0.55f)
                tournament.parsedStatus == TournamentStatus.LIVE -> NeonMint.copy(alpha = 0.4f)
                else -> ArenaBorder
            },
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Mode artwork thumbnail
                Box(
                    modifier = Modifier
                        .size(width = 104.dp, height = 96.dp)
                        .clip(RoundedCornerShape(12.dp)),
                ) {
                    ArenaDrawableImage(
                        resId = artRes,
                        contentDescription = tournament.parsedMode.label,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, ArenaBackground.copy(alpha = 0.78f))
                                )
                            ),
                    )
                    TagBadge(
                        text = tournament.parsedMode.name,
                        color = if (tournament.parsedMode == MatchMode.BR) CyberGold else SkyCyan,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp),
                    )
                    Text(
                        text = tournament.parsedFormat.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(7.dp),
                    )
                }

                // Right info
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusPill(tournament.parsedStatus)
                        if (joined) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = "Joined",
                                    tint = NeonMint,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "JOINED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonMint,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    Text(
                        text = tournament.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Rounded.Map, null, tint = TextMuted, modifier = Modifier.size(13.dp))
                            Text(
                                text = tournament.mapName,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Rounded.Schedule, null, tint = TextMuted, modifier = Modifier.size(13.dp))
                            Text(
                                text = tournament.scheduleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Winner preview when completed
                    if (tournament.parsedStatus == TournamentStatus.COMPLETED && tournament.winnerName.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, null, tint = CyberGold, modifier = Modifier.size(14.dp))
                            Text(
                                text = "Winner: ${tournament.winnerName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyberGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "PRIZE: ${tournament.prizePool}",
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = CyberGold,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "KILL: ${tournament.perKillPrize}",
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = SkyCyan,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SlotProgressBar(
                    filled = tournament.filledSlots,
                    max = tournament.maxSlots,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = onClick,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when {
                            joined -> ElectricIndigo
                            tournament.parsedStatus != TournamentStatus.UPCOMING -> ArenaSurfaceContainer
                            isFree -> NeonMint
                            else -> CoralFlame
                        },
                        contentColor = when {
                            joined -> Color.White
                            tournament.parsedStatus != TournamentStatus.UPCOMING -> TextPrimary
                            isFree -> OnNeonMint
                            else -> Color.White
                        },
                    ),
                    modifier = Modifier.height(48.dp),
                ) {
                    if (!joined && tournament.parsedStatus == TournamentStatus.UPCOMING && !isFree) {
                        Icon(Icons.Rounded.MonetizationOn, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = when {
                            joined -> "ROOM / VIEW"
                            tournament.parsedStatus == TournamentStatus.COMPLETED -> "RESULTS"
                            tournament.parsedStatus == TournamentStatus.LIVE -> "LIVE VIEW"
                            tournament.remainingSlots <= 0L -> "FULL"
                            isFree -> "JOIN FREE"
                            else -> "JOIN ${tournament.entryFee}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}
