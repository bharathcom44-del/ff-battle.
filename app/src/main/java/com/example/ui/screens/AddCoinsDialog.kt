package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.QrCode2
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.PaymentConfig
import com.example.data.UserProfile
import com.example.data.buildUpiPaymentIntent
import com.example.data.buildUpiUriString
import com.example.data.decodeBase64ToImageBitmap
import com.example.data.generateUpiQrBitmap
import com.example.data.isValidUpiIdFormat
import com.example.ui.components.CopyableCredentialBox
import com.example.ui.components.TagBadge
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceContainer
import com.example.ui.theme.CoralFlame
import com.example.ui.theme.CyberGold
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.NeonMint
import com.example.ui.theme.OnNeonMint
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCoinsSheet(
    profile: UserProfile,
    paymentConfig: PaymentConfig?,
    actionBusy: Boolean,
    onCopied: (String) -> Unit,
    onSubmitRequest: (amount: Long, utrNumber: String, payerUpi: String) -> Unit,
    isAdmin: Boolean = false,
    onOpenAdminScanner: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val uploadedQrBitmap = remember(paymentConfig?.qrBase64) {
        paymentConfig?.qrBase64?.let { decodeBase64ToImageBitmap(it) }
    }

    var amountText by remember { mutableStateOf((paymentConfig?.minDeposit ?: 100L).coerceAtLeast(100L).toString()) }
    var useAutoQr by remember(paymentConfig?.qrBase64, paymentConfig?.upiId) {
        val hasUploadedQr = paymentConfig?.qrBase64?.isNotBlank() == true
        mutableStateOf(!hasUploadedQr && paymentConfig?.upiId?.let { isValidUpiIdFormat(it) } == true)
    }
    var utrText by remember { mutableStateOf("") }
    var payerUpi by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val coinValueInr = paymentConfig?.effectiveCoinValueInr ?: 1L
    val selectedAmount = amountText.toLongOrNull() ?: 0L
    val rupeePayable = selectedAmount * coinValueInr
    val autoQrBitmap = remember(paymentConfig?.upiId, paymentConfig?.payeeName, selectedAmount, profile.ign) {
        val upiId = paymentConfig?.upiId.orEmpty()
        if (!isValidUpiIdFormat(upiId)) null
        else {
            val uri = buildUpiUriString(
                upiId = upiId,
                payeeName = paymentConfig?.payeeName.orEmpty(),
                amount = rupeePayable.coerceAtLeast(0L),
                note = "FFBattle-${profile.ign}",
            )
            uri?.let { generateUpiQrBitmap(it, 512) }
        }
    }
    val activeQr = if (useAutoQr && autoQrBitmap != null) autoQrBitmap else (uploadedQrBitmap ?: autoQrBitmap)

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = NeonMint,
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
                    Text("ADD COINS VIA UPI", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("1 Coin = ₹$coinValueInr • Official Owner UPI & QR", style = MaterialTheme.typography.bodySmall, color = NeonMint)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, "Close", tint = TextSecondary)
                }
            }

            if (paymentConfig == null || !paymentConfig.configured) {
                Surface(
                    color = ArenaSurfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CoralFlame.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.QrCode2, null, tint = CoralFlame, modifier = Modifier.size(38.dp))
                        Text("UPI Not Set Up Yet", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(
                            if (isAdmin) {
                                "Upload your PhonePe/GPay/Paytm QR scanner or enter your UPI ID in the Admin Panel so players can pay and add coins."
                            } else {
                                "The app owner has not added their UPI ID or QR scanner yet. Please check back soon."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                        if (isAdmin && onOpenAdminScanner != null) {
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = onOpenAdminScanner,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonMint,
                                    contentColor = OnNeonMint,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("setup_qr_scanner_button"),
                            ) {
                                Icon(Icons.Rounded.QrCode2, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "SET UP MY QR SCANNER",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            } else if (!paymentConfig.paymentsEnabled) {
                Surface(
                    color = ArenaSurfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CoralFlame.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "Coin deposits are temporarily paused by the owner.",
                        modifier = Modifier.padding(18.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CoralFlame,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                // Switch between Auto Amount QR and Owner's Uploaded QR if both exist
                if (autoQrBitmap != null && uploadedQrBitmap != null) {
                    Row(
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = !useAutoQr,
                            onClick = { useAutoQr = false },
                            label = { Text("OWNER SCANNER") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = ArenaSurfaceContainer,
                                selectedContainerColor = ElectricIndigo.copy(alpha = 0.28f),
                                selectedLabelColor = SkyCyan,
                                labelColor = TextSecondary,
                            ),
                        )
                        FilterChip(
                            selected = useAutoQr,
                            onClick = { useAutoQr = true },
                            label = { Text(if (rupeePayable > 0L) "AUTO QR (₹$rupeePayable)" else "AUTO QR") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = ArenaSurfaceContainer,
                                selectedContainerColor = NeonMint.copy(alpha = 0.2f),
                                selectedLabelColor = NeonMint,
                                labelColor = TextSecondary,
                            ),
                        )
                    }
                }

                // Scannable UPI QR Card
                if (activeQr != null) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(2.dp, NeonMint),
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(216.dp),
                    ) {
                        Image(
                            bitmap = activeQr,
                            contentDescription = "Owner UPI QR Scanner",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                    Text(
                        text = if (useAutoQr && autoQrBitmap != null && rupeePayable > 0L) {
                            "Scan with PhonePe, GPay, Paytm or BHIM to pay ₹$rupeePayable for $selectedAmount Coins"
                        } else {
                            "Scan with PhonePe, GPay, Paytm or BHIM (1 Coin = ₹$coinValueInr)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonMint,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Owner's UPI ID (copyable)
                if (paymentConfig.upiId.isNotBlank()) {
                    CopyableCredentialBox(
                        label = "Owner UPI ID (${paymentConfig.payeeName})",
                        value = paymentConfig.upiId,
                        onCopied = onCopied,
                    )
                }

                if (paymentConfig.instructions.isNotBlank()) {
                    Surface(
                        color = ElectricIndigo.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = paymentConfig.instructions,
                            modifier = Modifier.padding(10.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }

                // Quick Amount chips
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(50L, 100L, 200L, 500L, 1000L).forEach { preset ->
                        if (preset in paymentConfig.minDeposit..paymentConfig.maxDeposit) {
                            FilterChip(
                                selected = amountText == preset.toString(),
                                onClick = { amountText = preset.toString(); error = null },
                                label = { Text("$preset", fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = ArenaSurfaceContainer,
                                    selectedContainerColor = CyberGold.copy(alpha = 0.22f),
                                    selectedLabelColor = CyberGold,
                                    labelColor = TextSecondary,
                                ),
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit).take(7); error = null },
                    label = { Text("Coins (Min ${paymentConfig.minDeposit} - Max ${paymentConfig.maxDeposit}) • ₹$rupeePayable") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deposit_amount_input"),
                )

                // Direct UPI App launch button (pre-filled with owner's UPI ID & amount)
                if (paymentConfig.upiId.isNotBlank()) {
                    Button(
                        onClick = {
                            val amt = amountText.toLongOrNull() ?: 0L
                            val intent = buildUpiPaymentIntent(
                                upiId = paymentConfig.upiId,
                                payeeName = paymentConfig.payeeName,
                                amount = amt * coinValueInr,
                                note = "FFBattle-${profile.ign}",
                            )
                            if (intent == null) {
                                error = "Enter a valid amount first."
                            } else {
                                try {
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    onCopied("No UPI app found. Copy the UPI ID or scan the QR above.")
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("open_upi_app_button"),
                    ) {
                        Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("PAY VIA UPI APP (AUTO-FILL)", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    TagBadge("STEP 2", NeonMint)
                    Text("After paying, submit your UTR for owner verification:", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }

                OutlinedTextField(
                    value = utrText,
                    onValueChange = { utrText = it.filter { ch -> ch.isLetterOrDigit() }.take(32); error = null },
                    label = { Text("12-Digit UTR / Transaction Ref ID *") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deposit_utr_input"),
                )
                OutlinedTextField(
                    value = payerUpi,
                    onValueChange = { payerUpi = it.take(100) },
                    label = { Text("Your UPI ID (Optional)") },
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
                            amt !in paymentConfig.minDeposit..paymentConfig.maxDeposit ->
                                error = "Amount must be between ${paymentConfig.minDeposit} and ${paymentConfig.maxDeposit}."
                            utrText.trim().length !in 6..32 ->
                                error = "Enter a valid 6–32 character UTR / Reference ID."
                            else -> onSubmitRequest(amt, utrText, payerUpi)
                        }
                    },
                    enabled = !actionBusy,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonMint, contentColor = OnNeonMint),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("submit_payment_request_button"),
                ) {
                    if (actionBusy) {
                        CircularProgressIndicator(Modifier.size(22.dp), OnNeonMint, strokeWidth = 2.5.dp)
                    } else {
                        Icon(Icons.Rounded.Send, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("SUBMIT FOR OWNER VERIFICATION", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Shield, null, tint = TextMuted, modifier = Modifier.size(14.dp))
                    Text(
                        "Coins are added only after the owner verifies your UTR.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
