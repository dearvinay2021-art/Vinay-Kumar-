package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class BankStatus {
    NONE, PENDING, VERIFIED, REJECTED;

    companion object {
        fun safeParse(raw: String?): BankStatus =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class DrawStatus {
    OPEN, COMPLETED;

    companion object {
        fun safeParse(raw: String?): DrawStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class TicketStatus {
    ACTIVE, WON, CLOSED;

    companion object {
        fun safeParse(raw: String?): TicketStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class TxType {
    DEPOSIT, WITHDRAW, PRIZE, TICKET;

    companion object {
        fun safeParse(raw: String?): TxType =
            entries.firstOrNull { it.name == raw } ?: DEPOSIT
    }
}

enum class TxStatus {
    PENDING, APPROVED, REJECTED;

    companion object {
        fun safeParse(raw: String?): TxStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class NotifCategory {
    RESULT, PAYMENT, BANK, TICKET;

    companion object {
        fun safeParse(raw: String?): NotifCategory =
            entries.firstOrNull { it.name == raw } ?: TICKET
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val primaryLotteryNumber: String = "",
    val walletBalance: Long = 0L,
    val bankStatus: String = "NONE",
    val bankAccountLast4: String = "",
    val language: String = "hi",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BankAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bankName: String = "",
    val accountHolderName: String = "",
    val accountNumber: String = "",
    val ifscCode: String = "",
    val accountMasked: String = "",
    val verificationStatus: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LotteryDraw(
    @DocumentId val id: String = "",
    val drawCode: String = "",
    val titleEn: String = "",
    val titleHi: String = "",
    val prizeAmount: Long = 0L,
    val ticketPrice: Long = 0L,
    val status: String = "OPEN",
    val totalTickets: Long = 0L,
    val winnerUserId: String = "",
    val winnerName: String = "",
    val winnerTicketNumber: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LotteryTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ownerName: String = "",
    val drawId: String = "",
    val drawTitle: String = "",
    val ticketNumber: String = "",
    val pricePaid: Long = 0L,
    val status: String = "ACTIVE",
    val starterTicket: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DrawResult(
    @DocumentId val id: String = "",
    val drawId: String = "",
    val drawCode: String = "",
    val drawTitleEn: String = "",
    val drawTitleHi: String = "",
    val winnerUserId: String = "",
    val winnerName: String = "",
    val winnerTicketNumber: String = "",
    val prizeAmount: Long = 0L,
    val totalParticipants: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val txType: String = "DEPOSIT",
    val amount: Long = 0L,
    val status: String = "PENDING",
    val referenceNote: String = "",
    val bankLast4: String = "",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val titleEn: String = "",
    val titleHi: String = "",
    val bodyEn: String = "",
    val bodyHi: String = "",
    val category: String = "TICKET",
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AdminUserRecord(
    val profile: UserProfile,
    val bankAccount: BankAccount?
)
