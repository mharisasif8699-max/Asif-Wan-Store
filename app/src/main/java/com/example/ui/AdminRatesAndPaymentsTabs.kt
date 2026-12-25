package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.PaymentProof
import com.example.data.RateItem
import com.example.ui.theme.BorderGold
import com.example.ui.theme.CardElevated
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.DisplayLatinFontFamily
import com.example.ui.theme.GoldDarkInk
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.util.ImageAndFormatUtils

@Composable
fun AdminRatesTab(
    rates: List<RateItem>,
    isBusy: Boolean,
    onSaveRate: (name: String, unit: String, buyText: String, sellText: String, onDone: () -> Unit) -> Unit,
    onUpdateRate: (rateId: String, buyText: String, sellText: String, onDone: () -> Unit) -> Unit,
    onDeleteRate: (rateId: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("") }
    var buyText by remember { mutableStateOf("") }
    var sellText by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }

    var editingRate by remember { mutableStateOf<RateItem?>(null) }
    var deletingRate by remember { mutableStateOf<RateItem?>(null) }

    val profitPreview = remember(buyText, sellText) {
        val b = buyText.trim().toLongOrNull()
        val s = sellText.trim().toLongOrNull()
        if (b == null && s == null) {
            "منافع کا اندازہ: خرید اور بیچ ریٹ درج کریں"
        } else {
            val profit = (s ?: 0L) - (b ?: 0L)
            "فی یونٹ منافع: ${ImageAndFormatUtils.formatPkr(profit)}"
        }
    }

    val filteredRates = remember(rates, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) rates
        else rates.filter {
            it.name.lowercase().contains(q) || it.unit.lowercase().contains(q)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        StoreCard {
            Text(
                text = "نئی چیز کا خرید اور بیچ ریٹ محفوظ کریں (صرف ایڈمن)",
                style = MaterialTheme.typography.titleMedium,
                color = GoldPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StoreTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = "چیز کا نام",
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("rate_name_input")
                    )
                    StoreTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = "یونٹ (مثلاً فی کلو، عدد)",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StoreTextField(
                        value = buyText,
                        onValueChange = { buyText = it },
                        label = "خریداری ریٹ (Rs.)",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("rate_buy_input")
                    )
                    StoreTextField(
                        value = sellText,
                        onValueChange = { sellText = it },
                        label = "بیچ ریٹ (Rs.)",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("rate_sell_input")
                    )
                }

                Text(
                    text = profitPreview,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )

                GoldPrimaryButton(
                    text = "ریٹ محفوظ کریں",
                    enabled = !isBusy,
                    onClick = {
                        onSaveRate(name, unit, buyText, sellText) {
                            name = ""
                            unit = ""
                            buyText = ""
                            sellText = ""
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rate_save_button")
                )
            }
        }

        StoreCard {
            Text(
                text = "محفوظ شدہ ریٹ لسٹ (${filteredRates.size})",
                style = MaterialTheme.typography.titleMedium,
                color = GoldPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            StoreTextField(
                value = search,
                onValueChange = { search = it },
                label = "چیز کا نام تلاش کریں..."
            )
            Spacer(Modifier.height(10.dp))

            if (filteredRates.isEmpty()) {
                Text(
                    text = "ابھی ریٹ لسٹ میں کوئی چیز شامل نہیں ہے۔",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    modifier = Modifier.padding(vertical = 14.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    filteredRates.forEach { rate ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CardElevated,
                            border = BorderStroke(1.dp, BorderGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rate.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${rate.unit} ${if (rate.updatedAtLabel.isNotBlank()) "• ${rate.updatedAtLabel}" else ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextMuted
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { editingRate = rate }) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = "ترمیم",
                                                tint = GoldPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(onClick = { deletingRate = rate }) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = "حذف",
                                                tint = DangerCoral,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatTile(
                                        label = "خریداری",
                                        value = ImageAndFormatUtils.formatPkr(rate.buy),
                                        valueColor = TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatTile(
                                        label = "فروخت",
                                        value = ImageAndFormatUtils.formatPkr(rate.sell),
                                        valueColor = GoldPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatTile(
                                        label = "منافع",
                                        value = ImageAndFormatUtils.formatPkr(rate.profit),
                                        valueColor = if (rate.profit >= 0) SuccessEmerald else DangerCoral,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingRate?.let { rate ->
        var editBuy by remember(rate.id) { mutableStateOf(rate.buy.toString()) }
        var editSell by remember(rate.id) { mutableStateOf(rate.sell.toString()) }
        AlertDialog(
            onDismissRequest = { editingRate = null },
            containerColor = CardSurface,
            title = { Text("${rate.name} — ریٹ ترمیم", color = GoldPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StoreTextField(
                        value = editBuy,
                        onValueChange = { editBuy = it },
                        label = "نیا خریداری ریٹ (Rs.)",
                        keyboardType = KeyboardType.Number
                    )
                    StoreTextField(
                        value = editSell,
                        onValueChange = { editSell = it },
                        label = "نیا بیچ ریٹ (Rs.)",
                        keyboardType = KeyboardType.Number
                    )
                }
            },
            confirmButton = {
                GoldPrimaryButton(
                    text = "اپڈیٹ کریں",
                    enabled = !isBusy,
                    onClick = {
                        onUpdateRate(rate.id, editBuy, editSell) { editingRate = null }
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { editingRate = null }) {
                    Text("منسوخ", color = TextMuted)
                }
            }
        )
    }

    deletingRate?.let { rate ->
        AlertDialog(
            onDismissRequest = { deletingRate = null },
            containerColor = CardSurface,
            title = { Text("ریٹ حذف کریں؟", color = GoldPrimary) },
            text = { Text("کیا آپ واقعی ${rate.name} کا ریٹ حذف کرنا چاہتے ہیں؟", color = TextPrimary) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRate(rate.id)
                        deletingRate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerCoral)
                ) {
                    Text("حذف کریں", color = TextPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingRate = null }) {
                    Text("نہیں", color = TextMuted)
                }
            }
        )
    }
}

@Composable
fun AdminPaymentsTab(
    payments: List<PaymentProof>,
    isBusy: Boolean,
    onApprove: (PaymentProof) -> Unit,
    onReject: (String) -> Unit
) {
    var previewBitmapBase64 by remember { mutableStateOf<String?>(null) }

    StoreCard {
        Text(
            text = "گاہکوں کی بھیجی گئی ادائیگیاں اور اسکرین شاٹ",
            style = MaterialTheme.typography.titleMedium,
            color = GoldPrimary,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(10.dp))

        if (payments.isEmpty()) {
            Text(
                text = "ابھی کوئی اسکرین شاٹ یا ادائیگی موصول نہیں ہوئی۔",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                payments.forEach { payment ->
                    val bitmap = remember(payment.screenshotBase64) {
                        ImageAndFormatUtils.decodeBase64Image(payment.screenshotBase64)
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CardElevated,
                        border = BorderStroke(1.dp, BorderGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${payment.customerName} (${payment.customerPlace})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${payment.method} — ${ImageAndFormatUtils.formatPkr(payment.amount)}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = DisplayLatinFontFamily),
                                        color = GoldPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "حوالہ / ID: ${payment.trxId} • تاریخ: ${payment.dateLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                                StatusPill(status = payment.status)
                            }

                            if (bitmap != null) {
                                Spacer(Modifier.height(10.dp))
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = stringResource(R.string.cd_screenshot),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { previewBitmapBase64 = payment.screenshotBase64 }
                                )
                            }

                            if (payment.status == "pending") {
                                Spacer(Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = { onApprove(payment) },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SuccessEmerald,
                                            contentColor = GoldDarkInk
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("منظور کریں", style = MaterialTheme.typography.labelLarge)
                                    }

                                    OutlinedButton(
                                        onClick = { onReject(payment.id) },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, DangerCoral),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = null, tint = DangerCoral, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("رد کریں", style = MaterialTheme.typography.labelLarge, color = DangerCoral)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    previewBitmapBase64?.let { raw ->
        val fullBmp = remember(raw) { ImageAndFormatUtils.decodeBase64Image(raw) }
        if (fullBmp != null) {
            Dialog(onDismissRequest = { previewBitmapBase64 = null }) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CardSurface,
                    border = BorderStroke(1.dp, BorderGold)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("ادائیگی کا اسکرین شاٹ", color = GoldPrimary, style = MaterialTheme.typography.titleMedium)
                            IconButton(onClick = { previewBitmapBase64 = null }) {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_back), tint = TextPrimary)
                            }
                        }
                        Image(
                            bitmap = fullBmp.asImageBitmap(),
                            contentDescription = stringResource(R.string.cd_screenshot),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 460.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
            }
        }
    }
}
