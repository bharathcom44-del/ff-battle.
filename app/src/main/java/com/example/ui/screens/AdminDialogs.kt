package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.EntryType
import com.example.data.MatchFormat
import com.example.data.MatchMode
import com.example.data.Tournament
import com.example.data.TournamentRegistration
import com.example.data.UserProfile
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceContainer
import com.example.ui.theme.CoralFlame
import com.example.ui.theme.CyberGold
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.NeonMint
import com.example.ui.theme.OnNeonMint
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
private fun adminFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NeonMint,
    unfocusedBorderColor = ArenaBorder,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedContainerColor = ArenaSurfaceContainer,
    unfocusedContainerColor = ArenaSurfaceContainer,
)

@Composable
fun CreateTournamentDialog(
    busy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (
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
    ) -> Unit,
) {
    val dateOptions = remember {
        val isoFmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val lblFmt = java.text.SimpleDateFormat("EEE d", java.util.Locale.US)
        val cal = java.util.Calendar.getInstance()
        List(7) { offset ->
            val date = cal.time
            val iso = isoFmt.format(date)
            val label = when (offset) {
                0 -> "Today"
                1 -> "Tomorrow"
                else -> lblFmt.format(date)
            }
            cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
            iso to label
        }
    }
    var title by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(MatchMode.BR) }
    var format by remember { mutableStateOf(MatchFormat.SQUAD) }
    var mapName by remember { mutableStateOf("Bermuda") }
    var entryType by remember { mutableStateOf(EntryType.PAID) }
    var entryFee by remember { mutableStateOf("50") }
    var prizePool by remember { mutableStateOf("1000") }
    var perKill by remember { mutableStateOf("20") }
    var maxSlots by remember { mutableStateOf("48") }
    var scheduledDate by remember { mutableStateOf(dateOptions.first().first) }
    var scheduleText by remember { mutableStateOf("Today, 8:00 PM IST") }
    var rulesText by remember { mutableStateOf("No emulators or hacks. Join 10 min early.") }
    var error by remember { mutableStateOf<String?>(null) }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = ArenaSurfaceContainer,
        labelColor = TextSecondary,
        selectedContainerColor = NeonMint.copy(alpha = 0.2f),
        selectedLabelColor = NeonMint,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaSurface,
        title = { Text("CREATE TOURNAMENT", style = MaterialTheme.typography.headlineMedium, color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Quick Preset", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = false,
                        onClick = {
                            title = "Bermuda Squad Cup"
                            mode = MatchMode.BR; format = MatchFormat.SQUAD; mapName = "Bermuda"
                            entryType = EntryType.PAID; entryFee = "50"; prizePool = "2000"; perKill = "25"; maxSlots = "12"
                            scheduleText = "Tonight, 8:30 PM"
                        },
                        label = { Text("BR Squad") },
                        colors = chipColors,
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            title = "CS 4v4 Neon Clash"
                            mode = MatchMode.CS; format = MatchFormat.SQUAD; mapName = "Factory"
                            entryType = EntryType.FREE; entryFee = "0"; prizePool = "500"; perKill = "20"; maxSlots = "8"
                            scheduleText = "Today, 9:00 PM"
                        },
                        label = { Text("CS 4v4") },
                        colors = chipColors,
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            title = "Solo Rush Showdown"
                            mode = MatchMode.BR; format = MatchFormat.SOLO; mapName = "Purgatory"
                            entryType = EntryType.PAID; entryFee = "30"; prizePool = "1200"; perKill = "15"; maxSlots = "48"
                            scheduleText = "Tomorrow, 7:00 PM"
                        },
                        label = { Text("Solo Rush") },
                        colors = chipColors,
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80); error = null },
                    label = { Text("Tournament Title") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Match Mode & Entry Type", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MatchMode.entries.forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(m.name) },
                            colors = chipColors,
                        )
                    }
                    EntryType.entries.forEach { e ->
                        FilterChip(
                            selected = entryType == e,
                            onClick = {
                                entryType = e
                                error = null
                                if (e == EntryType.FREE) {
                                    entryFee = "0"
                                } else if ((entryFee.toLongOrNull() ?: 0L) <= 0L) {
                                    entryFee = "50"
                                }
                            },
                            label = { Text(e.label) },
                            colors = chipColors,
                        )
                    }
                }

                Text("Squad Format", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MatchFormat.entries.forEach { f ->
                        FilterChip(
                            selected = format == f,
                            onClick = { format = f },
                            label = { Text(f.label) },
                            colors = chipColors,
                        )
                    }
                }

                OutlinedTextField(
                    value = mapName,
                    onValueChange = { mapName = it.take(40) },
                    label = { Text("Map (e.g. Bermuda, Factory)") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = entryFee,
                        onValueChange = { raw ->
                            val clean = raw.filter(Char::isDigit).take(6)
                            entryFee = clean
                            error = null
                            val amount = clean.toLongOrNull() ?: 0L
                            entryType = if (amount > 0L) EntryType.PAID else EntryType.FREE
                        },
                        label = { Text("Entry Fee") },
                        placeholder = { Text("50") },
                        supportingText = {
                            Text(
                                text = if ((entryFee.toLongOrNull() ?: 0L) > 0L) "Paid match" else "0 = Free",
                                color = if ((entryFee.toLongOrNull() ?: 0L) > 0L) CyberGold else NeonMint,
                                maxLines = 1,
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = adminFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = maxSlots,
                        onValueChange = { maxSlots = it.filter(Char::isDigit).take(3) },
                        label = { Text("Max Slots") },
                        supportingText = { Text("2 to 100", maxLines = 1) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = adminFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = prizePool,
                        onValueChange = { prizePool = it.filter(Char::isDigit).take(7) },
                        label = { Text("Prize Pool") },
                        placeholder = { Text("1000") },
                        supportingText = { Text("Winner prize", maxLines = 1) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = adminFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = perKill,
                        onValueChange = { perKill = it.filter(Char::isDigit).take(6) },
                        label = { Text("Per Kill") },
                        placeholder = { Text("20") },
                        supportingText = { Text("Each kill", maxLines = 1) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = adminFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                }

                Text("Schedule Date (Calendar)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    dateOptions.forEach { (iso, label) ->
                        FilterChip(
                            selected = scheduledDate == iso,
                            onClick = {
                                scheduledDate = iso
                                if (scheduleText.startsWith("Today") || scheduleText.startsWith("Tomorrow")) {
                                    scheduleText = "$label, 8:00 PM IST"
                                }
                            },
                            label = { Text(label) },
                            colors = chipColors,
                        )
                    }
                }

                OutlinedTextField(
                    value = scheduleText,
                    onValueChange = { scheduleText = it.take(50) },
                    label = { Text("Schedule (e.g. Today, 8:00 PM)") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = rulesText,
                    onValueChange = { rulesText = it.take(500) },
                    label = { Text("Rules (Optional)") },
                    maxLines = 3,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (error != null) {
                    Text(error ?: "", style = MaterialTheme.typography.bodySmall, color = CoralFlame)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val slotsVal = maxSlots.toLongOrNull() ?: 0L
                    val feeVal = entryFee.toLongOrNull() ?: 0L
                    val resolvedType = if (feeVal > 0L) EntryType.PAID else EntryType.FREE
                    when {
                        title.trim().length < 3 -> error = "Title must be at least 3 chars."
                        mapName.trim().length < 2 -> error = "Map name is required."
                        slotsVal !in 2..100 -> error = "Max slots must be 2 to 100."
                        entryType == EntryType.PAID && feeVal <= 0L ->
                            error = "Enter an entry fee > 0, or switch to Free."
                        else -> onCreate(
                            title,
                            mode,
                            format,
                            mapName,
                            resolvedType,
                            feeVal,
                            prizePool.toLongOrNull() ?: 0L,
                            perKill.toLongOrNull() ?: 0L,
                            slotsVal,
                            scheduleText,
                            rulesText,
                            scheduledDate,
                        )
                    }
                },
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = NeonMint, contentColor = OnNeonMint),
            ) {
                Text("CREATE")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL", color = TextSecondary) }
        },
    )
}

@Composable
fun ManageRoomDialog(
    tournament: Tournament,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (roomId: String, roomPass: String, note: String, release: Boolean) -> Unit,
) {
    var roomId by remember { mutableStateOf("") }
    var roomPass by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("Join 10 minutes before match time.") }
    var release by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaSurface,
        title = { Text("ROOM ID & PASSWORD", style = MaterialTheme.typography.headlineMedium, color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tournament.title, style = MaterialTheme.typography.titleSmall, color = SkyCyan)
                OutlinedTextField(
                    value = roomId,
                    onValueChange = { roomId = it.take(40); error = null },
                    label = { Text("Room ID") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = roomPass,
                    onValueChange = { roomPass = it.take(40); error = null },
                    label = { Text("Room Password") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(200) },
                    label = { Text("Player Note (Optional)") },
                    maxLines = 2,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Release to joined players", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Switch(
                        checked = release,
                        onCheckedChange = { release = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = OnNeonMint, checkedTrackColor = NeonMint),
                    )
                }
                if (error != null) {
                    Text(error ?: "", style = MaterialTheme.typography.bodySmall, color = CoralFlame)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (roomId.isBlank() || roomPass.isBlank()) error = "Enter both Room ID and Password."
                    else onSave(roomId, roomPass, note, release)
                },
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = NeonMint, contentColor = OnNeonMint),
            ) {
                Text("SAVE ROOM")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL", color = TextSecondary) }
        },
    )
}

@Composable
fun PublishWinnerDialog(
    tournament: Tournament,
    registrations: List<TournamentRegistration>,
    busy: Boolean,
    onDismiss: () -> Unit,
    onPublish: (
        winnerName: String,
        winnerTeam: String,
        runnerUp: String,
        mvp: String,
        selectedReg: TournamentRegistration?,
        kills: Long,
        prizeCoins: Long,
    ) -> Unit,
) {
    var selectedReg by remember { mutableStateOf<TournamentRegistration?>(null) }
    var winnerName by remember { mutableStateOf(tournament.winnerName) }
    var winnerTeam by remember { mutableStateOf(tournament.winnerTeam) }
    var runnerUp by remember { mutableStateOf(tournament.runnerUpName) }
    var mvp by remember { mutableStateOf(tournament.mvpName) }
    var kills by remember { mutableStateOf("5") }
    var prize by remember { mutableStateOf(tournament.prizePool.toString()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaSurface,
        title = { Text("PUBLISH WINNER & RESULT", style = MaterialTheme.typography.headlineMedium, color = CyberGold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (registrations.isNotEmpty()) {
                    Text("Select Joined Player (auto-credits coins):", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        registrations.forEach { reg ->
                            FilterChip(
                                selected = selectedReg?.userId == reg.userId,
                                onClick = {
                                    selectedReg = reg
                                    winnerName = reg.ign
                                    winnerTeam = reg.teamName
                                    error = null
                                },
                                label = { Text("#${reg.slotNumber} ${reg.ign}") },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = ArenaSurfaceContainer,
                                    selectedContainerColor = CyberGold.copy(alpha = 0.2f),
                                    selectedLabelColor = CyberGold,
                                    labelColor = TextSecondary,
                                ),
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = winnerName,
                    onValueChange = { winnerName = it.take(60); error = null },
                    label = { Text("Winner IGN *") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = winnerTeam,
                    onValueChange = { winnerTeam = it.take(60) },
                    label = { Text("Winner Team (Optional)") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = kills,
                        onValueChange = { kills = it.filter(Char::isDigit).take(3) },
                        label = { Text("Winner Kills") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = adminFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = prize,
                        onValueChange = { prize = it.filter(Char::isDigit).take(7) },
                        label = { Text("Prize Coins") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = adminFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = runnerUp,
                    onValueChange = { runnerUp = it.take(60) },
                    label = { Text("Runner Up (#2)") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = mvp,
                    onValueChange = { mvp = it.take(60) },
                    label = { Text("MVP / Most Kills") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error != null) {
                    Text(error ?: "", style = MaterialTheme.typography.bodySmall, color = CoralFlame)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (winnerName.isBlank()) error = "Enter Winner IGN."
                    else onPublish(
                        winnerName,
                        winnerTeam,
                        runnerUp,
                        mvp,
                        selectedReg,
                        kills.toLongOrNull() ?: 0L,
                        prize.toLongOrNull() ?: 0L,
                    )
                },
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = CyberGold, contentColor = Color(0xFF211800)),
            ) {
                Text("PUBLISH")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL", color = TextSecondary) }
        },
    )
}

@Composable
fun AdjustCoinsDialog(
    player: UserProfile,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (amount: Long, credit: Boolean, reason: String) -> Unit,
) {
    var credit by remember { mutableStateOf(true) }
    var amount by remember { mutableStateOf("100") }
    var reason by remember { mutableStateOf("Bonus Reward") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaSurface,
        title = { Text("MANAGE COINS • ${player.ign}", style = MaterialTheme.typography.titleLarge, color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Current balance: ${player.walletBalance} Coins", style = MaterialTheme.typography.bodySmall, color = CyberGold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { credit = true; error = null },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (credit) NeonMint else ArenaSurfaceContainer,
                            contentColor = if (credit) OnNeonMint else TextSecondary,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                    ) { Text("+ CREDIT", fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = { credit = false; error = null },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!credit) CoralFlame else ArenaSurfaceContainer,
                            contentColor = if (!credit) Color.White else TextSecondary,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                    ) { Text("- DEBIT", fontWeight = FontWeight.Bold) }
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter(Char::isDigit).take(7); error = null },
                    label = { Text("Coin Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(80) },
                    label = { Text("Note / Reason") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error != null) {
                    Text(error ?: "", style = MaterialTheme.typography.bodySmall, color = CoralFlame)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = amount.toLongOrNull() ?: 0L
                    when {
                        value <= 0L -> error = "Enter amount > 0"
                        !credit && player.walletBalance < value -> error = "Insufficient player balance."
                        else -> onSubmit(value, credit, reason)
                    }
                },
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (credit) NeonMint else CoralFlame,
                    contentColor = if (credit) OnNeonMint else Color.White,
                ),
            ) {
                Text(if (credit) "ADD COINS" else "DEDUCT")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL", color = TextSecondary) }
        },
    )
}
