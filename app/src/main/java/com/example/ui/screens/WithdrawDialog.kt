package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.PaymentConfig
import com.example.data.UserProfile
import com.example.data.isValidUpiIdFormat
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WithdrawSheet(
    profile: UserProfile,
    paymentConfig: PaymentConfig?,
    actionBusy: Boolean,
    onSubmit: (amount: Long, upiId: String, accountName: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val minWithdraw = paymentConfig?.minWithdraw ?: 50L
    val maxWithdraw = paymentConfig?.maxWithdraw ?: 5000L
    val coinValueInr = paymentConfig?.effectiveCoinValueInr ?: 1L
    val withdrawEnabled = paymentConfig?.withdrawEnabled ?: true

    var amountText by remember {
        val suggested = minWithdraw.coerceAtMost(profile.walletBalance.coerceAtLeast(minWithdraw))
        mutableStateOf(suggested.toString())
    }
    var upiId by remember { mutableStateOf("") }
    var accountName by remember { mutableStateOf(profile.displayName) }
    var error by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ElectricIndigo,
        unfocusedBorderColor = ArenaBorder,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedContainerColor = ArenaSurfaceContainer,
        unfocusedContainerColor = ArenaSurfaceContainer,
    )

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("WITHDRAW WINNING PRIZE", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("Available: ${profile.walletBalance} C (₹${profile.walletBalance * coinValueInr}) • Won: ${profile.totalEarned} C", style = MaterialTheme.typography.bodySmall, color = CyberGold)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, "Close", tint = TextSecondary)
                }
            }

            if (!withdrawEnabled) {
                Surface(
                    color = ArenaSurfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CoralFlame.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "Withdrawals are temporarily paused by the owner.",
                        modifier = Modifier.padding(18.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CoralFlame,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                Surface(
                    color = ArenaSurfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.AccountBalance, null, tint = SkyCyan, modifier = Modifier.size(20.dp))
                            Text("Limits: ₹${minWithdraw * coinValueInr} – ₹${maxWithdraw * coinValueInr}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Text(
                            text = "${profile.walletBalance} C",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.titleSmall,
                            color = CyberGold,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val maxAllowed = profile.walletBalance.coerceAtMost(maxWithdraw)
                    listOf(50L, 100L, 200L, 500L, 1000L).forEach { preset ->
                        if (preset in minWithdraw..maxAllowed) {
                            FilterChip(
                                selected = amountText == preset.toString(),
                                onClick = { amountText = preset.toString(); error = null },
                                label = { Text("₹${preset * coinValueInr}", fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = ArenaSurfaceContainer,
                                    selectedContainerColor = ElectricIndigo.copy(alpha = 0.28f),
                                    selectedLabelColor = SkyCyan,
                                    labelColor = TextSecondary,
                                ),
                            )
                        }
                    }
                    if (maxAllowed >= minWithdraw) {
                        FilterChip(
                            selected = amountText == maxAllowed.toString(),
                            onClick = { amountText = maxAllowed.toString(); error = null },
                            label = { Text("MAX (₹${maxAllowed * coinValueInr})", fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = ArenaSurfaceContainer,
                                selectedContainerColor = NeonMint.copy(alpha = 0.22f),
                                selectedLabelColor = NeonMint,
                                labelColor = TextSecondary,
                            ),
                        )
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit).take(7); error = null },
                    label = {
                        val coinsSelected = amountText.toLongOrNull() ?: 0L
                        Text("Withdraw Coins (Min $minWithdraw - Max $maxWithdraw) • Get ₹${coinsSelected * coinValueInr}")
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("withdraw_amount_input"),
                )

                OutlinedTextField(
                    value = upiId,
                    onValueChange = { upiId = it.take(100); error = null },
                    label = { Text("Your UPI ID (e.g. 9876543210@ybl) *") },
                    supportingText = { Text("Money will be sent to this PhonePe / GPay / Paytm UPI") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("withdraw_upi_input"),
                )

                OutlinedTextField(
                    value = accountName,
                    onValueChange = { accountName = it.take(60) },
                    label = { Text("Account Holder Name (Optional)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (error != null) {
                    Text(error ?: "", style = MaterialTheme.typography.bodySmall, color = CoralFlame)
                }

                Button(
                    onClick = {
                        val amt = amountText.toLongOrNull() ?: 0L
                        when {
                            amt !in minWithdraw..maxWithdraw ->
                                error = "Enter $minWithdraw–$maxWithdraw Coins (₹${minWithdraw * coinValueInr}–₹${maxWithdraw * coinValueInr})."
                            amt > profile.walletBalance ->
                                error = "Insufficient balance (${profile.walletBalance} Coins available)."
                            !isValidUpiIdFormat(upiId) ->
                                error = "Enter a valid UPI ID (e.g. name@okaxis or 98xxxx@ybl)."
                            else -> onSubmit(amt, upiId, accountName)
                        }
                    },
                    enabled = !actionBusy,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("submit_withdraw_request_button"),
                ) {
                    if (actionBusy) {
                        CircularProgressIndicator(Modifier.size(22.dp), Color.White, strokeWidth = 2.5.dp)
                    } else {
                        Icon(Icons.Rounded.Send, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("REQUEST WITHDRAWAL", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Shield, null, tint = TextMuted, modifier = Modifier.size(14.dp))
                    Text(
                        "Coins are held safely and sent by the owner. Rejected requests refund instantly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
