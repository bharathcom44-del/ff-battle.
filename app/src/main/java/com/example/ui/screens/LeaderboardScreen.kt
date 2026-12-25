package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LeaderboardEntry
import com.example.data.LeaderboardMetric
import com.example.data.UserProfile
import com.example.ui.components.EmptyArenaState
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
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LeaderboardScreen(
    currentUser: UserProfile,
    isAdmin: Boolean,
    selectedMetric: LeaderboardMetric,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    actionBusy: Boolean,
    onSelectMetric: (LeaderboardMetric) -> Unit,
    onSyncLeaderboard: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val metricColor = when (selectedMetric) {
        LeaderboardMetric.WINNINGS -> CyberGold
        LeaderboardMetric.KILLS -> CoralFlame
        LeaderboardMetric.WINS -> NeonMint
    }

    val entries = (leaderboardState as? UiState.Success)?.data ?: emptyList()
    val myRankIndex = entries.indexOfFirst { it.userId == currentUser.userId }
    val myRankLabel = if (myRankIndex >= 0) "#${myRankIndex + 1}" else "Unranked"
    val myScore = when (selectedMetric) {
        LeaderboardMetric.WINNINGS -> currentUser.totalEarned
        LeaderboardMetric.KILLS -> currentUser.totalKills
        LeaderboardMetric.WINS -> currentUser.wins
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaBackground),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("leaderboard_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = TextPrimary,
                            )
                        }
                        Column {
                            Text(
                                text = "GLOBAL RANKINGS",
                                style = MaterialTheme.typography.headlineLarge,
                                color = TextPrimary,
                            )
                            Text(
                                text = "Top FF Battle players synced live from Firestore",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }

                    if (isAdmin) {
                        IconButton(
                            onClick = onSyncLeaderboard,
                            enabled = !actionBusy,
                            modifier = Modifier.testTag("leaderboard_sync_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = "Sync all player stats",
                                tint = NeonMint,
                            )
                        }
                    }
                }
            }

            // Segmented Metric Selector (Winnings / Kills / Wins)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ArenaSurfaceContainer)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    LeaderboardMetric.entries.forEach { metric ->
                        val selected = metric == selectedMetric
                        val accent = when (metric) {
                            LeaderboardMetric.WINNINGS -> CyberGold
                            LeaderboardMetric.KILLS -> CoralFlame
                            LeaderboardMetric.WINS -> NeonMint
                        }
                        val icon = when (metric) {
                            LeaderboardMetric.WINNINGS -> Icons.Rounded.MonetizationOn
                            LeaderboardMetric.KILLS -> Icons.Rounded.LocalFireDepartment
                            LeaderboardMetric.WINS -> Icons.Rounded.EmojiEvents
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) accent.copy(alpha = 0.22f) else Color.Transparent
                                )
                                .clickable { onSelectMetric(metric) }
                                .testTag("leaderboard_tab_${metric.name.lowercase()}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) accent else TextSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = metric.label.uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) accent else TextSecondary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            when (leaderboardState) {
                is UiState.Loading -> item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = metricColor)
                    }
                }

                is UiState.Error -> item {
                    EmptyArenaState(
                        icon = Icons.Rounded.EmojiEvents,
                        title = "Rankings Unavailable",
                        subtitle = leaderboardState.message,
                    )
                }

                is UiState.Success -> {
                    if (entries.isEmpty()) {
                        item {
                            EmptyArenaState(
                                icon = Icons.Rounded.EmojiEvents,
                                title = "No Ranked Players Yet",
                                subtitle = "Play tournaments and claim victories to climb the global FF Battle leaderboard!",
                            )
                        }
                    } else {
                        // Top 3 Podium
                        item {
                            ChampionsPodium(
                                entries = entries.take(3),
                                metric = selectedMetric,
                                metricColor = metricColor,
                                currentUserId = currentUser.userId,
                            )
                        }

                        // Remaining rows (#4+)
                        val remaining = entries.drop(3)
                        if (remaining.isNotEmpty()) {
                            item {
                                Text(
                                    text = "CONTENDERS",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                            itemsIndexed(
                                items = remaining,
                                key = { _, item -> item.userId.ifBlank { item.id } },
                            ) { idx, entry ->
                                val rank = idx + 4
                                LeaderboardRow(
                                    rank = rank,
                                    entry = entry,
                                    metric = selectedMetric,
                                    metricColor = metricColor,
                                    isMe = entry.userId == currentUser.userId,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sticky bottom "YOUR RANK" card
        Surface(
            color = ArenaSurface,
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
            border = BorderStroke(1.dp, metricColor.copy(alpha = 0.45f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .testTag("leaderboard_my_rank_bar"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        color = metricColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, metricColor.copy(alpha = 0.55f)),
                    ) {
                        Text(
                            text = myRankLabel,
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.titleSmall,
                            color = metricColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                    Column {
                        Text(
                            text = currentUser.ign,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${currentUser.wins}W • ${currentUser.totalKills}K • ${currentUser.matchesPlayed} Matches",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = myScore.toString(),
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.headlineMedium,
                        color = metricColor,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = selectedMetric.unit.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChampionsPodium(
    entries: List<LeaderboardEntry>,
    metric: LeaderboardMetric,
    metricColor: Color,
    currentUserId: String,
) {
    val first = entries.getOrNull(0)
    val second = entries.getOrNull(1)
    val third = entries.getOrNull(2)

    Surface(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Brush.linearGradient(listOf(CyberGold.copy(alpha = 0.6f), ElectricIndigo.copy(alpha = 0.5f)))),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1E1B36), ArenaSurface)
                    )
                )
                .padding(horizontal = 10.dp, vertical = 18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                // #2 Left
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.BottomCenter) {
                    if (second != null) {
                        PodiumPedestal(
                            rank = 2,
                            entry = second,
                            metric = metric,
                            accent = SkyCyan,
                            metricColor = metricColor,
                            avatarSizeDp = 54,
                            pedestalHeightDp = 76,
                            isMe = second.userId == currentUserId,
                        )
                    }
                }
                // #1 Center
                Box(modifier = Modifier.weight(1.15f), contentAlignment = Alignment.BottomCenter) {
                    if (first != null) {
                        PodiumPedestal(
                            rank = 1,
                            entry = first,
                            metric = metric,
                            accent = CyberGold,
                            metricColor = metricColor,
                            avatarSizeDp = 68,
                            pedestalHeightDp = 98,
                            isMe = first.userId == currentUserId,
                        )
                    }
                }
                // #3 Right
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.BottomCenter) {
                    if (third != null) {
                        PodiumPedestal(
                            rank = 3,
                            entry = third,
                            metric = metric,
                            accent = CoralFlame,
                            metricColor = metricColor,
                            avatarSizeDp = 54,
                            pedestalHeightDp = 64,
                            isMe = third.userId == currentUserId,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PodiumPedestal(
    rank: Int,
    entry: LeaderboardEntry,
    metric: LeaderboardMetric,
    accent: Color,
    metricColor: Color,
    avatarSizeDp: Int,
    pedestalHeightDp: Int,
    isMe: Boolean,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (rank == 1) {
            Icon(
                imageVector = Icons.Rounded.MilitaryTech,
                contentDescription = "Champion",
                tint = CyberGold,
                modifier = Modifier
                    .size(28.dp)
                    .offset(y = 4.dp),
            )
        }
        Box(
            modifier = Modifier
                .size(avatarSizeDp.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.22f))
                .padding(3.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                color = ArenaSurfaceContainer,
                shape = CircleShape,
                border = BorderStroke(2.dp, accent),
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = entry.ign.take(2).uppercase(),
                        style = if (rank == 1) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = entry.ign,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        if (isMe) {
            TagBadge("YOU", NeonMint)
        }
        Spacer(Modifier.height(6.dp))
        Surface(
            color = accent.copy(alpha = 0.14f),
            shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 6.dp, bottomEnd = 6.dp),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(pedestalHeightDp.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = entry.scoreFor(metric).toString(),
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.titleLarge,
                    color = metricColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Text(
                    text = metric.unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun LeaderboardRow(
    rank: Int,
    entry: LeaderboardEntry,
    metric: LeaderboardMetric,
    metricColor: Color,
    isMe: Boolean,
) {
    Surface(
        color = if (isMe) NeonMint.copy(alpha = 0.08f) else ArenaSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (isMe) NeonMint.copy(alpha = 0.55f) else ArenaBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                color = ArenaSurfaceContainer,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "#$rank",
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isMe) NeonMint else TextSecondary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = entry.ign,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isMe) TagBadge("YOU", NeonMint)
                }
                Text(
                    text = buildString {
                        if (entry.teamName.isNotBlank()) {
                            append(entry.teamName)
                            append(" • ")
                        }
                        append("${entry.wins}W • ${entry.totalKills}K • ${entry.matchesPlayed}M")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = entry.scoreFor(metric).toString(),
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.titleLarge,
                    color = metricColor,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = metric.unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
        }
    }
}
