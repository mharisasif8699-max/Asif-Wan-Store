package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val code: String = "",
    val name: String = "",
    val phone: String = "—",
    val place: String = "—",
    val given: Long = 0L,
    val received: Long = 0L,
    val lastItem: String = "",
    val lastTxDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val due: Long
        get() = given - received
}

@Keep
@IgnoreExtraProperties
data class CustomerTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerId: String = "",
    val type: String = "udhar",
    val item: String = "",
    val amount: Long = 0L,
    val dateLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RateItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val unit: String = "فی عدد",
    val buy: Long = 0L,
    val sell: Long = 0L,
    val updatedAtLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val profit: Long
        get() = sell - buy
}

@Keep
@IgnoreExtraProperties
data class PaymentProof(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerId: String = "",
    val customerCode: String = "",
    val customerName: String = "",
    val customerPlace: String = "",
    val method: String = "JazzCash",
    val amount: Long = 0L,
    val trxId: String = "—",
    val screenshotBase64: String = "",
    val status: String = "pending",
    val dateLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class WalletAccount(
    val id: String,
    val labelUrdu: String,
    val title: String,
    val number: String
)

object StoreConstants {
    const val ADMIN_CODE = "admin1234"
    const val SHOP_NAME = "آصف وان سٹور"
    const val SHOP_OWNER = "محمد حارث آصف"
    const val SHOP_PLACE = "مین بازار پھلروان"
    const val SHOP_PHONE = "03077010060"

    val PAYMENT_ACCOUNTS = listOf(
        WalletAccount(
            id = "JazzCash",
            labelUrdu = "جاز کیش (JazzCash)",
            title = "محمد آصف شہزاد",
            number = "03077010060"
        ),
        WalletAccount(
            id = "Easypaisa",
            labelUrdu = "ایزی پیسہ (Easypaisa)",
            title = "محمد آصف شہزاد",
            number = "03077010060"
        )
    )
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface PortalSession {
    data object RoleSelect : PortalSession
    data object Admin : PortalSession
    data class CustomerView(val customerId: String, val code: String) : PortalSession
}

enum class AdminTab {
    KHATA,
    RATES,
    PAYMENTS
}
