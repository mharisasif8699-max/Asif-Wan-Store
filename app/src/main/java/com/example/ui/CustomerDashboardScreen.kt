package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Customer
import com.example.data.CustomerTransaction
import com.example.data.PaymentProof
import com.example.data.StoreConstants
import com.example.data.UiState
import com.example.ui.theme.BorderGold
import com.example.ui.theme.CardElevated
import com.example.ui.theme.DisplayLatinFontFamily
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.util.ImageAndFormatUtils

@Composable
fun CustomerDashboardScreen(
    customer: Customer?,
    transactionsState: UiState<List<CustomerTransaction>>,
    payments: List<PaymentProof>,
    isBusy: Boolean,
    onSubmitPayment: (
        customer: Customer,
        method: String,
        amountText: String,
        trxId: String,
        screenshotBase64: String,
        onDone: () -> Unit
    ) -> Unit,
    onNotify: (String) -> Unit,
    onPortalLogout: () -> Unit
) {
    val context = LocalContext.current

    if (customer == null) {
        StoreCard {
            Text("گاہک کا ریکارڈ دستیاب نہیں ہے۔", color = TextMuted)
            Spacer(Modifier.height(10.dp))
            GoldPrimaryButton(text = "واپس جائیں", onClick = onPortalLogout)
        }
        return
    }

    var showPayBox by remember { mutableStateOf(false) }
    var selectedMethod by remember { mutableStateOf("JazzCash") }
    var payAmount by remember { mutableStateOf("") }
    var payTrxId by remember { mutableStateOf("") }
    var screenshotBase64 by remember { mutableStateOf("") }

    BackHandler {
        if (showPayBox) showPayBox = false else onPortalLogout()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = ImageAndFormatUtils.compressImageToBase64DataUri(context, uri)
            if (encoded != null) {
                screenshotBase64 = encoded
            } else {
                onNotify("اسکرین شاٹ لوڈ کرنے میں مسئلہ آیا۔")
            }
        }
    }

    val myPayments = remember(payments, customer) {
        payments.filter { it.customerId == customer.id || it.customerCode == customer.code }
    }

    val selectedAccount = remember(selectedMethod) {
        StoreConstants.PAYMENT_ACCOUNTS.firstOrNull { it.id == selectedMethod }
            ?: StoreConstants.PAYMENT_ACCOUNTS.first()
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        StoreCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = customer.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = GoldPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "جگہ: ${customer.place} | فون: ${customer.phone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }

                GoldPrimaryButton(
                    text = "پے کریں (ادائیگی)",
                    onClick = {
                        showPayBox = !showPayBox
                        if (showPayBox && payAmount.isBlank() && customer.due > 0L) {
                            payAmount = customer.due.toString()
                        }
                    },
                    modifier = Modifier.testTag("customer_pay_toggle_button")
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatTile(
                    label = "موجودہ کل بل",
                    value = ImageAndFormatUtils.formatPkr(customer.due),
                    valueColor = GoldPrimary,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "کل ادھار لیا",
                    value = ImageAndFormatUtils.formatPkr(customer.given),
                    valueColor = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "کل ادا کیا",
                    value = ImageAndFormatUtils.formatPkr(customer.received),
                    valueColor = SuccessEmerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        AnimatedVisibility(visible = showPayBox) {
            StoreCard {
                Text(
                    text = "بل کی ادائیگی کریں",
                    style = MaterialTheme.typography.titleMedium,
                    color = GoldPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StoreConstants.PAYMENT_ACCOUNTS.forEach { acc ->
                        FilterChip(
                            selected = selectedMethod == acc.id,
                            onClick = { selectedMethod = acc.id },
                            label = { Text(acc.labelUrdu) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldSoft,
                                selectedLabelColor = GoldPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CardElevated,
                    border = BorderStroke(1.dp, BorderGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = selectedAccount.labelUrdu,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "اکاؤنٹ نام: ${selectedAccount.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                            Text(
                                text = "نمبر: ${selectedAccount.number}",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayLatinFontFamily),
                                color = GoldPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = {
                                copyTextToClipboard(context, selectedAccount.labelUrdu, selectedAccount.number)
                                onNotify("نمبر کاپی ہو گیا: ${selectedAccount.number}")
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_code),
                                tint = GoldPrimary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                StoreTextField(
                    value = payAmount,
                    onValueChange = { payAmount = it },
                    label = "ادائیگی کی رقم (Rs.)",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.testTag("customer_pay_amount_input")
                )
                Spacer(Modifier.height(8.dp))
                StoreTextField(
                    value = payTrxId,
                    onValueChange = { payTrxId = it },
                    label = "ٹرانزیکشن ID / حوالہ نمبر (اختیاری)"
                )
                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderGold),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pick_screenshot_button")
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (screenshotBase64.isBlank()) "ادائیگی کا اسکرین شاٹ منتخب کریں"
                        else "اسکرین شاٹ منتخب ہو گیا (تبدیل کریں)",
                        color = TextPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                val previewBitmap = remember(screenshotBase64) {
                    ImageAndFormatUtils.decodeBase64Image(screenshotBase64)
                }
                if (previewBitmap != null) {
                    Spacer(Modifier.height(10.dp))
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.cd_screenshot),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoldPrimaryButton(
                        text = "ادائیگی اور اسکرین شاٹ بھیجیں",
                        enabled = !isBusy,
                        onClick = {
                            onSubmitPayment(
                                customer,
                                selectedMethod,
                                payAmount,
                                payTrxId,
                                screenshotBase64
                            ) {
                                payAmount = ""
                                payTrxId = ""
                                screenshotBase64 = ""
                                showPayBox = false
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("submit_payment_button")
                    )

                    OutlinedButton(
                        onClick = { showPayBox = false },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderGold)
                    ) {
                        Text("بند کریں", color = TextMuted)
                    }
                }
            }
        }

        StoreCard {
            Text(
                text = "لی گئی چیزوں اور لین دین کی تفصیل",
                style = MaterialTheme.typography.titleMedium,
                color = GoldPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            when (transactionsState) {
                is UiState.Loading -> LoadingCard()
                is UiState.Error -> ErrorCard(transactionsState.message)
                is UiState.Success -> {
                    if (transactionsState.data.isEmpty()) {
                        Text("کوئی لین دین درج نہیں ہے۔", color = TextMuted, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            transactionsState.data.forEach { tx ->
                                TransactionRowItem(tx = tx)
                            }
                        }
                    }
                }
            }
        }

        StoreCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Payment, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                Text(
                    text = "میری بھیجی گئی ادائیگیاں",
                    style = MaterialTheme.typography.titleMedium,
                    color = GoldPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(10.dp))
            if (myPayments.isEmpty()) {
                Text("ابھی کوئی ادائیگی نہیں بھیجی گئی۔", color = TextMuted, style = MaterialTheme.typography.bodyMedium)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    myPayments.forEach { p ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CardElevated,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${p.method} — ${ImageAndFormatUtils.formatPkr(p.amount)}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayLatinFontFamily),
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${p.dateLabel} • حوالہ: ${p.trxId}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                                StatusPill(status = p.status)
                            }
                        }
                    }
                }
            }
        }
    }
}
