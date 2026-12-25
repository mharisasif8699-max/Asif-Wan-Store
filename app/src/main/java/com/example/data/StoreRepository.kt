package com.example.data

import android.content.Context
import com.example.R
import com.example.util.ImageAndFormatUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

data class BackupImportSummary(
    val customersImported: Int,
    val ratesImported: Int
)

class StoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("گوگل اکاؤنٹ سے سائن ان ہونا ضروری ہے۔")
        check(uid == expectedUserId) { "اکاؤنٹ تبدیل ہو گیا ہے، براہ کرم دوبارہ کوشش کریں۔" }
        return uid
    }

    private fun userRoot(userId: String) = db.collection("users").document(userId)

    fun observeCustomers(userId: String): Flow<List<Customer>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/customers"
        emitAll(
            userRoot(uid).collection("customers")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Customer::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCustomerTransactions(userId: String, customerId: String): Flow<List<CustomerTransaction>> = flow {
        val uid = requireUserId(userId)
        require(customerId.isNotBlank()) { "Customer ID cannot be blank" }
        val path = "users/$uid/customers/$customerId/transactions"
        emitAll(
            userRoot(uid).collection("customers").document(customerId)
                .collection("transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomerTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRates(userId: String): Flow<List<RateItem>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/rates"
        emitAll(
            userRoot(uid).collection("rates")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RateItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePayments(userId: String): Flow<List<PaymentProof>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/payments"
        emitAll(
            userRoot(uid).collection("payments")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PaymentProof::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveAdminEntry(
        userId: String,
        codeInput: String,
        name: String,
        phone: String,
        place: String,
        item: String,
        amount: Long,
        type: String,
        existingCustomers: List<Customer>
    ): Result<String> {
        var docPath = "users/$userId/customers"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim().take(100)
            require(cleanName.isNotEmpty()) { "گاہک کا نام لازمی لکھیں۔" }
            require(amount > 0L) { "درست رقم درج کریں۔" }
            require(type == "udhar" || type == "vasooli") { "لین دین کی قسم درست نہیں۔" }

            val cleanCodeInput = codeInput.trim().take(32)
            val cleanPhone = phone.trim().ifEmpty { "—" }.take(32)
            val cleanPlace = place.trim().ifEmpty { "—" }.take(150)
            val cleanItem = item.trim().ifEmpty {
                if (type == "udhar") "ادھار خریداری" else "رقم وصولی"
            }.take(200)
            val dateLabel = ImageAndFormatUtils.currentDateLabel()

            val existing = if (cleanCodeInput.isNotEmpty()) {
                existingCustomers.firstOrNull { it.code.trim() == cleanCodeInput }
            } else {
                null
            }

            val batch = db.batch()
            val customersCol = userRoot(uid).collection("customers")
            val finalCode: String

            if (existing == null) {
                finalCode = if (cleanCodeInput.isNotEmpty()) cleanCodeInput else generateCustomerCode(existingCustomers)
                val custRef = customersCol.document()
                docPath = custRef.path
                val initialGiven = if (type == "udhar") amount else 0L
                val initialReceived = if (type == "vasooli") amount else 0L
                val custPayload = mapOf(
                    "userId" to uid,
                    "code" to finalCode,
                    "name" to cleanName,
                    "phone" to cleanPhone,
                    "place" to cleanPlace,
                    "given" to initialGiven,
                    "received" to initialReceived,
                    "lastItem" to cleanItem,
                    "lastTxDate" to dateLabel,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(custRef, custPayload)

                val txRef = custRef.collection("transactions").document()
                val txPayload = mapOf(
                    "userId" to uid,
                    "customerId" to custRef.id,
                    "type" to type,
                    "item" to cleanItem,
                    "amount" to amount,
                    "dateLabel" to dateLabel,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                batch.set(txRef, txPayload)
            } else {
                finalCode = existing.code
                val custRef = customersCol.document(existing.id)
                docPath = custRef.path
                val newGiven = if (type == "udhar") existing.given + amount else existing.given
                val newReceived = if (type == "vasooli") existing.received + amount else existing.received
                val updatePayload = mapOf(
                    "name" to cleanName,
                    "phone" to if (cleanPhone != "—") cleanPhone else existing.phone,
                    "place" to if (cleanPlace != "—") cleanPlace else existing.place,
                    "given" to newGiven,
                    "received" to newReceived,
                    "lastItem" to cleanItem,
                    "lastTxDate" to dateLabel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.update(custRef, updatePayload)

                val txRef = custRef.collection("transactions").document()
                val txPayload = mapOf(
                    "userId" to uid,
                    "customerId" to existing.id,
                    "type" to type,
                    "item" to cleanItem,
                    "amount" to amount,
                    "dateLabel" to dateLabel,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                batch.set(txRef, txPayload)
            }

            batch.commit().await()
            Result.success(finalCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun quickTransaction(
        userId: String,
        customer: Customer,
        type: String,
        item: String,
        amount: Long
    ): Result<Unit> {
        var docPath = "users/$userId/customers/${customer.id}"
        return try {
            val uid = requireUserId(userId)
            require(customer.id.isNotBlank()) { "Customer ID is missing" }
            require(amount > 0L) { "درست رقم درج کریں۔" }
            require(type == "udhar" || type == "vasooli") { "لین دین کی قسم درست نہیں۔" }

            val cleanItem = item.trim().ifEmpty {
                if (type == "udhar") "ادھار سامان" else "نقد وصولی"
            }.take(200)
            val dateLabel = ImageAndFormatUtils.currentDateLabel()

            val custRef = userRoot(uid).collection("customers").document(customer.id)
            docPath = custRef.path
            val batch = db.batch()
            val newGiven = if (type == "udhar") customer.given + amount else customer.given
            val newReceived = if (type == "vasooli") customer.received + amount else customer.received

            batch.update(
                custRef,
                mapOf(
                    "given" to newGiven,
                    "received" to newReceived,
                    "lastItem" to cleanItem,
                    "lastTxDate" to dateLabel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val txRef = custRef.collection("transactions").document()
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "customerId" to customer.id,
                    "type" to type,
                    "item" to cleanItem,
                    "amount" to amount,
                    "dateLabel" to dateLabel,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomer(userId: String, customerId: String): Result<Unit> {
        var docPath = "users/$userId/customers/$customerId"
        return try {
            val uid = requireUserId(userId)
            require(customerId.isNotBlank()) { "Customer ID is blank" }
            val custRef = userRoot(uid).collection("customers").document(customerId)
            docPath = custRef.path

            val txSnap = custRef.collection("transactions").get().await()
            val chunks = txSnap.documents.chunked(400)
            for (chunk in chunks) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            custRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveRateItem(
        userId: String,
        name: String,
        unit: String,
        buy: Long,
        sell: Long,
        existingRates: List<RateItem>
    ): Result<Unit> {
        var docPath = "users/$userId/rates"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim().take(120)
            require(cleanName.isNotEmpty()) { "چیز کا نام لازمی لکھیں۔" }
            require(buy >= 0L && sell >= 0L) { "درست خرید اور بیچ ریٹ درج کریں۔" }

            val cleanUnit = unit.trim().ifEmpty { "فی عدد" }.take(60)
            val dateLabel = ImageAndFormatUtils.currentDateLabel()
            val existing = existingRates.firstOrNull {
                it.name.trim().equals(cleanName, ignoreCase = true)
            }

            if (existing != null) {
                val ref = userRoot(uid).collection("rates").document(existing.id)
                docPath = ref.path
                ref.update(
                    mapOf(
                        "name" to cleanName,
                        "unit" to cleanUnit,
                        "buy" to buy,
                        "sell" to sell,
                        "updatedAtLabel" to dateLabel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val ref = userRoot(uid).collection("rates").document()
                docPath = ref.path
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "name" to cleanName,
                        "unit" to cleanUnit,
                        "buy" to buy,
                        "sell" to sell,
                        "updatedAtLabel" to dateLabel,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateRateItem(
        userId: String,
        rateId: String,
        buy: Long,
        sell: Long
    ): Result<Unit> {
        var docPath = "users/$userId/rates/$rateId"
        return try {
            val uid = requireUserId(userId)
            require(rateId.isNotBlank()) { "Rate ID is blank" }
            require(buy >= 0L && sell >= 0L) { "درست ریٹ درج کریں۔" }
            val ref = userRoot(uid).collection("rates").document(rateId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "buy" to buy,
                    "sell" to sell,
                    "updatedAtLabel" to ImageAndFormatUtils.currentDateLabel(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRateItem(userId: String, rateId: String): Result<Unit> {
        var docPath = "users/$userId/rates/$rateId"
        return try {
            val uid = requireUserId(userId)
            require(rateId.isNotBlank()) { "Rate ID is blank" }
            val ref = userRoot(uid).collection("rates").document(rateId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitPaymentProof(
        userId: String,
        customer: Customer,
        method: String,
        amount: Long,
        trxId: String,
        screenshotBase64: String
    ): Result<Unit> {
        var docPath = "users/$userId/payments"
        return try {
            val uid = requireUserId(userId)
            require(customer.id.isNotBlank()) { "گاہک کا ریکارڈ نہیں ملا۔" }
            require(method == "JazzCash" || method == "Easypaisa") { "ادائیگی کا ذریعہ درست نہیں۔" }
            require(amount > 0L) { "براہ کرم درست رقم درج کریں۔" }
            require(screenshotBase64.isNotBlank() && screenshotBase64.length <= 700_000) {
                "براہ کرم مناسب سائز کا اسکرین شاٹ منتخب کریں۔"
            }

            val ref = userRoot(uid).collection("payments").document()
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "customerId" to customer.id,
                "customerCode" to customer.code.take(32),
                "customerName" to customer.name.take(100),
                "customerPlace" to customer.place.take(150),
                "method" to method,
                "amount" to amount,
                "trxId" to trxId.trim().ifEmpty { "—" }.take(80),
                "screenshotBase64" to screenshotBase64,
                "status" to "pending",
                "dateLabel" to ImageAndFormatUtils.currentDateLabel(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun approvePayment(
        userId: String,
        payment: PaymentProof,
        customer: Customer?
    ): Result<Unit> {
        var docPath = "users/$userId/payments/${payment.id}"
        return try {
            val uid = requireUserId(userId)
            require(payment.id.isNotBlank() && payment.status == "pending") {
                "یہ ادائیگی پہلے ہی چیک ہو چکی ہے۔"
            }
            val payRef = userRoot(uid).collection("payments").document(payment.id)
            docPath = payRef.path
            val batch = db.batch()
            val dateLabel = ImageAndFormatUtils.currentDateLabel()

            batch.update(
                payRef,
                mapOf(
                    "status" to "approved",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (customer != null && customer.id.isNotBlank()) {
                val custRef = userRoot(uid).collection("customers").document(customer.id)
                val itemLabel = "آن لائن ادائیگی (${payment.method})"
                batch.update(
                    custRef,
                    mapOf(
                        "received" to customer.received + payment.amount,
                        "lastItem" to itemLabel,
                        "lastTxDate" to dateLabel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val txRef = custRef.collection("transactions").document()
                batch.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "customerId" to customer.id,
                        "type" to "vasooli",
                        "item" to itemLabel,
                        "amount" to payment.amount,
                        "dateLabel" to dateLabel,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun rejectPayment(userId: String, paymentId: String): Result<Unit> {
        var docPath = "users/$userId/payments/$paymentId"
        return try {
            val uid = requireUserId(userId)
            require(paymentId.isNotBlank()) { "Payment ID is blank" }
            val payRef = userRoot(uid).collection("payments").document(paymentId)
            docPath = payRef.path
            payRef.update(
                mapOf(
                    "status" to "rejected",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun importBackupJson(userId: String, jsonString: String): Result<BackupImportSummary> {
        var docPath = "users/$userId/customers"
        return try {
            val uid = requireUserId(userId)
            val root = JSONObject(jsonString)
            val customersArr = root.optJSONArray("customers") ?: JSONArray()
            val ratesArr = root.optJSONArray("rates") ?: JSONArray()

            var importedCustCount = 0
            var importedRateCount = 0

            val customersCol = userRoot(uid).collection("customers")
            for (i in 0 until customersArr.length()) {
                val obj = customersArr.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim().take(100)
                if (name.isEmpty()) continue
                val code = obj.optString("code", "").trim().ifEmpty { generateCustomerCode(emptyList()) }.take(32)
                val phone = obj.optString("phone", "—").trim().ifEmpty { "—" }.take(32)
                val place = obj.optString("place", "—").trim().ifEmpty { "—" }.take(150)
                val given = obj.optLong("given", 0L).coerceAtLeast(0L)
                val received = obj.optLong("received", 0L).coerceAtLeast(0L)
                val txsArr = obj.optJSONArray("transactions") ?: JSONArray()
                val firstTx = if (txsArr.length() > 0) txsArr.optJSONObject(0) else null
                val lastItem = firstTx?.optString("item", "")?.take(200)
                    ?: obj.optString("lastItem", "").take(200)
                val lastTxDate = firstTx?.optString("date", "")?.take(40)
                    ?: obj.optString("lastTxDate", "").take(40)

                val custRef = customersCol.document()
                docPath = custRef.path
                val batch = db.batch()
                val custPayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "code" to code,
                    "name" to name,
                    "phone" to phone,
                    "place" to place,
                    "given" to given,
                    "received" to received,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (lastItem.isNotEmpty()) custPayload["lastItem"] = lastItem
                if (lastTxDate.isNotEmpty()) custPayload["lastTxDate"] = lastTxDate
                batch.set(custRef, custPayload)

                val txLimit = minOf(txsArr.length(), 100)
                for (j in 0 until txLimit) {
                    val txObj = txsArr.optJSONObject(j) ?: continue
                    val txAmount = txObj.optLong("amount", 0L)
                    if (txAmount <= 0L) continue
                    val txType = txObj.optString("type", "udhar").let {
                        if (it == "vasooli") "vasooli" else "udhar"
                    }
                    val txItem = txObj.optString("item", "لین دین").trim().ifEmpty { "لین دین" }.take(200)
                    val txDate = txObj.optString("date", "").ifEmpty {
                        txObj.optString("dateLabel", ImageAndFormatUtils.currentDateLabel())
                    }.take(40)
                    val txRef = custRef.collection("transactions").document()
                    batch.set(
                        txRef,
                        mapOf(
                            "userId" to uid,
                            "customerId" to custRef.id,
                            "type" to txType,
                            "item" to txItem,
                            "amount" to txAmount,
                            "dateLabel" to txDate,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
                importedCustCount++
            }

            val ratesCol = userRoot(uid).collection("rates")
            val rateBatch = db.batch()
            var hasRates = false
            for (i in 0 until ratesArr.length()) {
                val obj = ratesArr.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim().take(120)
                if (name.isEmpty()) continue
                val unit = obj.optString("unit", "فی عدد").trim().ifEmpty { "فی عدد" }.take(60)
                val buy = obj.optLong("buy", 0L).coerceAtLeast(0L)
                val sell = obj.optLong("sell", 0L).coerceAtLeast(0L)
                val updatedLabel = obj.optString("updatedAt", "").ifEmpty {
                    obj.optString("updatedAtLabel", ImageAndFormatUtils.currentDateLabel())
                }.take(40)

                val rateRef = ratesCol.document()
                docPath = rateRef.path
                rateBatch.set(
                    rateRef,
                    mapOf(
                        "userId" to uid,
                        "name" to name,
                        "unit" to unit,
                        "buy" to buy,
                        "sell" to sell,
                        "updatedAtLabel" to updatedLabel,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                hasRates = true
                importedRateCount++
            }
            if (hasRates) rateBatch.commit().await()

            Result.success(BackupImportSummary(importedCustCount, importedRateCount))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun buildCsvExport(customers: List<Customer>): String {
        val sb = StringBuilder()
        sb.append("\uFEFF")
        sb.append("Code,Name,Phone,Place,Given,Received,Due,Last Item\n")
        for (c in customers) {
            fun esc(s: String) = "\"${s.replace("\"", "\"\"")}\""
            sb.append(esc(c.code)).append(',')
            sb.append(esc(c.name)).append(',')
            sb.append(esc(c.phone)).append(',')
            sb.append(esc(c.place)).append(',')
            sb.append(c.given).append(',')
            sb.append(c.received).append(',')
            sb.append(c.due).append(',')
            sb.append(esc(c.lastItem)).append('\n')
        }
        return sb.toString()
    }

    fun buildJsonBackup(
        customers: List<Customer>,
        rates: List<RateItem>,
        payments: List<PaymentProof>
    ): String {
        val root = JSONObject()
        root.put("shop", "${StoreConstants.SHOP_NAME} — ${StoreConstants.SHOP_PLACE}")

        val custArr = JSONArray()
        customers.forEach { c ->
            custArr.put(JSONObject().apply {
                put("code", c.code)
                put("name", c.name)
                put("phone", c.phone)
                put("place", c.place)
                put("given", c.given)
                put("received", c.received)
                put("lastItem", c.lastItem)
                put("lastTxDate", c.lastTxDate)
            })
        }
        root.put("customers", custArr)

        val rateArr = JSONArray()
        rates.forEach { r ->
            rateArr.put(JSONObject().apply {
                put("name", r.name)
                put("unit", r.unit)
                put("buy", r.buy)
                put("sell", r.sell)
                put("updatedAtLabel", r.updatedAtLabel)
            })
        }
        root.put("rates", rateArr)

        val payArr = JSONArray()
        payments.forEach { p ->
            payArr.put(JSONObject().apply {
                put("customerCode", p.customerCode)
                put("customerName", p.customerName)
                put("customerPlace", p.customerPlace)
                put("method", p.method)
                put("amount", p.amount)
                put("trxId", p.trxId)
                put("status", p.status)
                put("dateLabel", p.dateLabel)
            })
        }
        root.put("payments", payArr)

        return root.toString(2)
    }

    private fun generateCustomerCode(existing: List<Customer>): String {
        val existingCodes = existing.map { it.code }.toSet()
        repeat(20) {
            val candidate = Random.nextInt(100000, 999999).toString()
            if (candidate !in existingCodes) return candidate
        }
        return (100000 + (System.currentTimeMillis() % 899999)).toString()
    }
}
