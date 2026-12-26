package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DEFAULT_COIN_VALUE_INR
import com.example.data.PaymentConfig
import com.example.data.PaymentRequest
import com.example.data.PaymentRequestStatus
import com.example.data.WithdrawRequest
import com.example.data.WithdrawStatus
import com.example.data.buildUpiPaymentIntent
import com.example.data.buildUpiUriString
import com.example.data.decodeBase64ToImageBitmap
import com.example.data.encodeQrImageUriToBase64
import com.example.data.generateUpiQrBitmap
import com.example.data.isValidUpiIdFormat
import com.example.ui.components.EmptyArenaState
import com.example.ui.components.TagBadge
import com.example.ui.state.UiState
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
import kotlinx.coroutines.launch

@Composable
fun AdminPaymentsSection(
    paymentConfig: PaymentConfig?,
    requestsState: UiState<List<PaymentRequest>>,
    withdrawRequestsState: UiState<List<WithdrawRequest>>,
    actionBusy: Boolean,
    onSaveConfig: (
        upiId: String,
        payeeName: String,
        qrBase64: String,
        instructions: String,
        minDeposit: Long,
        maxDeposit: Long,
        minWithdraw: Long,
        maxWithdraw: Long,
        coinValueInr: Long,
        paymentsEnabled: Boolean,
        withdrawEnabled: Boolean,
        dailyBonusEnabled: Boolean,
    ) -> Unit,
    onApproveRequest: (PaymentRequest, String) -> Unit,
    onRejectRequest: (PaymentRequest, String) -> Unit,
    onMarkWithdrawPaid: (WithdrawRequest, String, String) -> Unit,
    onRejectWithdraw: (WithdrawRequest, String) -> Unit,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sectionTab by remember { mutableIntStateOf(0) } // 0 = Scanner & Rates, 1 = Deposits, 2 = Withdraws

    var upiId by remember(paymentConfig?.upiId) { mutableStateOf(paymentConfig?.upiId ?: "") }
    var payeeName by remember(paymentConfig?.payeeName) { mutableStateOf(paymentConfig?.payeeName ?: "FF Battle") }
    var qrBase64 by remember(paymentConfig?.qrBase64) { mutableStateOf(paymentConfig?.qrBase64 ?: "") }
    var instructions by remember(paymentConfig?.instructions) {
        mutableStateOf(paymentConfig?.instructions ?: "Scan QR or pay to my UPI ID and submit your 12-digit UTR ID.")
    }
    var minDeposit by remember(paymentConfig?.minDeposit) { mutableStateOf((paymentConfig?.minDeposit ?: 10L).toString()) }
    var maxDeposit by remember(paymentConfig?.maxDeposit) { mutableStateOf((paymentConfig?.maxDeposit ?: 10000L).toString()) }
    var minWithdraw by remember(paymentConfig?.minWithdraw) { mutableStateOf((paymentConfig?.minWithdraw ?: 50L).toString()) }
    var maxWithdraw by remember(paymentConfig?.maxWithdraw) { mutableStateOf((paymentConfig?.maxWithdraw ?: 5000L).toString()) }
    var coinValueInrText by remember(paymentConfig?.coinValueInr) {
        mutableStateOf((paymentConfig?.effectiveCoinValueInr ?: DEFAULT_COIN_VALUE_INR).toString())
    }
    var paymentsEnabled by remember(paymentConfig?.paymentsEnabled) { mutableStateOf(paymentConfig?.paymentsEnabled ?: true) }
    var withdrawEnabled by remember(paymentConfig?.withdrawEnabled) { mutableStateOf(paymentConfig?.withdrawEnabled ?: true) }
    var qrProcessing by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    val uploadedQrPreview = remember(qrBase64) { decodeBase64ToImageBitmap(qrBase64) }
    val autoQrPreview = remember(upiId, payeeName) {
        val uri = buildUpiUriString(upiId = upiId, payeeName = payeeName, amount = 0L, note = "FFBattle")
        uri?.let { generateUpiQrBitmap(it, 360) }
    }
    val shownQr = uploadedQrPreview ?: autoQrPreview

    val depositList = (requestsState as? UiState.Success)?.data ?: emptyList()
    val withdrawList = (withdrawRequestsState as? UiState.Success)?.data ?: emptyList()
    val pendingDeposits = depositList.count { it.parsedStatus == PaymentRequestStatus.PENDING }
    val pendingWithdraws = withdrawList.count { it.parsedStatus == WithdrawStatus.PENDING }

    // Zero-permission Android Photo Picker (Google Play policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            qrProcessing = true
            scope.launch {
                encodeQrImageUriToBase64(context, uri)
                    .onSuccess { encoded ->
                        qrBase64 = encoded
                        onMessage("Custom QR uploaded! Tap Save Settings to publish.")
                    }
                    .onFailure {
                        onMessage(it.localizedMessage ?: "Failed to load QR image.")
                    }
                qrProcessing = false
            }
        }
    }

    val colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = NeonMint,
        unfocusedBorderColor = ArenaBorder,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedContainerColor = ArenaSurfaceContainer,
        unfocusedContainerColor = ArenaSurfaceContainer,
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        // Sub-navigation: Settings | Deposits | Withdraws
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ArenaSurfaceContainer)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val subTabs = listOf(
                "SCANNER",
                if (pendingDeposits > 0) "ADD ($pendingDeposits)" else "ADD COINS",
                if (pendingWithdraws > 0) "W/D ($pendingWithdraws)" else "WITHDRAW",
            )
            subTabs.forEachIndexed { idx, label ->
                val active = sectionTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) NeonMint else Color.Transparent)
                        .clickable { sectionTab = idx }
                        .testTag("admin_pay_subtab_$idx"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) OnNeonMint else TextSecondary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (sectionTab) {
                0 -> item {
                    Surface(
                        color = ArenaSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, NeonMint.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.QrCode2, null, tint = NeonMint, modifier = Modifier.size(22.dp))
                                Column {
                                    Text("MY UPI & AUTO QR SCANNER", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                    Text("Type your UPI ID to auto-generate a real scannable QR.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }

                            HorizontalDivider(color = ArenaBorder)

                            // Live QR Preview (Auto from UPI ID OR Uploaded Photo)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    color = if (shownQr != null) Color.White else ArenaSurfaceContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.5.dp, if (shownQr != null) NeonMint else ArenaBorder),
                                    modifier = Modifier.size(104.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (shownQr != null) {
                                            Image(
                                                bitmap = shownQr,
                                                contentDescription = "UPI QR Preview",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.padding(5.dp),
                                            )
                                        } else {
                                            Icon(Icons.Rounded.QrCode2, null, tint = TextMuted, modifier = Modifier.size(38.dp))
                                        }
                                    }
                                }

                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TagBadge(
                                        text = when {
                                            uploadedQrPreview != null -> "CUSTOM QR UPLOADED"
                                            autoQrPreview != null -> "LIVE AUTO QR READY"
                                            else -> "ENTER UPI ID BELOW"
                                        },
                                        color = if (shownQr != null) NeonMint else CyberGold,
                                    )
                                    Text(
                                        text = if (shownQr != null) {
                                            "Players can scan directly with PhonePe, GPay or Paytm."
                                        } else {
                                            "No gallery photo needed! Just type your UPI ID below."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                    Button(
                                        onClick = {
                                            photoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        enabled = !qrProcessing,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo, contentColor = Color.White),
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("admin_upload_qr_button"),
                                    ) {
                                        if (qrProcessing) {
                                            CircularProgressIndicator(Modifier.size(18.dp), Color.White, strokeWidth = 2.dp)
                                        } else {
                                            Icon(Icons.Rounded.Upload, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                if (uploadedQrPreview != null) "CHANGE SCANNER QR" else "UPLOAD SCANNER QR",
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        }
                                    }
                                    if (qrBase64.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = { qrBase64 = "" },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, CoralFlame.copy(alpha = 0.5f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralFlame),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp),
                                        ) {
                                            Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("REMOVE QR PHOTO", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = upiId,
                                onValueChange = { upiId = it.take(100); formError = null },
                                label = { Text("My UPI ID (e.g. 9876543210@ybl)") },
                                supportingText = {
                                    Text(
                                        if (isValidUpiIdFormat(upiId)) "Valid UPI ID — Auto QR active!" else "Format: name@okicici, phone@ybl, name@paytm",
                                        color = if (isValidUpiIdFormat(upiId)) NeonMint else TextMuted,
                                    )
                                },
                                singleLine = true,
                                colors = colors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_upi_input"),
                            )
                            OutlinedTextField(
                                value = payeeName,
                                onValueChange = { payeeName = it.take(60); formError = null },
                                label = { Text("My Payee / Display Name") },
                                singleLine = true,
                                colors = colors,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Text("Deposit Limits (₹ / Coins)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = minDeposit,
                                    onValueChange = { minDeposit = it.filter(Char::isDigit).take(6) },
                                    label = { Text("Min Deposit") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    colors = colors,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = maxDeposit,
                                    onValueChange = { maxDeposit = it.filter(Char::isDigit).take(7) },
                                    label = { Text("Max Deposit") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    colors = colors,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            Text("Withdrawal Limits (₹ / Coins)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = minWithdraw,
                                    onValueChange = { minWithdraw = it.filter(Char::isDigit).take(6) },
                                    label = { Text("Min Withdraw") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    colors = colors,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = maxWithdraw,
                                    onValueChange = { maxWithdraw = it.filter(Char::isDigit).take(7) },
                                    label = { Text("Max Withdraw") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    colors = colors,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            Text("Coin Value (Owner Control)", style = MaterialTheme.typography.labelSmall, color = CyberGold)
                            OutlinedTextField(
                                value = coinValueInrText,
                                onValueChange = { coinValueInrText = it.filter(Char::isDigit).take(4); formError = null },
                                label = { Text("1 Coin = ₹ (Rupees)") },
                                supportingText = { Text("Default: 1 Coin = ₹1 (applies to deposits & withdrawals)", color = NeonMint) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = colors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_coin_value_inr_input"),
                            )

                            OutlinedTextField(
                                value = instructions,
                                onValueChange = { instructions = it.take(300) },
                                label = { Text("Instructions for players") },
                                maxLines = 2,
                                colors = colors,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            // Master Owner Toggles
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Enable UPI Deposits", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text("Players can scan QR & add coins", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                }
                                Switch(
                                    checked = paymentsEnabled,
                                    onCheckedChange = { paymentsEnabled = it },
                                    colors = SwitchDefaults.colors(checkedThumbColor = OnNeonMint, checkedTrackColor = NeonMint),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Enable UPI Withdrawals", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text("Players can request payout to their UPI", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                }
                                Switch(
                                    checked = withdrawEnabled,
                                    onCheckedChange = { withdrawEnabled = it },
                                    colors = SwitchDefaults.colors(checkedThumbColor = OnNeonMint, checkedTrackColor = NeonMint),
                                )
                            }
                            Surface(
                                color = ElectricIndigo.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Zero Free Coins Active: New players start with 0 coins & daily free bonus is disabled.\nNote: Static UPI QR requires owner UTR approval in ADD COINS to stop fake payments. Automatic coin credit requires a payment gateway webhook (Razorpay / Cashfree / PhonePe PG).",
                                    modifier = Modifier.padding(10.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }

                            if (formError != null) {
                                Text(formError ?: "", style = MaterialTheme.typography.bodySmall, color = CoralFlame)
                            }

                            Button(
                                onClick = {
                                    val minD = minDeposit.toLongOrNull() ?: 10L
                                    val maxD = maxDeposit.toLongOrNull() ?: 10000L
                                    val minW = minWithdraw.toLongOrNull() ?: 50L
                                    val maxW = maxWithdraw.toLongOrNull() ?: 5000L
                                    val coinInr = coinValueInrText.toLongOrNull() ?: DEFAULT_COIN_VALUE_INR
                                    when {
                                        upiId.isNotBlank() && !isValidUpiIdFormat(upiId) ->
                                            formError = "Enter a valid UPI ID (e.g. name@upi)."
                                        payeeName.isBlank() ->
                                            formError = "Payee name is required."
                                        minD < 1L || maxD < minD ->
                                            formError = "Check min & max deposit amounts."
                                        minW < 1L || maxW < minW ->
                                            formError = "Check min & max withdraw amounts."
                                        coinInr !in 1L..1000L ->
                                            formError = "1 Coin value must be between ₹1 and ₹1000."
                                        else -> onSaveConfig(
                                            upiId, payeeName, qrBase64, instructions,
                                            minD, maxD, minW, maxW,
                                            coinInr,
                                            paymentsEnabled, withdrawEnabled, false,
                                        )
                                    }
                                },
                                enabled = !actionBusy && !qrProcessing,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonMint, contentColor = OnNeonMint),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("admin_save_payment_config_button"),
                            ) {
                                Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("SAVE SCANNER, UPI & RATES", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                1 -> when (requestsState) {
                    is UiState.Loading -> item {
                        Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = NeonMint)
                        }
                    }
                    is UiState.Error -> item {
                        EmptyArenaState(Icons.Rounded.Payments, "Couldn't Load Deposits", requestsState.message)
                    }
                    is UiState.Success -> {
                        if (requestsState.data.isEmpty()) {
                            item {
                                EmptyArenaState(
                                    Icons.Rounded.Payments,
                                    "No Deposit Requests Yet",
                                    "When players pay to your UPI/QR and submit a UTR, approve or reject them here.",
                                )
                            }
                        } else {
                            items(requestsState.data, key = { "dep_${it.id}" }) { req ->
                                AdminPaymentRequestCard(
                                    request = req,
                                    busy = actionBusy,
                                    onCopyUtr = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("UTR", req.utrNumber))
                                        onMessage("UTR copied!")
                                    },
                                    onApprove = { onApproveRequest(req, "Verified by owner") },
                                    onReject = { onRejectRequest(req, "UTR not matched") },
                                )
                            }
                        }
                    }
                }

                2 -> when (withdrawRequestsState) {
                    is UiState.Loading -> item {
                        Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = NeonMint)
                        }
                    }
                    is UiState.Error -> item {
                        EmptyArenaState(Icons.Rounded.AccountBalance, "Couldn't Load Withdraws", withdrawRequestsState.message)
                    }
                    is UiState.Success -> {
                        if (withdrawRequestsState.data.isEmpty()) {
                            item {
                                EmptyArenaState(
                                    Icons.Rounded.AccountBalance,
                                    "No Withdrawal Requests Yet",
                                    "When players withdraw coins to their UPI, pay them and mark paid or refund here.",
                                )
                            }
                        } else {
                            items(withdrawRequestsState.data, key = { "wd_${it.id}" }) { wreq ->
                                AdminWithdrawRequestCard(
                                    request = wreq,
                                    coinValueInr = paymentConfig?.effectiveCoinValueInr ?: DEFAULT_COIN_VALUE_INR,
                                    busy = actionBusy,
                                    onCopyUpi = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("UPI ID", wreq.upiId))
                                        onMessage("Player UPI copied!")
                                    },
                                    onOpenUpiApp = {
                                        val coinInr = paymentConfig?.effectiveCoinValueInr ?: DEFAULT_COIN_VALUE_INR
                                        val intent = buildUpiPaymentIntent(
                                            upiId = wreq.upiId,
                                            payeeName = wreq.accountName.ifBlank { wreq.ign },
                                            amount = wreq.amount * coinInr,
                                            note = "FFBattle-Payout",
                                        )
                                        if (intent != null) {
                                            try {
                                                context.startActivity(intent)
                                            } catch (_: Exception) {
                                                onMessage("No UPI app on this device. Copy the player's UPI ID to pay.")
                                            }
                                        }
                                    },
                                    onMarkPaid = { utr -> onMarkWithdrawPaid(wreq, utr, "Paid via UPI") },
                                    onRejectRefund = { onRejectWithdraw(wreq, "Rejected & refunded by owner") },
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
private fun AdminPaymentRequestCard(
    request: PaymentRequest,
    busy: Boolean,
    onCopyUtr: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    val badgeColor = when (request.parsedStatus) {
        PaymentRequestStatus.PENDING -> CyberGold
        PaymentRequestStatus.APPROVED -> NeonMint
        PaymentRequestStatus.REJECTED -> CoralFlame
    }

    Surface(
        color = ArenaSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (request.parsedStatus == PaymentRequestStatus.PENDING) CyberGold.copy(alpha = 0.55f) else ArenaBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TagBadge(request.parsedStatus.label.uppercase(), badgeColor)
                    Text(request.ign, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Text(
                    text = "+${request.amount} C",
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.titleMedium,
                    color = CyberGold,
                    fontWeight = FontWeight.Bold,
                )
            }

            Column {
                Text("UID: ${request.ffUid} • ${request.email}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.clickable(onClick = onCopyUtr),
                ) {
                    Text(
                        text = "UTR: ${request.utrNumber}",
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = SkyCyan,
                    )
                    Icon(Icons.Rounded.ContentCopy, "Copy UTR", tint = TextSecondary, modifier = Modifier.size(14.dp))
                }
                if (request.payerUpi.isNotBlank()) {
                    Text("From: ${request.payerUpi}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }

            if (request.parsedStatus == PaymentRequestStatus.PENDING) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onApprove,
                        enabled = !busy,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonMint, contentColor = OnNeonMint),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("APPROVE +${request.amount}", style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = onReject,
                        enabled = !busy,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CoralFlame, contentColor = Color.White),
                        modifier = Modifier
                            .weight(0.75f)
                            .height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Close, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("REJECT", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminWithdrawRequestCard(
    request: WithdrawRequest,
    coinValueInr: Long,
    busy: Boolean,
    onCopyUpi: () -> Unit,
    onOpenUpiApp: () -> Unit,
    onMarkPaid: (String) -> Unit,
    onRejectRefund: () -> Unit,
) {
    val badgeColor = when (request.parsedStatus) {
        WithdrawStatus.PENDING -> CyberGold
        WithdrawStatus.PAID -> NeonMint
        WithdrawStatus.REJECTED -> CoralFlame
    }
    var payoutUtr by remember { mutableStateOf(request.payoutUtr) }
    val rupeeAmount = request.amount * coinValueInr

    Surface(
        color = ArenaSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (request.parsedStatus == WithdrawStatus.PENDING) ElectricIndigo.copy(alpha = 0.65f) else ArenaBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TagBadge(request.parsedStatus.label.uppercase(), badgeColor)
                    Text(request.ign, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Text(
                    text = "₹$rupeeAmount",
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.titleMedium,
                    color = CoralFlame,
                    fontWeight = FontWeight.Bold,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "UID: ${request.ffUid}" + if (request.accountName.isNotBlank()) " • ${request.accountName}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.clickable(onClick = onCopyUpi),
                ) {
                    Text(
                        text = "UPI: ${request.upiId}",
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = SkyCyan,
                    )
                    Icon(Icons.Rounded.ContentCopy, "Copy player UPI", tint = TextSecondary, modifier = Modifier.size(14.dp))
                }
                if (request.payoutUtr.isNotBlank()) {
                    Text("Payout UTR: ${request.payoutUtr}", style = MaterialTheme.typography.bodySmall, color = NeonMint)
                }
            }

            if (request.parsedStatus == WithdrawStatus.PENDING) {
                Button(
                    onClick = onOpenUpiApp,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("PAY ₹$rupeeAmount VIA UPI APP", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }

                OutlinedTextField(
                    value = payoutUtr,
                    onValueChange = { payoutUtr = it.take(40) },
                    label = { Text("Payout UTR / Ref (Optional)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonMint,
                        unfocusedBorderColor = ArenaBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = ArenaSurfaceContainer,
                        unfocusedContainerColor = ArenaSurfaceContainer,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onMarkPaid(payoutUtr) },
                        enabled = !busy,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonMint, contentColor = OnNeonMint),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("MARK PAID", style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = onRejectRefund,
                        enabled = !busy,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CoralFlame, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Close, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("REFUND", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

