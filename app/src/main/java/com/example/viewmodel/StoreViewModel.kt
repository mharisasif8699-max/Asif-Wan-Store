package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminTab
import com.example.data.Customer
import com.example.data.CustomerTransaction
import com.example.data.PaymentProof
import com.example.data.PortalSession
import com.example.data.RateItem
import com.example.data.StoreConstants
import com.example.data.StoreRepository
import com.example.data.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class StoreViewModel(
    private val repository: StoreRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _portalSession = MutableStateFlow<PortalSession>(PortalSession.RoleSelect)
    val portalSession: StateFlow<PortalSession> = _portalSession.asStateFlow()

    private val _adminTab = MutableStateFlow(AdminTab.KHATA)
    val adminTab: StateFlow<AdminTab> = _adminTab.asStateFlow()

    private val _selectedHistoryCustomerId = MutableStateFlow<String?>(null)
    val selectedHistoryCustomerId: StateFlow<String?> = _selectedHistoryCustomerId.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    val customersState: StateFlow<UiState<List<Customer>>> = repository.observeCustomers(currentUserId)
        .map<List<Customer>, UiState<List<Customer>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing customers", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "گاہکوں کا کھاتہ لوڈ نہ ہو سکا۔"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val ratesState: StateFlow<UiState<List<RateItem>>> = repository.observeRates(currentUserId)
        .map<List<RateItem>, UiState<List<RateItem>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing rates", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "ریٹ لسٹ لوڈ نہ ہو سکی۔"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val paymentsState: StateFlow<UiState<List<PaymentProof>>> = repository.observePayments(currentUserId)
        .map<List<PaymentProof>, UiState<List<PaymentProof>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing payments", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "ادائیگیوں کا ریکارڈ لوڈ نہ ہو سکا۔"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val activeTxCustomerId: StateFlow<String?> = _portalSession
        .flatMapLatest { session ->
            when (session) {
                is PortalSession.CustomerView -> flowOf(session.customerId)
                is PortalSession.Admin -> _selectedHistoryCustomerId
                PortalSession.RoleSelect -> flowOf(null)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val activeTransactionsState: StateFlow<UiState<List<CustomerTransaction>>> = activeTxCustomerId
        .flatMapLatest { customerId ->
            if (customerId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeCustomerTransactions(currentUserId, customerId)
                    .map<List<CustomerTransaction>, UiState<List<CustomerTransaction>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing transactions", rootError)
                        emit(UiState.Error(rootError.localizedMessage ?: "لین دین کی تفصیل لوڈ نہ ہو سکی۔"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    fun adminLogin(password: String) {
        if (password.trim() == StoreConstants.ADMIN_CODE) {
            _portalSession.value = PortalSession.Admin
        } else {
            emitMessage("غلط ایڈمن پاسورڈ!")
        }
    }

    fun customerLogin(code: String) {
        val clean = code.trim()
        if (clean.isEmpty()) {
            emitMessage("براہ کرم اپنا داخلہ کوڈ درج کریں۔")
            return
        }
        val list = (customersState.value as? UiState.Success)?.data ?: emptyList()
        val found = list.firstOrNull { it.code.trim() == clean }
        if (found == null) {
            emitMessage("یہ کھاتہ نہیں ملا۔ دکاندار سے اپنا کوڈ کنفرم کریں۔")
            return
        }
        _portalSession.value = PortalSession.CustomerView(customerId = found.id, code = found.code)
    }

    fun logoutPortal() {
        _portalSession.value = PortalSession.RoleSelect
        _selectedHistoryCustomerId.value = null
    }

    fun switchAdminTab(tab: AdminTab) {
        _adminTab.value = tab
    }

    fun openCustomerHistory(customerId: String) {
        _selectedHistoryCustomerId.value = customerId
    }

    fun closeCustomerHistory() {
        _selectedHistoryCustomerId.value = null
    }

    fun saveAdminEntry(
        codeInput: String,
        name: String,
        phone: String,
        place: String,
        item: String,
        amountText: String,
        type: String,
        onSuccess: (generatedCode: String) -> Unit
    ) {
        val amount = amountText.trim().toLongOrNull()
        if (name.trim().isEmpty()) {
            emitMessage("گاہک کا نام لازمی لکھیں۔")
            return
        }
        if (amount == null || amount <= 0L) {
            emitMessage("درست رقم درج کریں۔")
            return
        }
        val existingCustomers = (customersState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveAdminEntry(
                userId = currentUserId,
                codeInput = codeInput,
                name = name,
                phone = phone,
                place = place,
                item = item,
                amount = amount,
                type = type,
                existingCustomers = existingCustomers
            )
            _isBusy.value = false
            result.onSuccess { code ->
                emitMessage("ریکارڈ محفوظ ہو گیا (کوڈ: $code)")
                onSuccess(code)
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "محفوظ کرنے میں خرابی آئی۔")
            }
        }
    }

    fun quickTransaction(
        customer: Customer,
        type: String,
        item: String,
        amountText: String,
        onSuccess: () -> Unit
    ) {
        val amount = amountText.trim().toLongOrNull()
        if (amount == null || amount <= 0L) {
            emitMessage("درست رقم درج کریں۔")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.quickTransaction(currentUserId, customer, type, item, amount)
            _isBusy.value = false
            result.onSuccess {
                emitMessage("لین دین اپڈیٹ ہو گیا۔")
                onSuccess()
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "اپڈیٹ میں خرابی آئی۔")
            }
        }
    }

    fun deleteCustomer(customerId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteCustomer(currentUserId, customerId)
            _isBusy.value = false
            result.onSuccess {
                if (_selectedHistoryCustomerId.value == customerId) {
                    _selectedHistoryCustomerId.value = null
                }
                emitMessage("گاہک کا ریکارڈ حذف کر دیا گیا۔")
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "حذف کرنے میں خرابی آئی۔")
            }
        }
    }

    fun saveRateItem(
        name: String,
        unit: String,
        buyText: String,
        sellText: String,
        onSuccess: () -> Unit
    ) {
        val buy = buyText.trim().toLongOrNull()
        val sell = sellText.trim().toLongOrNull()
        if (name.trim().isEmpty()) {
            emitMessage("چیز کا نام لازمی لکھیں۔")
            return
        }
        if (buy == null || buy < 0L || sell == null || sell < 0L) {
            emitMessage("درست خرید اور بیچ ریٹ درج کریں۔")
            return
        }
        val existingRates = (ratesState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveRateItem(currentUserId, name, unit, buy, sell, existingRates)
            _isBusy.value = false
            result.onSuccess {
                emitMessage("ریٹ محفوظ ہو گیا۔")
                onSuccess()
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "ریٹ محفوظ نہ ہو سکا۔")
            }
        }
    }

    fun updateRateItem(rateId: String, buyText: String, sellText: String, onSuccess: () -> Unit) {
        val buy = buyText.trim().toLongOrNull()
        val sell = sellText.trim().toLongOrNull()
        if (buy == null || buy < 0L || sell == null || sell < 0L) {
            emitMessage("درست ریٹ درج کریں۔")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateRateItem(currentUserId, rateId, buy, sell)
            _isBusy.value = false
            result.onSuccess {
                emitMessage("ریٹ اپڈیٹ ہو گیا۔")
                onSuccess()
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "ریٹ اپڈیٹ نہ ہو سکا۔")
            }
        }
    }

    fun deleteRateItem(rateId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteRateItem(currentUserId, rateId)
            _isBusy.value = false
            result.onSuccess {
                emitMessage("ریٹ حذف کر دیا گیا۔")
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "حذف کرنے میں خرابی آئی۔")
            }
        }
    }

    fun submitPaymentProof(
        customer: Customer,
        method: String,
        amountText: String,
        trxId: String,
        screenshotBase64: String,
        onSuccess: () -> Unit
    ) {
        val amount = amountText.trim().toLongOrNull()
        if (amount == null || amount <= 0L) {
            emitMessage("براہ کرم درست رقم درج کریں۔")
            return
        }
        if (screenshotBase64.isBlank()) {
            emitMessage("براہ کرم ادائیگی کا اسکرین شاٹ منتخب کریں۔")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitPaymentProof(
                userId = currentUserId,
                customer = customer,
                method = method,
                amount = amount,
                trxId = trxId,
                screenshotBase64 = screenshotBase64
            )
            _isBusy.value = false
            result.onSuccess {
                emitMessage("آپ کی ادائیگی اور اسکرین شاٹ محفوظ ہو گیا ہے۔")
                onSuccess()
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "ادائیگی بھیجنے میں خرابی آئی۔")
            }
        }
    }

    fun approvePayment(payment: PaymentProof) {
        val customers = (customersState.value as? UiState.Success)?.data ?: emptyList()
        val matched = customers.firstOrNull {
            it.id == payment.customerId || it.code == payment.customerCode
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.approvePayment(currentUserId, payment, matched)
            _isBusy.value = false
            result.onSuccess {
                emitMessage("ادائیگی منظور کر کے کھاتہ اپڈیٹ کر دیا گیا۔")
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "منظوری میں خرابی آئی۔")
            }
        }
    }

    fun rejectPayment(paymentId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.rejectPayment(currentUserId, paymentId)
            _isBusy.value = false
            result.onSuccess {
                emitMessage("ادائیگی رد کر دی گئی۔")
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "کارروائی میں خرابی آئی۔")
            }
        }
    }

    fun importBackupJson(jsonString: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.importBackupJson(currentUserId, jsonString)
            _isBusy.value = false
            result.onSuccess { summary ->
                emitMessage("بیک اپ لوڈ ہو گیا: ${summary.customersImported} گاہک، ${summary.ratesImported} ریٹ اشیاء")
            }.onFailure {
                emitMessage("بیک اپ فائل پڑھنے میں مسئلہ آیا۔")
            }
        }
    }

    fun buildCsvContent(): String {
        val customers = (customersState.value as? UiState.Success)?.data ?: emptyList()
        return repository.buildCsvExport(customers)
    }

    fun buildBackupJsonContent(): String {
        val customers = (customersState.value as? UiState.Success)?.data ?: emptyList()
        val rates = (ratesState.value as? UiState.Success)?.data ?: emptyList()
        val payments = (paymentsState.value as? UiState.Success)?.data ?: emptyList()
        return repository.buildJsonBackup(customers, rates, payments)
    }

    fun notifyMessage(message: String) {
        emitMessage(message)
    }

    private fun emitMessage(msg: String) {
        _snackbarEvents.tryEmit(msg)
    }

    private companion object {
        const val TAG = "StoreVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
