package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdminTab
import com.example.data.Customer
import com.example.data.CustomerTransaction
import com.example.data.PaymentProof
import com.example.data.RateItem
import com.example.data.UiState
import com.example.ui.theme.BorderGold
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.GoldDarkInk
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextPrimary
import com.example.util.ImageAndFormatUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminDashboardScreen(
    customersState: UiState<List<Customer>>,
    ratesState: UiState<List<RateItem>>,
    paymentsState: UiState<List<PaymentProof>>,
    activeTab: AdminTab,
    isBusy: Boolean,
    selectedHistoryCustomerId: String?,
    transactionsState: UiState<List<CustomerTransaction>>,
    onSwitchTab: (AdminTab) -> Unit,
    onSaveEntry: (String, String, String, String, String, String, String, () -> Unit) -> Unit,
    onQuickTx: (Customer, String, String, String, () -> Unit) -> Unit,
    onOpenHistory: (String) -> Unit,
    onCloseHistory: () -> Unit,
    onDeleteCustomer: (String) -> Unit,
    onSaveRate: (String, String, String, String, () -> Unit) -> Unit,
    onUpdateRate: (String, String, String, () -> Unit) -> Unit,
    onDeleteRate: (String) -> Unit,
    onApprovePayment: (PaymentProof) -> Unit,
    onRejectPayment: (String) -> Unit,
    onBuildCsv: () -> String,
    onBuildBackupJson: () -> String,
    onImportBackupJson: (String) -> Unit,
    onNotify: (String) -> Unit,
    onPortalLogout: () -> Unit
) {
    val context = LocalContext.current

    BackHandler(enabled = selectedHistoryCustomerId == null) {
        onPortalLogout()
    }

    val csvCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(onBuildCsv().toByteArray(Charsets.UTF_8))
                }
                onNotify("CSV فائل محفوظ ہو گئی۔")
            } catch (_: Exception) {
                onNotify("CSV محفوظ کرنے میں مسئلہ آیا۔")
            }
        }
    }

    val jsonCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(onBuildBackupJson().toByteArray(Charsets.UTF_8))
                }
                onNotify("بیک اپ فائل محفوظ ہو گئی۔")
            } catch (_: Exception) {
                onNotify("بیک اپ محفوظ کرنے میں مسئلہ آیا۔")
            }
        }
    }

    val jsonOpenLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val jsonText = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                    it.readText()
                }
                if (!jsonText.isNullOrBlank()) {
                    onImportBackupJson(jsonText)
                } else {
                    onNotify("منتخب کردہ فائل خالی ہے۔")
                }
            } catch (_: Exception) {
                onNotify("فائل پڑھنے میں مسئلہ آیا۔")
            }
        }
    }

    val customers = (customersState as? UiState.Success)?.data ?: emptyList()
    val rates = (ratesState as? UiState.Success)?.data ?: emptyList()
    val payments = (paymentsState as? UiState.Success)?.data ?: emptyList()

    val totalDue = remember(customers) { customers.sumOf { it.due } }
    val pendingCount = remember(payments) { payments.count { it.status == "pending" } }
    val selectedCustomer = remember(customers, selectedHistoryCustomerId) {
        customers.firstOrNull { it.id == selectedHistoryCustomerId }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        StoreCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile(
                    label = "کل بقایا ادھار",
                    value = ImageAndFormatUtils.formatPkr(totalDue),
                    valueColor = GoldPrimary,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "کل گاہک",
                    value = customers.size.toString(),
                    valueColor = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile(
                    label = "ریٹ لسٹ اشیاء",
                    value = rates.size.toString(),
                    valueColor = SuccessEmerald,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "زیرِ غور ادائیگیاں",
                    value = pendingCount.toString(),
                    valueColor = if (pendingCount > 0) GoldPrimary else TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { csvCreateLauncher.launch("asif-wan-store-customers.csv") },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldDarkInk),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("export_csv_button")
                ) {
                    Icon(Icons.Filled.TableView, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("CSV ڈاؤن لوڈ", style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = { jsonCreateLauncher.launch("asif-wan-store-backup.json") },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderGold),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("export_json_button")
                ) {
                    Icon(Icons.Filled.CloudDownload, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("بیک اپ ڈاؤن لوڈ", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                }

                OutlinedButton(
                    onClick = { jsonOpenLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderGold),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("import_json_button")
                ) {
                    Icon(Icons.Filled.CloudUpload, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("بیک اپ لوڈ", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AdminTabPill(
                title = stringResource(R.string.tab_khata),
                selected = activeTab == AdminTab.KHATA,
                onClick = { onSwitchTab(AdminTab.KHATA) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tab_khata")
            )
            AdminTabPill(
                title = stringResource(R.string.tab_rates),
                selected = activeTab == AdminTab.RATES,
                onClick = { onSwitchTab(AdminTab.RATES) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tab_rates")
            )
            AdminTabPill(
                title = if (pendingCount > 0) "${stringResource(R.string.tab_payments)} ($pendingCount)"
                else stringResource(R.string.tab_payments),
                selected = activeTab == AdminTab.PAYMENTS,
                onClick = { onSwitchTab(AdminTab.PAYMENTS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tab_payments")
            )
        }

        when (activeTab) {
            AdminTab.KHATA -> {
                when (customersState) {
                    is UiState.Loading -> LoadingCard()
                    is UiState.Error -> ErrorCard(customersState.message)
                    is UiState.Success -> AdminKhataTab(
                        customers = customersState.data,
                        isBusy = isBusy,
                        selectedHistoryCustomer = selectedCustomer,
                        transactionsState = transactionsState,
                        onSaveEntry = onSaveEntry,
                        onQuickTx = onQuickTx,
                        onOpenHistory = onOpenHistory,
                        onCloseHistory = onCloseHistory,
                        onDeleteCustomer = onDeleteCustomer,
                        onCopyMessage = onNotify
                    )
                }
            }
            AdminTab.RATES -> {
                when (ratesState) {
                    is UiState.Loading -> LoadingCard()
                    is UiState.Error -> ErrorCard(ratesState.message)
                    is UiState.Success -> AdminRatesTab(
                        rates = ratesState.data,
                        isBusy = isBusy,
                        onSaveRate = onSaveRate,
                        onUpdateRate = onUpdateRate,
                        onDeleteRate = onDeleteRate
                    )
                }
            }
            AdminTab.PAYMENTS -> {
                when (paymentsState) {
                    is UiState.Loading -> LoadingCard()
                    is UiState.Error -> ErrorCard(paymentsState.message)
                    is UiState.Success -> AdminPaymentsTab(
                        payments = paymentsState.data,
                        isBusy = isBusy,
                        onApprove = onApprovePayment,
                        onReject = onRejectPayment
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminTabPill(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) GoldPrimary else CardSurface,
            contentColor = if (selected) GoldDarkInk else TextPrimary
        ),
        border = BorderStroke(1.dp, if (selected) GoldPrimary else BorderGold),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
        modifier = modifier
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
fun LoadingCard() {
    StoreCard {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = GoldPrimary)
        }
    }
}

@Composable
fun ErrorCard(message: String) {
    StoreCard {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = DangerCoral
        )
    }
}
