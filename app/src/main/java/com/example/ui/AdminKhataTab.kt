package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.Customer
import com.example.data.CustomerTransaction
import com.example.data.UiState
import com.example.ui.theme.BorderGold
import com.example.ui.theme.CardElevated
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.DisplayLatinFontFamily
import com.example.ui.theme.GoldDarkInk
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.util.ImageAndFormatUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminKhataTab(
    customers: List<Customer>,
    isBusy: Boolean,
    selectedHistoryCustomer: Customer?,
    transactionsState: UiState<List<CustomerTransaction>>,
    onSaveEntry: (
        code: String,
        name: String,
        phone: String,
        place: String,
        item: String,
        amountText: String,
        type: String,
        onReset: () -> Unit
    ) -> Unit,
    onQuickTx: (Customer, type: String, item: String, amountText: String, onDone: () -> Unit) -> Unit,
    onOpenHistory: (String) -> Unit,
    onCloseHistory: () -> Unit,
    onDeleteCustomer: (String) -> Unit,
    onCopyMessage: (String) -> Unit
) {
    val context = LocalContext.current

    var codeInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var phoneInput by remember { mutableStateOf("") }
    var placeInput by remember { mutableStateOf("") }
    var itemInput by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("") }
    var txType by remember { mutableStateOf("udhar") }
    var searchQuery by remember { mutableStateOf("") }

    var quickTxTarget by remember { mutableStateOf<Pair<Customer, String>?>(null) }
    var deleteTarget by remember { mutableStateOf<Customer?>(null) }

    val previewText = remember(codeInput, nameInput, amountInput, txType, customers) {
        val amt = amountInput.trim().toLongOrNull()
        if (amt == null || amt <= 0L) {
            "حساب کا اندازہ: رقم درج کریں"
        } else {
            val cleanCode = codeInput.trim()
            val cleanName = nameInput.trim().lowercase()
            val matched = customers.firstOrNull { c ->
                (cleanCode.isNotEmpty() && c.code.trim() == cleanCode) ||
                    (cleanCode.isEmpty() && cleanName.isNotEmpty() && c.name.trim().lowercase() == cleanName)
            }
            val currentDue = matched?.due ?: 0L
            val nextDue = if (txType == "udhar") currentDue + amt else currentDue - amt
            "موجودہ بل: ${ImageAndFormatUtils.formatPkr(currentDue)}  ←  نیا بل: ${ImageAndFormatUtils.formatPkr(nextDue)}"
        }
    }

    val filteredCustomers = remember(customers, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) customers
        else customers.filter {
            it.name.lowercase().contains(q) ||
                it.place.lowercase().contains(q) ||
                it.phone.lowercase().contains(q) ||
                it.code.lowercase().contains(q)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        StoreCard {
            Text(
                text = "نیا ادھار / وصولی یا نیا گاہک درج کریں",
                style = MaterialTheme.typography.titleMedium,
                color = GoldPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StoreTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it },
                    label = "گاہک کا خفیہ کوڈ (نئے کے لیے خالی چھوڑ دیں)",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.testTag("khata_code_input")
                )
                StoreTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = "گاہک کا نام (لازمی)",
                    modifier = Modifier.testTag("khata_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StoreTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        label = "فون نمبر (اختیاری)",
                        keyboardType = KeyboardType.Phone,
                        modifier = Modifier.weight(1f)
                    )
                    StoreTextField(
                        value = placeInput,
                        onValueChange = { placeInput = it },
                        label = "جگہ / محلہ / پتہ",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StoreTextField(
                        value = itemInput,
                        onValueChange = { itemInput = it },
                        label = "لی گئی چیز / تفصیل",
                        modifier = Modifier.weight(1.3f)
                    )
                    StoreTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = "رقم (Rs.)",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("khata_amount_input")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = txType == "udhar",
                        onClick = { txType = "udhar" },
                        label = { Text("ادھار دیا (+ بل بڑھے گا)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldSoft,
                            selectedLabelColor = GoldPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = txType == "vasooli",
                        onClick = { txType = "vasooli" },
                        label = { Text("پیسے وصول کیے (- کم ہوگا)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SuccessEmerald.copy(alpha = 0.18f),
                            selectedLabelColor = SuccessEmerald
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = previewText,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )

                GoldPrimaryButton(
                    text = "محفوظ کریں اور اپڈیٹ کریں",
                    enabled = !isBusy,
                    onClick = {
                        onSaveEntry(
                            codeInput,
                            nameInput,
                            phoneInput,
                            placeInput,
                            itemInput,
                            amountInput,
                            txType
                        ) {
                            codeInput = ""
                            nameInput = ""
                            phoneInput = ""
                            placeInput = ""
                            itemInput = ""
                            amountInput = ""
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("khata_save_button")
                )
            }
        }

        StoreCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "تمام گاہکوں کا کھاتہ (${filteredCustomers.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = GoldPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(8.dp))
            StoreTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = "نام، جگہ، فون یا کوڈ سے تلاش...",
                modifier = Modifier.testTag("khata_search_input")
            )
            Spacer(Modifier.height(10.dp))

            if (filteredCustomers.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "ابھی کوئی گاہک ریکارڈ نہیں ہے۔",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    filteredCustomers.forEach { customer ->
                        CustomerLedgerCard(
                            customer = customer,
                            onCall = { dialPhoneNumber(context, customer.phone) },
                            onCopyCode = {
                                copyTextToClipboard(context, "Customer Code", customer.code)
                                onCopyMessage("گاہک کوڈ کاپی ہو گیا: ${customer.code}")
                            },
                            onUdhar = { quickTxTarget = customer to "udhar" },
                            onVasooli = { quickTxTarget = customer to "vasooli" },
                            onDetails = { onOpenHistory(customer.id) },
                            onDelete = { deleteTarget = customer }
                        )
                    }
                }
            }
        }
    }

    quickTxTarget?.let { (customer, type) ->
        QuickTransactionDialog(
            customer = customer,
            type = type,
            isBusy = isBusy,
            onDismiss = { quickTxTarget = null },
            onConfirm = { item, amount ->
                onQuickTx(customer, type, item, amount) {
                    quickTxTarget = null
                }
            }
        )
    }

    deleteTarget?.let { customer ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = CardSurface,
            title = { Text("ریکارڈ حذف کریں؟", color = GoldPrimary) },
            text = {
                Text(
                    "کیا آپ واقعی ${customer.name} کا مکمل کھاتہ اور لین دین حذف کرنا چاہتے ہیں؟",
                    color = TextPrimary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCustomer(customer.id)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerCoral)
                ) {
                    Text("حذف کریں", color = TextPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("نہیں", color = TextMuted)
                }
            }
        )
    }

    if (selectedHistoryCustomer != null) {
        BackHandler { onCloseHistory() }
        CustomerHistoryDialog(
            customer = selectedHistoryCustomer,
            transactionsState = transactionsState,
            onDismiss = onCloseHistory
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomerLedgerCard(
    customer: Customer,
    onCall: () -> Unit,
    onCopyCode: () -> Unit,
    onUdhar: () -> Unit,
    onVasooli: () -> Unit,
    onDetails: () -> Unit,
    onDelete: () -> Unit
) {
    val due = customer.due
    val dueColor = if (due > 0L) GoldPrimary else SuccessEmerald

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
                        text = customer.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = customer.place,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "بقایا بل",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    Text(
                        text = ImageAndFormatUtils.formatPkr(due),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayLatinFontFamily),
                        color = dueColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CopyableCodeChip(code = customer.code, onCopy = onCopyCode)
                if (customer.phone != "—") {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, BorderGold),
                        modifier = Modifier.clickable(onClick = onCall)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = stringResource(R.string.cd_call_shop),
                                tint = GoldPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = customer.phone,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = DisplayLatinFontFamily),
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            if (customer.lastItem.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "آخری اندراج: ${customer.lastItem} (${customer.lastTxDate})",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }

            Spacer(Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onUdhar,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldDarkInk),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ادھار", style = MaterialTheme.typography.labelMedium)
                }

                Button(
                    onClick = onVasooli,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald, contentColor = GoldDarkInk),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("وصولی", style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = onDetails,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderGold),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.History, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تفصیل", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "حذف کریں",
                        tint = DangerCoral,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickTransactionDialog(
    customer: Customer,
    type: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (item: String, amount: String) -> Unit
) {
    val isUdhar = type == "udhar"
    var item by remember { mutableStateOf(if (isUdhar) "ادھار سامان" else "نقد وصولی") }
    var amount by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Text(
                text = if (isUdhar) "+ ادھار درج کریں (${customer.name})" else "- وصولی درج کریں (${customer.name})",
                color = GoldPrimary,
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StoreTextField(
                    value = item,
                    onValueChange = { item = it },
                    label = if (isUdhar) "کیا چیز لی ہے؟" else "وصولی کی تفصیل"
                )
                StoreTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = "رقم (Rs.)",
                    keyboardType = KeyboardType.Number
                )
            }
        },
        confirmButton = {
            GoldPrimaryButton(
                text = "محفوظ کریں",
                enabled = !isBusy,
                onClick = { onConfirm(item, amount) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("منسوخ", color = TextMuted)
            }
        }
    )
}

@Composable
private fun CustomerHistoryDialog(
    customer: Customer,
    transactionsState: UiState<List<CustomerTransaction>>,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CardSurface,
            border = BorderStroke(1.dp, BorderGold),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${customer.name} — ${customer.place}",
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "موجودہ بل: ${ImageAndFormatUtils.formatPkr(customer.due)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = TextPrimary
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

                when (transactionsState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = GoldPrimary)
                        }
                    }
                    is UiState.Error -> {
                        Text(
                            text = transactionsState.message,
                            color = DangerCoral,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    is UiState.Success -> {
                        if (transactionsState.data.isEmpty()) {
                            Text(
                                text = "کوئی لین دین درج نہیں ہے۔",
                                color = TextMuted,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(vertical = 18.dp)
                            )
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(transactionsState.data, key = { it.id }) { tx ->
                                    TransactionRowItem(tx = tx)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
