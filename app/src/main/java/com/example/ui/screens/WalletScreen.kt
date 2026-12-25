package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CelebrationPreferences
import com.example.data.DAILY_BONUS_COINS
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.ui.components.ConfettiCelebrationOverlay
import com.example.ui.components.EmptyArenaState
import com.example.ui.components.MiniStatTile
import com.example.ui.components.RewardSoundPlayer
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
import com.example.ui.viewmodel.RewardCelebrationEvent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WalletScreen(
    profile: UserProfile,
    paymentConfig: com.example.data.PaymentConfig?,
    myRequestsState: UiState<List<com.example.data.PaymentRequest>>,
    myWithdrawRequestsState: UiState<List<com.example.data.WithdrawRequest>>,
    transactionsState: UiState<List<WalletTransaction>>,
    actionBusy: Boolean,
    onClaimDailyBonus: () -> Unit,
    onCopied: (String) -> Unit,
    onSubmitPaymentRequest: (amount: Long, utrNumber: String, payerUpi: String, onDone: () -> Unit) -> Unit,
    onSubmitWithdrawRequest: (amount: Long, upiId: String, accountName: String, onDone: () -> Unit) -> Unit,
    rewardCelebration: RewardCelebrationEvent? = null,
    onTriggerCelebration: (title: String, amount: Long) -> Unit = { _, _ -> },
    onClearCelebration: () -> Unit = {},
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val bonusClaimedToday = profile.lastBonusDate == today
    val dailyBonusEnabled = paymentConfig?.dailyBonusEnabled ?: true
    val paymentsEnabled = paymentConfig?.paymentsEnabled ?: true
    val withdrawEnabled = paymentConfig?.withdrawEnabled ?: true
    var showAddCoins by remember { mutableStateOf(false) }
    var showWithdraw by remember { mutableStateOf(false) }
    var claimedPrizeTxIds by remember {
        mutableStateOf(CelebrationPreferences.getClaimedPrizeTxIds(context))
    }

    LaunchedEffect(rewardCelebration?.id) {
        if (rewardCelebration != null) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            RewardSoundPlayer.playRewardFanfare(context)
        }
    }

    val myRequests = (myRequestsState as? UiState.Success)?.data ?: emptyList()
    val myWithdraws = (myWithdrawRequestsState as? UiState.Success)?.data ?: emptyList()
    val allTransactions = (transactionsState as? UiState.Success)?.data ?: emptyList()
    val unclaimedPrizes = remember(allTransactions, claimedPrizeTxIds) {
        allTransactions.filter { tx ->
            tx.type.equals("PRIZE", ignoreCase = true) &&
                tx.direction.equals("CREDIT", ignoreCase = true) &&
                tx.id.isNotBlank() &&
                !claimedPrizeTxIds.contains(tx.id)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(ArenaBackground),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
        item {
            Column {
                Text("COIN WALLET", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                Text(
                    "Add coins via owner's UPI/QR & track all transactions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }

        // Balance Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(CyberGold, CoralFlame, ElectricIndigo))),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF1F1A38), Color(0xFF17222E), Color(0xFF231823))
                            )
                        )
                        .padding(20.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.AccountBalanceWallet, null, tint = CyberGold, modifier = Modifier.size(22.dp))
                                Text("AVAILABLE BALANCE", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            }
                            Text(
                                text = "FF COINS",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyberGold,
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.MonetizationOn, null, tint = CyberGold, modifier = Modifier.size(36.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = profile.walletBalance.toString(),
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.displayLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { showAddCoins = true },
                                enabled = paymentsEnabled && profile.accountActive,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonMint,
                                    contentColor = OnNeonMint,
                                    disabledContainerColor = ArenaSurfaceContainer,
                                    disabledContentColor = TextSecondary,
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("wallet_add_coins_button"),
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (paymentsEnabled) "ADD COINS" else "PAUSED",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }

                            Button(
                                onClick = { showWithdraw = true },
                                enabled = withdrawEnabled && profile.accountActive,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CoralFlame,
                                    contentColor = Color.White,
                                    disabledContainerColor = ArenaSurfaceContainer,
                                    disabledContentColor = TextSecondary,
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("wallet_withdraw_button"),
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (withdrawEnabled) "WITHDRAW" else "PAUSED",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }

                        if (dailyBonusEnabled) {
                            Button(
                                onClick = onClaimDailyBonus,
                                enabled = !bonusClaimedToday && !actionBusy,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricIndigo,
                                    contentColor = Color.White,
                                    disabledContainerColor = ArenaSurfaceContainer,
                                    disabledContentColor = TextSecondary,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("claim_daily_bonus_button"),
                            ) {
                                Icon(
                                    if (bonusClaimedToday) Icons.Rounded.CheckCircle else Icons.Rounded.CardGiftcard,
                                    null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (bonusClaimedToday) {
                                        "DAILY BONUS CLAIMED TODAY"
                                    } else {
                                        "CLAIM +$DAILY_BONUS_COINS DAILY COINS"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Wallet Stats Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MiniStatTile("EARNED", profile.totalEarned.toString(), CyberGold, Modifier.weight(1f))
                MiniStatTile("MATCHES", profile.matchesPlayed.toString(), SkyCyan, Modifier.weight(1f))
                MiniStatTile("WINS", profile.wins.toString(), NeonMint, Modifier.weight(1f))
            }
        }

        // Celebratory Claimable Tournament Rewards (real Firestore PRIZE credits)
        if (unclaimedPrizes.isNotEmpty()) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.EmojiEvents, null, tint = CyberGold, modifier = Modifier.size(20.dp))
                    Text("TOURNAMENT REWARDS", style = MaterialTheme.typography.titleLarge, color = CyberGold)
                }
            }
            items(unclaimedPrizes, key = { "prize_${it.id}" }) { prizeTx ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.5.dp,
                        Brush.linearGradient(listOf(CyberGold, NeonMint, CoralFlame)),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF28200A), Color(0xFF102A24), Color(0xFF241729))
                                )
                            )
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, null, tint = NeonMint, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "PRIZE READY!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonMint,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = prizeTx.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                            )
                            Text(
                                text = "+${prizeTx.amount} FF Coins",
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.titleSmall,
                                color = CyberGold,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Button(
                            onClick = {
                                claimedPrizeTxIds = CelebrationPreferences.markPrizeClaimed(context, prizeTx.id)
                                onTriggerCelebration("Tournament Reward Claimed", prizeTx.amount)
                                onCopied("Celebrated +${prizeTx.amount} Coins prize!")
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberGold,
                                contentColor = Color(0xFF1F1600),
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("claim_prize_button_${prizeTx.id}"),
                        ) {
                            Text(
                                text = "CLAIM",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        // Player's UPI Verification Requests (if any)
        if (myRequests.isNotEmpty()) {
            item {
                Text("MY UPI REQUESTS", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            }
            items(myRequests, key = { "req_${it.id}" }) { req ->
                val badgeColor = when (req.parsedStatus) {
                    com.example.data.PaymentRequestStatus.PENDING -> CyberGold
                    com.example.data.PaymentRequestStatus.APPROVED -> NeonMint
                    com.example.data.PaymentRequestStatus.REJECTED -> CoralFlame
                }
                Surface(
                    color = ArenaSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("UTR: ${req.utrNumber}", fontFamily = MonoFontFamily, style = MaterialTheme.typography.labelMedium, color = SkyCyan)
                            if (req.adminNote.isNotBlank()) {
                                Text(req.adminNote, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${req.amount} C", fontFamily = MonoFontFamily, style = MaterialTheme.typography.titleSmall, color = CyberGold, fontWeight = FontWeight.Bold)
                            Text(req.parsedStatus.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = badgeColor, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Player's UPI Withdrawal Requests (if any)
        if (myWithdraws.isNotEmpty()) {
            item {
                Text("MY WITHDRAW REQUESTS", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            }
            items(myWithdraws, key = { "wreq_${it.id}" }) { wreq ->
                val badgeColor = when (wreq.parsedStatus) {
                    com.example.data.WithdrawStatus.PENDING -> CyberGold
                    com.example.data.WithdrawStatus.PAID -> NeonMint
                    com.example.data.WithdrawStatus.REJECTED -> CoralFlame
                }
                Surface(
                    color = ArenaSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("To: ${wreq.upiId}", fontFamily = MonoFontFamily, style = MaterialTheme.typography.labelMedium, color = SkyCyan)
                            if (wreq.payoutUtr.isNotBlank()) {
                                Text("Payout UTR: ${wreq.payoutUtr}", style = MaterialTheme.typography.bodySmall, color = NeonMint)
                            } else if (wreq.adminNote.isNotBlank()) {
                                Text(wreq.adminNote, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("₹${wreq.amount}", fontFamily = MonoFontFamily, style = MaterialTheme.typography.titleSmall, color = CyberGold, fontWeight = FontWeight.Bold)
                            Text(wreq.parsedStatus.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = badgeColor, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Transaction History Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp),
            ) {
                Icon(Icons.Rounded.History, null, tint = ElectricIndigo, modifier = Modifier.size(20.dp))
                Text("TRANSACTION HISTORY", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            }
        }

        when (transactionsState) {
            is UiState.Loading -> item {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator(color = NeonMint) }
            }

            is UiState.Error -> item {
                EmptyArenaState(
                    icon = Icons.Rounded.History,
                    title = "History Unavailable",
                    subtitle = transactionsState.message,
                )
            }

            is UiState.Success -> {
                if (transactionsState.data.isEmpty()) {
                    item {
                        EmptyArenaState(
                            icon = Icons.Rounded.History,
                            title = "No Transactions Yet",
                            subtitle = "Your welcome bonus, deposits, tournament entries, and prizes appear here.",
                        )
                    }
                } else {
                    items(transactionsState.data, key = { it.id }) { tx ->
                        TransactionRow(tx)
                    }
                }
            }
        }
    }

    if (showAddCoins) {
        AddCoinsSheet(
            profile = profile,
            paymentConfig = paymentConfig,
            actionBusy = actionBusy,
            onCopied = onCopied,
            onSubmitRequest = { amount, utr, payerUpi ->
                onSubmitPaymentRequest(amount, utr, payerUpi) { showAddCoins = false }
            },
            onDismiss = { showAddCoins = false },
        )
    }

        if (showWithdraw) {
            WithdrawSheet(
                profile = profile,
                paymentConfig = paymentConfig,
                actionBusy = actionBusy,
                onSubmit = { amount, upiId, accountName ->
                    onSubmitWithdrawRequest(amount, upiId, accountName) { showWithdraw = false }
                },
                onDismiss = { showWithdraw = false },
            )
        }

        // Full-screen non-blocking confetti particle celebration overlay
        ConfettiCelebrationOverlay(
            triggerId = rewardCelebration?.id ?: 0,
            rewardTitle = rewardCelebration?.title ?: "Reward Claimed",
            coinsAmount = rewardCelebration?.amount ?: 0L,
            onFinished = onClearCelebration,
        )
    }
}

@Composable
private fun TransactionRow(tx: WalletTransaction) {
    val isCredit = tx.direction.equals("CREDIT", ignoreCase = true)
    val accent = if (isCredit) NeonMint else CoralFlame
    val dateLabel = remember(tx.createdAt) {
        val d = tx.createdAt?.toDate() ?: return@remember "Just now"
        SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(d)
    }

    Surface(
        color = ArenaSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ArenaBorder),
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
                color = accent.copy(alpha = 0.14f),
                shape = CircleShape,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        if (isCredit) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                )
                Text(
                    text = "${tx.type.replace('_', ' ')}  •  $dateLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                )
            }
            Text(
                text = "${if (isCredit) "+" else "-"}${tx.amount}",
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
