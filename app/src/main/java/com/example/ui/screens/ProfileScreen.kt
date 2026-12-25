package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.VolumeUp
import com.example.R
import com.example.data.SoundPreferences
import com.example.data.UserProfile
import com.example.notifications.NotificationPreferences
import com.example.notifications.RoomNotificationHelper
import com.example.ui.components.ArenaDrawableImage
import com.example.ui.components.BooyahCrownBadge
import com.example.ui.components.MiniStatTile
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
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonMint
import com.example.ui.theme.OnNeonMint
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ProfileScreen(
    profile: UserProfile,
    isAdmin: Boolean,
    actionBusy: Boolean,
    onUpdateProfile: (ign: String, ffUid: String, teamName: String, onDone: () -> Unit) -> Unit,
    onOpenLeaderboard: () -> Unit = {},
    onOpenAdminPanel: () -> Unit,
    onCopied: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val sfx = rememberBattleSfx()
    var showEditDialog by remember { mutableStateOf(false) }
    var alertsEnabled by remember { mutableStateOf(NotificationPreferences.isAlertsEnabled(context)) }
    var sfxEnabled by remember { mutableStateOf(SoundPreferences.isSfxEnabled(context)) }
    var hasNotifPermission by remember { mutableStateOf(RoomNotificationHelper.hasNotificationPermission(context)) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted) {
            alertsEnabled = true
            NotificationPreferences.setAlertsEnabled(context, true)
            onCopied("Room ID & Password alerts enabled!")
        } else {
            alertsEnabled = false
            NotificationPreferences.setAlertsEnabled(context, false)
            onCopied("Notification permission denied. Enable it in Settings for alerts.")
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaBackground),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("PLAYER PROFILE", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                IconButton(
                    onClick = { showEditDialog = true },
                    modifier = Modifier.testTag("profile_edit_icon_button"),
                ) {
                    Icon(Icons.Rounded.Edit, "Edit profile", tint = NeonMint)
                }
            }
        }

        // Bordered gamer avatar card (inspired by Screenshot 1)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(SkyCyan, ElectricIndigo, CoralFlame))),
                color = ArenaSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF17223B), ArenaSurface)
                            )
                        )
                        .padding(20.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = profile.matchesPlayed.toString(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                )
                                Text("Matches", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }

                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(NeonMint, ElectricIndigo, CoralFlame))
                                    )
                                    .padding(3.dp),
                            ) {
                                ArenaDrawableImage(
                                    resId = R.drawable.img_gamer_avatar,
                                    contentDescription = "Player avatar",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                )
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = profile.wins.toString(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = CyberGold,
                                )
                                Text("Wins", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = profile.ign,
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(ArenaSurfaceContainer)
                                .clickable {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("FF UID", profile.ffUid))
                                    onCopied("FF UID copied!")
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "UID: ${profile.ffUid}",
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonMint,
                            )
                            Icon(Icons.Rounded.ContentCopy, "Copy UID", tint = TextSecondary, modifier = Modifier.size(14.dp))
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TagBadge(if (isAdmin) "ADMIN" else "PLAYER", if (isAdmin) CoralFlame else ElectricIndigo)
                            TagBadge(
                                if (profile.accountActive) "ACTIVE" else "SUSPENDED",
                                if (profile.accountActive) NeonMint else CoralFlame,
                            )
                            if (profile.teamName.isNotBlank()) {
                                TagBadge(profile.teamName.uppercase(), CyberGold)
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { showEditDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SkyCyan, contentColor = Color(0xFF041A24)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("edit_profile_button"),
                        ) {
                            Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("EDIT PROFILE", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 4 Stat Tiles
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MiniStatTile("KILLS", profile.totalKills.toString(), CoralFlame, Modifier.weight(1f))
                MiniStatTile("EARNED", profile.totalEarned.toString(), CyberGold, Modifier.weight(1f))
                MiniStatTile("COINS", profile.walletBalance.toString(), NeonMint, Modifier.weight(1f))
            }
        }

        // Global Leaderboard Shortcut
        item {
            Surface(
                color = CyberGold.copy(alpha = 0.12f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenLeaderboard)
                    .testTag("profile_open_leaderboard_button"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            color = CyberGold.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                BooyahCrownBadge(size = 26.dp)
                            }
                        }
                        Column {
                            Text("GLOBAL LEADERBOARD", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text("Top players ranked by winnings, kills & wins", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                    Text("VIEW", style = MaterialTheme.typography.labelLarge, color = CyberGold)
                }
            }
        }

        // Room & Push Notification Alerts Card
        item {
            Surface(
                color = ArenaSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, ArenaBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, null, tint = SkyCyan, modifier = Modifier.size(22.dp))
                            Column {
                                Text("ROOM ID & PASS ALERTS", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = if (alertsEnabled && hasNotifPermission) {
                                        "FCM push alerts active for upcoming matches"
                                    } else {
                                        "Enable alerts for Room ID & Password drop times"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                        Switch(
                            checked = alertsEnabled && hasNotifPermission,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !RoomNotificationHelper.hasNotificationPermission(context)
                                    ) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        hasNotifPermission = true
                                        alertsEnabled = true
                                        NotificationPreferences.setAlertsEnabled(context, true)
                                        onCopied("Room alerts enabled!")
                                    }
                                } else {
                                    alertsEnabled = false
                                    NotificationPreferences.setAlertsEnabled(context, false)
                                    onCopied("Room alerts paused.")
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ArenaBackground,
                                checkedTrackColor = NeonMint,
                            ),
                            modifier = Modifier.testTag("profile_room_alerts_switch"),
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !RoomNotificationHelper.hasNotificationPermission(context)
                            ) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val shown = RoomNotificationHelper.showRoomAlert(
                                    context = context,
                                    title = "FF Battle Room Alert",
                                    body = "Your upcoming custom Room ID & Password alerts are active!",
                                )
                                onCopied(if (shown) "Test room alert sent!" else "Enable notifications in system settings.")
                            }
                        },
                        border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SkyCyan),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_test_alert_button"),
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("SEND TEST ROOM ALERT", style = MaterialTheme.typography.labelLarge)
                    }
                    HorizontalDivider(color = ArenaBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.VolumeUp, null, tint = NeonMint, modifier = Modifier.size(22.dp))
                            Column {
                                Text("UI CLICK SOUND EFFECTS", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = if (sfxEnabled) "Tactile click & confirm tones active" else "Sound effects muted",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                        Switch(
                            checked = sfxEnabled,
                            onCheckedChange = { enabled ->
                                sfxEnabled = enabled
                                SoundPreferences.setSfxEnabled(context, enabled)
                                if (enabled) sfx.confirm()
                                onCopied(if (enabled) "Sound effects enabled!" else "Sound effects muted.")
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ArenaBackground,
                                checkedTrackColor = NeonMint,
                            ),
                            modifier = Modifier.testTag("profile_sfx_switch"),
                        )
                    }
                }
            }
        }

        // Admin Panel shortcut (admin only)
        if (isAdmin) {
            item {
                Surface(
                    color = CoralFlame.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CoralFlame.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAdminPanel)
                        .testTag("profile_open_admin_button"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                color = CoralFlame.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.AdminPanelSettings, null, tint = CoralFlame, modifier = Modifier.size(24.dp))
                                }
                            }
                            Column {
                                Text("ADMIN PANEL", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Text("Create matches, Room ID/Pass & manage players", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                        Text("OPEN", style = MaterialTheme.typography.labelLarge, color = CoralFlame)
                    }
                }
            }
        }

        // Account Info & Fair Play card
        item {
            Surface(
                color = ArenaSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, ArenaBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Shield, null, tint = NeonMint, modifier = Modifier.size(20.dp))
                        Text("FAIR PLAY & ACCOUNT", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    HorizontalDivider(color = ArenaBorder)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Email", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        Text(profile.email, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                    Text(
                        "• All tournament fees and prizes use virtual FF Battle Coins.\n" +
                            "• Use your registered IGN & UID in custom rooms for prize eligibility.\n" +
                            "• Any cheating or abusive play results in permanent account suspension.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, CoralFlame.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralFlame),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("SIGN OUT", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            profile = profile,
            busy = actionBusy,
            onDismiss = { showEditDialog = false },
            onSave = { ign, ffUid, team ->
                onUpdateProfile(ign, ffUid, team) { showEditDialog = false }
            },
        )
    }
}

@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
) {
    var ign by remember { mutableStateOf(profile.ign) }
    var ffUid by remember { mutableStateOf(profile.ffUid) }
    var team by remember { mutableStateOf(profile.teamName) }
    var error by remember { mutableStateOf<String?>(null) }

    val colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = NeonMint,
        unfocusedBorderColor = ArenaBorder,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedContainerColor = ArenaSurfaceContainer,
        unfocusedContainerColor = ArenaSurfaceContainer,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaSurface,
        title = { Text("EDIT PROFILE", style = MaterialTheme.typography.headlineMedium, color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = ign,
                    onValueChange = { ign = it.take(30); error = null },
                    label = { Text("In-Game Name (IGN)") },
                    leadingIcon = { Icon(Icons.Rounded.SportsEsports, null, tint = NeonMint) },
                    singleLine = true,
                    colors = colors,
                )
                OutlinedTextField(
                    value = ffUid,
                    onValueChange = { ffUid = it.filter(Char::isDigit).take(20); error = null },
                    label = { Text("Free Fire UID") },
                    leadingIcon = { Icon(Icons.Rounded.Badge, null, tint = SkyCyan) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = colors,
                )
                OutlinedTextField(
                    value = team,
                    onValueChange = { team = it.take(40) },
                    label = { Text("Team / Guild Name") },
                    leadingIcon = { Icon(Icons.Rounded.Groups, null, tint = CyberGold) },
                    singleLine = true,
                    colors = colors,
                )
                if (error != null) {
                    Text(error ?: "", style = MaterialTheme.typography.bodySmall, color = CoralFlame)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        ign.trim().length < 2 -> error = "IGN must be 2+ chars"
                        ffUid.trim().length < 4 -> error = "UID must be 4-20 digits"
                        else -> onSave(ign, ffUid, team)
                    }
                },
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = NeonMint, contentColor = OnNeonMint),
            ) {
                Text("SAVE")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL", color = TextSecondary) }
        },
    )
}
