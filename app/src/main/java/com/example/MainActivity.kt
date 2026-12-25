package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.auth.signOutFromGoogle
import com.example.data.PortalSession
import com.example.data.StoreConstants
import com.example.data.StoreRepository
import com.example.data.UiState
import com.example.ui.AdminDashboardScreen
import com.example.ui.CustomerDashboardScreen
import com.example.ui.PortalLoginScreen
import com.example.ui.StoreHeaderBanner
import com.example.ui.dialPhoneNumber
import com.example.ui.theme.AsifWanStoreTheme
import com.example.ui.theme.BgDeep
import com.example.ui.theme.BgPrimary
import com.example.viewmodel.StoreViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AsifWanStoreTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var refreshTick by remember { mutableStateOf(0) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { refreshTick++ }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { refreshTick++ })
    } else {
        val uid = user.uid
        key(uid) {
            StoreWorkspaceScreen(currentUserId = uid)
        }
    }
}

@Composable
private fun StoreWorkspaceScreen(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: StoreViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StoreViewModel(StoreRepository(db), currentUserId)
            }
        }
    )

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val portalSession by viewModel.portalSession.collectAsStateWithLifecycle()
    val adminTab by viewModel.adminTab.collectAsStateWithLifecycle()
    val selectedHistoryId by viewModel.selectedHistoryCustomerId.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val customersState by viewModel.customersState.collectAsStateWithLifecycle()
    val ratesState by viewModel.ratesState.collectAsStateWithLifecycle()
    val paymentsState by viewModel.paymentsState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.activeTransactionsState.collectAsStateWithLifecycle()

    val badgeText = when (portalSession) {
        PortalSession.RoleSelect -> stringResource(R.string.badge_login_required)
        PortalSession.Admin -> stringResource(R.string.badge_admin_panel)
        is PortalSession.CustomerView -> stringResource(R.string.badge_customer_panel)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = BgPrimary
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(BgDeep, BgPrimary)))
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                StoreHeaderBanner(
                    badgeText = badgeText,
                    showPortalLogout = portalSession != PortalSession.RoleSelect,
                    onPortalLogout = { viewModel.logoutPortal() },
                    onGoogleSignOut = {
                        signOutFromGoogle(credentialManager, scope)
                    },
                    onCallShop = {
                        dialPhoneNumber(context, StoreConstants.SHOP_PHONE)
                    }
                )

                when (val session = portalSession) {
                    PortalSession.RoleSelect -> {
                        PortalLoginScreen(
                            onAdminLogin = { viewModel.adminLogin(it) },
                            onCustomerLogin = { viewModel.customerLogin(it) }
                        )
                    }
                    PortalSession.Admin -> {
                        AdminDashboardScreen(
                            customersState = customersState,
                            ratesState = ratesState,
                            paymentsState = paymentsState,
                            activeTab = adminTab,
                            isBusy = isBusy,
                            selectedHistoryCustomerId = selectedHistoryId,
                            transactionsState = transactionsState,
                            onSwitchTab = { viewModel.switchAdminTab(it) },
                            onSaveEntry = { code, name, phone, place, item, amt, type, reset ->
                                viewModel.saveAdminEntry(code, name, phone, place, item, amt, type) {
                                    reset()
                                }
                            },
                            onQuickTx = { customer, type, item, amt, done ->
                                viewModel.quickTransaction(customer, type, item, amt, done)
                            },
                            onOpenHistory = { viewModel.openCustomerHistory(it) },
                            onCloseHistory = { viewModel.closeCustomerHistory() },
                            onDeleteCustomer = { viewModel.deleteCustomer(it) },
                            onSaveRate = { name, unit, buy, sell, done ->
                                viewModel.saveRateItem(name, unit, buy, sell, done)
                            },
                            onUpdateRate = { id, buy, sell, done ->
                                viewModel.updateRateItem(id, buy, sell, done)
                            },
                            onDeleteRate = { viewModel.deleteRateItem(it) },
                            onApprovePayment = { viewModel.approvePayment(it) },
                            onRejectPayment = { viewModel.rejectPayment(it) },
                            onBuildCsv = { viewModel.buildCsvContent() },
                            onBuildBackupJson = { viewModel.buildBackupJsonContent() },
                            onImportBackupJson = { viewModel.importBackupJson(it) },
                            onNotify = { viewModel.notifyMessage(it) },
                            onPortalLogout = { viewModel.logoutPortal() }
                        )
                    }
                    is PortalSession.CustomerView -> {
                        val customers = (customersState as? UiState.Success)?.data ?: emptyList()
                        val customer = remember(customers, session) {
                            customers.firstOrNull {
                                it.id == session.customerId || it.code == session.code
                            }
                        }
                        val payments = (paymentsState as? UiState.Success)?.data ?: emptyList()
                        CustomerDashboardScreen(
                            customer = customer,
                            transactionsState = transactionsState,
                            payments = payments,
                            isBusy = isBusy,
                            onSubmitPayment = { cust, method, amt, trx, shot, done ->
                                viewModel.submitPaymentProof(cust, method, amt, trx, shot, done)
                            },
                            onNotify = { viewModel.notifyMessage(it) },
                            onPortalLogout = { viewModel.logoutPortal() }
                        )
                    }
                }
            }
        }
    }
}
