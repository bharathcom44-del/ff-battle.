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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import com.example.data.MatchFormat
import com.example.data.MatchMode
import com.example.data.Tournament
import com.example.data.TournamentStatus
import com.example.ui.components.BattleFlameBadge
import com.example.ui.components.LiveRadarPulseBadge
import com.example.ui.components.SquadModeEmblem
import com.example.ui.components.rememberBattleSfx
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceContainer
import com.example.ui.theme.ArenaSurfaceHigh
import com.example.ui.theme.BattleGradients
import com.example.ui.theme.CoralFlame
import com.example.ui.theme.CyberGold
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.ElectricIndigoDark
import com.example.ui.theme.NeonMint
import com.example.ui.theme.NeonMintDark
import com.example.ui.theme.OnNeonMint
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class CalendarDayCell(
    val isoDate: String,
    val dayOfWeekShort: String,
    val dayNumber: String,
    val monthLabel: String,
    val isToday: Boolean,
)

private fun buildUpcomingCalendarDays(count: Int = 14): List<CalendarDayCell> {
    val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val dowFmt = SimpleDateFormat("EEE", Locale.US)
    val dayFmt = SimpleDateFormat("d", Locale.US)
    val monthFmt = SimpleDateFormat("MMMM yyyy", Locale.US)
    val cal = Calendar.getInstance()
    return List(count) { offset ->
        val date = cal.time
        val cell = CalendarDayCell(
            isoDate = isoFmt.format(date),
            dayOfWeekShort = dowFmt.format(date).uppercase(Locale.US),
            dayNumber = dayFmt.format(date),
            monthLabel = monthFmt.format(date),
            isToday = offset == 0,
        )
        cal.add(Calendar.DAY_OF_YEAR, 1)
        cell
    }
}

@Composable
fun ScheduleCalendarScreen(
    tournaments: List<Tournament>,
    joinedTournamentIds: Set<String>,
    actionBusy: Boolean,
    onBack: () -> Unit,
    onSelectTournament: (Tournament) -> Unit,
    onPreRegister: (Tournament) -> Unit,
    onWatchLive: (Tournament) -> Unit,
) {
    BackHandler(onBack = onBack)
    val sfx = rememberBattleSfx()

    val days = remember { buildUpcomingCalendarDays(14) }
    var selectedDate by remember { mutableStateOf(days.first().isoDate) }
    var selectedFormat by remember { mutableStateOf<MatchFormat?>(null) } // null = All
    var brOnly by remember { mutableStateOf(true) }

    val activeDay = days.firstOrNull { it.isoDate == selectedDate } ?: days.first()
    val neonBorder = BattleGradients.rememberAnimatedNeonBorderBrush(
        colors = listOf(ElectricIndigo, NeonMint, CyberGold, CoralFlame, ElectricIndigo),
        durationMs = 4200,
    )

    val filteredByModeAndFormat = remember(tournaments, selectedFormat, brOnly) {
        tournaments.filter { t ->
            (!brOnly || t.parsedMode == MatchMode.BR) &&
                (selectedFormat == null || t.parsedFormat == selectedFormat)
        }
    }

    val countByDate = remember(filteredByModeAndFormat) {
        filteredByModeAndFormat.groupingBy { it.effectiveScheduledDate() }.eachCount()
    }

    val matchesForSelectedDate = remember(filteredByModeAndFormat, selectedDate) {
        filteredByModeAndFormat
            .filter { it.effectiveScheduledDate() == selectedDate }
            .sortedWith(
                compareBy<Tournament> {
                    when (it.parsedStatus) {
                        TournamentStatus.LIVE -> 0
                        TournamentStatus.UPCOMING -> 1
                        TournamentStatus.COMPLETED -> 2
                    }
                }.thenBy { it.scheduleText }
            )
    }

    val upcomingOtherDates = remember(filteredByModeAndFormat, selectedDate) {
        if (matchesForSelectedDate.isNotEmpty()) emptyList()
        else filteredByModeAndFormat
            .filter { it.parsedStatus != TournamentStatus.COMPLETED && it.effectiveScheduledDate() != selectedDate }
            .take(6)
    }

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
                    modifier = Modifier.testTag("calendar_back_button"),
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
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = NeonMint,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "MATCH SCHEDULE",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                        )
                    }
                    Text(
                        text = activeDay.monthLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (brOnly) NeonMintDark else ElectricIndigoDark,
                    border = BorderStroke(1.dp, if (brOnly) NeonMint else ElectricIndigo),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            sfx.tab()
                            brOnly = !brOnly
                        }
                        .testTag("calendar_mode_toggle"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    ) {
                        Text(
                            text = if (brOnly) "BR ONLY" else "BR + CS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (brOnly) NeonMint else Color.White,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Calendar Strip Card
                    item(key = "calendar_strip") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.5.dp, neonBorder, RoundedCornerShape(20.dp)),
                            shape = RoundedCornerShape(20.dp),
                            color = Color.Transparent,
                        ) {
                            Column(
                                modifier = Modifier
                                    .background(BattleGradients.CalendarHeaderBrush)
                                    .padding(vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        BattleFlameBadge(size = 18.dp)
                                        Text(
                                            text = "PRE-REGISTER BR MATCHES",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = CyberGold,
                                        )
                                    }
                                    Text(
                                        text = "${matchesForSelectedDate.size} Match(es)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                    )
                                }

                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(days, key = { it.isoDate }) { day ->
                                        val isSelected = day.isoDate == selectedDate
                                        val count = countByDate[day.isoDate] ?: 0
                                        val bg by animateColorAsState(
                                            targetValue = if (isSelected) NeonMint else ArenaSurface.copy(alpha = 0.72f),
                                            label = "day_cell_bg",
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = bg,
                                            border = BorderStroke(
                                                width = if (day.isToday && !isSelected) 1.5.dp else 1.dp,
                                                color = when {
                                                    isSelected -> NeonMint
                                                    day.isToday -> CyberGold
                                                    count > 0 -> ElectricIndigo.copy(alpha = 0.7f)
                                                    else -> ArenaBorder
                                                },
                                            ),
                                            modifier = Modifier
                                                .width(56.dp)
                                                .height(74.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    sfx.tab()
                                                    selectedDate = day.isoDate
                                                }
                                                .testTag("calendar_day_${day.isoDate}"),
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                            ) {
                                                Text(
                                                    text = if (day.isToday) "TODAY" else day.dayOfWeekShort,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isSelected) OnNeonMint else if (day.isToday) CyberGold else TextMuted,
                                                    maxLines = 1,
                                                )
                                                Text(
                                                    text = day.dayNumber,
                                                    style = MaterialTheme.typography.titleLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) OnNeonMint else TextPrimary,
                                                )
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                    modifier = Modifier.height(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    repeat(count.coerceAtMost(3)) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .clip(CircleShape)
                                                                .background(if (isSelected) OnNeonMint else CoralFlame)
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

                    // Format Filter Chips (All, Solo, Duo, Squad)
                    item(key = "format_filters") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val chips: List<Pair<String, MatchFormat?>> = listOf(
                                "All" to null,
                                "Solo" to MatchFormat.SOLO,
                                "Duo" to MatchFormat.DUO,
                                "Squad" to MatchFormat.SQUAD,
                            )
                            chips.forEach { (label, fmt) ->
                                val selected = selectedFormat == fmt
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) ElectricIndigo else ArenaSurfaceContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) NeonMint.copy(alpha = 0.6f) else ArenaBorder,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            sfx.tab()
                                            selectedFormat = fmt
                                        }
                                        .testTag("calendar_format_${label.lowercase()}"),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 6.dp),
                                    ) {
                                        if (fmt != null) {
                                            SquadModeEmblem(
                                                format = fmt.name,
                                                size = 15.dp,
                                                tint = if (selected) NeonMint else TextSecondary,
                                            )
                                            Spacer(Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) Color.White else TextSecondary,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (matchesForSelectedDate.isEmpty()) {
                        item(key = "empty_date") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ArenaSurfaceContainer,
                                border = BorderStroke(1.dp, ArenaBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = TextMuted,
                                        modifier = Modifier.size(38.dp),
                                    )
                                    Text(
                                        text = "No Matches Scheduled",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                    )
                                    Text(
                                        text = "No ${selectedFormat?.label ?: ""} ${if (brOnly) "Battle Royale " else ""}rooms scheduled for ${activeDay.dayOfWeekShort} ${activeDay.dayNumber}. Try another date or filter.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                        }
                    } else {
                        items(matchesForSelectedDate, key = { it.id }) { tournament ->
                            CalendarTournamentCard(
                                tournament = tournament,
                                isJoined = tournament.id in joinedTournamentIds,
                                actionBusy = actionBusy,
                                onOpenDetail = {
                                    sfx.click()
                                    onSelectTournament(tournament)
                                },
                                onPreRegister = {
                                    sfx.confirm()
                                    onPreRegister(tournament)
                                },
                                onWatchLive = {
                                    sfx.click()
                                    onWatchLive(tournament)
                                },
                            )
                        }
                    }

                    if (upcomingOtherDates.isNotEmpty()) {
                        item(key = "other_dates_header") {
                            Text(
                                text = "OTHER UPCOMING MATCHES",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonMint,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                        items(upcomingOtherDates, key = { "other_${it.id}" }) { tournament ->
                            CalendarTournamentCard(
                                tournament = tournament,
                                isJoined = tournament.id in joinedTournamentIds,
                                actionBusy = actionBusy,
                                onOpenDetail = {
                                    sfx.click()
                                    onSelectTournament(tournament)
                                },
                                onPreRegister = {
                                    sfx.confirm()
                                    onPreRegister(tournament)
                                },
                                onWatchLive = {
                                    sfx.click()
                                    onWatchLive(tournament)
                                },
                            )
                        }
                    }

                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}

@Composable
private fun CalendarTournamentCard(
    tournament: Tournament,
    isJoined: Boolean,
    actionBusy: Boolean,
    onOpenDetail: () -> Unit,
    onPreRegister: () -> Unit,
    onWatchLive: () -> Unit,
) {
    val isLive = tournament.parsedStatus == TournamentStatus.LIVE
    val isUpcoming = tournament.parsedStatus == TournamentStatus.UPCOMING
    val isFull = tournament.filledSlots >= tournament.maxSlots
    val cardBrush = if (isLive) BattleGradients.LiveRadarCardBrush else BattleGradients.CyberSurfaceBrush

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, if (isLive) CoralFlame else ArenaBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetail)
            .testTag("calendar_match_card_${tournament.id}"),
    ) {
        Column(
            modifier = Modifier
                .background(cardBrush)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    SquadModeEmblem(
                        format = tournament.format,
                        size = 20.dp,
                        tint = if (isLive) CoralFlame else NeonMint,
                    )
                    Text(
                        text = "${tournament.mode} · ${tournament.format} · ${tournament.mapName}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isLive) CoralFlame else NeonMint,
                    )
                }
                if (isLive) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        LiveRadarPulseBadge(size = 14.dp)
                        Text(
                            text = "LIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoralFlame,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                } else {
                    Text(
                        text = tournament.scheduleText,
                        style = MaterialTheme.typography.labelSmall,
                        color = SkyCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Text(
                text = tournament.title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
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
                        text = "${tournament.prizePool} Coins",
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberGold,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Groups,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "${tournament.filledSlots}/${tournament.maxSlots} Slots",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                Text(
                    text = if (tournament.entryFee == 0L) "FREE" else "${tournament.entryFee} C",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (tournament.entryFee == 0L) NeonMint else TextPrimary,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenDetail,
                    border = BorderStroke(1.dp, ArenaBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("calendar_details_${tournament.id}"),
                ) {
                    Text("Details", maxLines = 1)
                }

                when {
                    isLive -> {
                        Button(
                            onClick = onWatchLive,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoralFlame,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp)
                                .testTag("calendar_watch_live_${tournament.id}"),
                        ) {
                            Text("Watch Live", maxLines = 1)
                        }
                    }
                    isJoined -> {
                        Button(
                            onClick = onOpenDetail,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonMintDark,
                                contentColor = NeonMint,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Registered", maxLines = 1)
                        }
                    }
                    isUpcoming && !isFull -> {
                        Button(
                            onClick = onPreRegister,
                            enabled = !actionBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonMint,
                                contentColor = OnNeonMint,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp)
                                .testTag("calendar_preregister_${tournament.id}"),
                        ) {
                            Text("Pre-Register", maxLines = 1)
                        }
                    }
                    else -> {
                        Button(
                            onClick = onOpenDetail,
                            enabled = false,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp),
                        ) {
                            Text(if (isFull) "Full" else "Ended", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
