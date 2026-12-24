package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.WELCOME_BONUS_COINS
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.example.ui.components.ArenaDrawableImage
import com.example.ui.components.TagBadge
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceContainer
import com.example.ui.theme.CoralFlame
import com.example.ui.theme.CyberGold
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.NeonMint
import com.example.ui.theme.OnNeonMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AuthScreen(onAuthSuccess: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Login, 1 = Register
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaBackground),
    ) {
        // Hero background banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp),
        ) {
            ArenaDrawableImage(
                resId = R.drawable.img_hero_battle,
                contentDescription = "FF Battle arena hero banner",
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ArenaBackground.copy(alpha = 0.25f),
                                ArenaBackground.copy(alpha = 0.72f),
                                ArenaBackground,
                            )
                        )
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(100.dp))

            // App emblem
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ArenaBackground,
                border = BorderStroke(2.dp, Brush.linearGradient(listOf(CoralFlame, CyberGold, NeonMint))),
                modifier = Modifier.size(84.dp),
            ) {
                ArenaDrawableImage(
                    resId = R.drawable.ff_battle_icon,
                    contentDescription = "FF Battle logo",
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "FF BATTLE",
                style = MaterialTheme.typography.displayLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "SOLO  •  DUO  •  SQUAD  •  BR & CS ARENA",
                style = MaterialTheme.typography.labelSmall,
                color = NeonMint,
            )

            Spacer(Modifier.height(26.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                color = ArenaSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, ArenaBorder),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Login / Register segmented switch
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ArenaSurfaceContainer)
                            .padding(4.dp),
                    ) {
                        listOf("LOGIN", "REGISTER").forEachIndexed { idx, label ->
                            val active = selectedTab == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (active) ElectricIndigo else Color.Transparent)
                                    .clickable {
                                        selectedTab = idx
                                        errorMessage = null
                                    }
                                    .testTag(if (idx == 0) "auth_tab_login" else "auth_tab_register"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) Color.White else TextSecondary,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = if (selectedTab == 0) "Welcome Back, Survivor" else "Join FF Battle Arena",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (selectedTab == 0) {
                            "Sign in with your Google account to view joined rooms, wallet coins, and live matches."
                        } else {
                            "Register securely with Google, set your Free Fire IGN & UID, and claim 500 welcome coins."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                    )

                    if (selectedTab == 1) {
                        Spacer(Modifier.height(12.dp))
                        TagBadge(
                            text = "+$WELCOME_BONUS_COINS WELCOME COINS ON SIGN UP",
                            color = CyberGold,
                        )
                    }

                    if (errorMessage != null) {
                        Spacer(Modifier.height(14.dp))
                        Surface(
                            color = CoralFlame.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CoralFlame.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = errorMessage ?: "",
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = CoralFlame,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    Button(
                        onClick = {
                            isLoading = true
                            errorMessage = null
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = { isLoading = false },
                            )
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonMint,
                            contentColor = OnNeonMint,
                        ),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = OnNeonMint,
                                strokeWidth = 2.5.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (selectedTab == 0) "SIGN IN WITH GOOGLE" else "REGISTER WITH GOOGLE",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Secured by Google Sign-In • Virtual Coins Only",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Quick feature highlights strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AuthHighlightPill("BR & CS", "Custom Rooms", NeonMint, Modifier.weight(1f))
                AuthHighlightPill("SOLO-SQUAD", "Daily Cups", ElectricIndigo, Modifier.weight(1f))
                AuthHighlightPill("500 COINS", "Bonus Wallet", CyberGold, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AuthHighlightPill(
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = ArenaSurfaceContainer,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun CompleteProfileScreen(
    suggestedName: String,
    email: String,
    isBusy: Boolean,
    errorText: String?,
    onSubmit: (ign: String, ffUid: String, teamName: String) -> Unit,
    onSignOut: () -> Unit,
) {
    var ign by remember { mutableStateOf(suggestedName.take(24)) }
    var ffUid by remember { mutableStateOf("") }
    var teamName by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ArenaSurface,
                border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(NeonMint, ElectricIndigo))),
                modifier = Modifier.size(84.dp),
            ) {
                ArenaDrawableImage(
                    resId = R.drawable.img_gamer_avatar,
                    contentDescription = "Gamer avatar",
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "COMPLETE PLAYER PROFILE",
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = email,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(CyberGold.copy(alpha = 0.14f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Icon(
                    Icons.Rounded.MonetizationOn,
                    contentDescription = null,
                    tint = CyberGold,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "+$WELCOME_BONUS_COINS Welcome Coins Included",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyberGold,
                )
            }

            Spacer(Modifier.height(22.dp))

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonMint,
                unfocusedBorderColor = ArenaBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedLabelColor = NeonMint,
                unfocusedLabelColor = TextSecondary,
                cursorColor = NeonMint,
                focusedContainerColor = ArenaSurfaceContainer,
                unfocusedContainerColor = ArenaSurfaceContainer,
            )

            OutlinedTextField(
                value = ign,
                onValueChange = { ign = it.take(30); validationError = null },
                label = { Text("Free Fire In-Game Name (IGN)") },
                leadingIcon = { Icon(Icons.Rounded.SportsEsports, null, tint = NeonMint) },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("register_ign_input"),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = ffUid,
                onValueChange = { input ->
                    ffUid = input.filter { it.isDigit() }.take(20)
                    validationError = null
                },
                label = { Text("Free Fire UID (Digits only)") },
                leadingIcon = { Icon(Icons.Rounded.Badge, null, tint = ElectricIndigo) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("register_ffuid_input"),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = teamName,
                onValueChange = { teamName = it.take(40) },
                label = { Text("Squad / Guild Name (Optional)") },
                leadingIcon = { Icon(Icons.Rounded.Groups, null, tint = CyberGold) },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("register_team_input"),
            )

            val shownError = validationError ?: errorText
            if (!shownError.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = shownError,
                    style = MaterialTheme.typography.bodySmall,
                    color = CoralFlame,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(22.dp))

            Button(
                onClick = {
                    when {
                        ign.trim().length < 2 -> validationError = "Enter at least 2 characters for IGN."
                        ffUid.trim().length < 4 -> validationError = "Enter a valid Free Fire UID (4-20 digits)."
                        else -> onSubmit(ign, ffUid, teamName)
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonMint, contentColor = OnNeonMint),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("register_submit_button"),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(Modifier.size(22.dp), OnNeonMint, strokeWidth = 2.5.dp)
                } else {
                    Text(
                        text = "CREATE PLAYER & ENTER ARENA",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .clickable(onClick = onSignOut)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(
                    text = "Switch Google Account",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
        }
    }
}
