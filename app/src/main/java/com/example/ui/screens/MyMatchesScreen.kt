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
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Tournament
import com.example.data.TournamentStatus
import com.example.data.UserMatchEntry
import com.example.ui.components.EmptyArenaState
import com.example.ui.components.StatusPill
import com.example.ui.components.TagBadge
import com.example.ui.state.UiState
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceContainer
import com.example.ui.theme.CyberGold
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonMint
import com.example.ui.theme.OnNeonMint
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MyMatchesScreen(
    matchesState: UiState<List<UserMatchEntry>>,
    tournaments: List<Tournament>,
    onOpenTournament: (UserMatchEntry) -> Unit,
    onExploreClick: () -> Unit,
) {
    var statusFilter by remember { mutableStateOf<TournamentStatus?>(null) }
    val tournamentMap = remember(tournaments) { tournaments.associateBy { it.id } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaBackground),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text("MY MATCHES", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            Text(
                "View joined slots, Room ID & Password, and match results.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ArenaSurfaceContainer)
                    .padding(4.dp),
            ) {
                listOf(
                    null to "All",
                    TournamentStatus.UPCOMING to "Upcoming",
                    TournamentStatus.LIVE to "Live",
                    TournamentStatus.COMPLETED to "Results",
                ).forEach { (status, label) ->
                    val active = statusFilter == status
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (active) ElectricIndigo else Color.Transparent)
                            .clickable { statusFilter = status }
                            .testTag("matches_filter_${label.lowercase()}"),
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
        }

        when (matchesState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NeonMint)
            }

            is UiState.Error -> EmptyArenaState(
                icon = Icons.Rounded.SportsEsports,
                title = "Couldn't Load Matches",
                subtitle = matchesState.message,
            )

            is UiState.Success -> {
                val entries = matchesState.data.filter { entry ->
                    val liveStatus = tournamentMap[entry.tournamentId]?.parsedStatus ?: entry.parsedStatus
                    statusFilter == null || liveStatus == statusFilter
                }
                if (entries.isEmpty()) {
                    EmptyArenaState(
                        icon = Icons.Rounded.SportsEsports,
                        title = "No Matches Yet",
                        subtitle = "Join a Solo, Duo, or Squad tournament to unlock your slot and Room ID.",
                        action = {
                            Button(
                                onClick = onExploreClick,
                                colors = ButtonDefaults.buttonColors(containerColor = NeonMint, contentColor = OnNeonMint),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text("BROWSE TOURNAMENTS", style = MaterialTheme.typography.labelLarge)
                            }
                        },
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(entries, key = { it.tournamentId }) { entry ->
                            val liveT = tournamentMap[entry.tournamentId]
                            val effectiveStatus = liveT?.parsedStatus ?: entry.parsedStatus
                            val roomReady = liveT?.roomReleased == true
                            val winner = liveT?.winnerName?.takeIf { it.isNotBlank() } ?: entry.winnerName

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenTournament(entry) },
                                color = ArenaSurface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        entry.rank == 1L -> CyberGold.copy(alpha = 0.6f)
                                        roomReady && effectiveStatus != TournamentStatus.COMPLETED -> NeonMint.copy(alpha = 0.55f)
                                        else -> ArenaBorder
                                    },
                                ),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusPill(effectiveStatus)
                                            TagBadge("SLOT #${entry.slotNumber}", NeonMint)
                                            TagBadge("${entry.mode} • ${entry.format}", SkyCyan)
                                        }
                                    }

                                    Text(
                                        text = entry.tournamentTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${entry.mapName}  •  ${entry.scheduleText}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )

                                    if (effectiveStatus == TournamentStatus.COMPLETED) {
                                        Surface(
                                            color = CyberGold.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Rounded.EmojiEvents, null, tint = CyberGold, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text = if (entry.rank == 1L) "YOU WON #1!" else "Winner: ${winner.ifBlank { "TBD" }}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = CyberGold,
                                                    )
                                                }
                                                if (entry.prizeAwarded > 0L) {
                                                    Text(
                                                        text = "+${entry.prizeAwarded} COINS",
                                                        fontFamily = MonoFontFamily,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = NeonMint,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Surface(
                                            color = if (roomReady) NeonMint.copy(alpha = 0.12f) else ArenaSurfaceContainer,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        Icons.Rounded.VpnKey,
                                                        null,
                                                        tint = if (roomReady) NeonMint else TextSecondary,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        text = if (roomReady) "Room ID & Password Ready" else "Waiting for Admin to Release Room",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (roomReady) NeonMint else TextSecondary,
                                                    )
                                                }
                                                Text(
                                                    text = "OPEN",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (roomReady) NeonMint else ElectricIndigo,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
