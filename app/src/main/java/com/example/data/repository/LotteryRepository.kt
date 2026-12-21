package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AppNotification
import com.example.data.model.BankAccount
import com.example.data.model.DrawResult
import com.example.data.model.LotteryDraw
import com.example.data.model.LotteryTicket
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.data.remote.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.Locale

class LotteryRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val secureRandom = SecureRandom()

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun generateUniqueLotteryNumber(): String {
        val number = 100000 + secureRandom.nextInt(900000)
        return "VLS-$number"
    }

    fun maskAccountNumber(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        val last4 = if (digits.length >= 4) digits.takeLast(4) else digits
        return "•••• •••• $last4"
    }

    suspend fun checkIsAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        if (user.isEmailVerified && user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)) {
            return true
        }
        return try {
            val doc = db.collection("admins").document(user.uid).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    private fun <T> Flow<T>.logStreamError(uid: String, operation: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, operation, path)
            }
            throw error
        }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logStreamError(userId, OperationType.GET, path)
        )
    }

    fun observeBankAccount(userId: String): Flow<BankAccount?> = flow {
        val path = "users/$userId/private/bank"
        emitAll(
            db.collection("users").document(userId)
                .collection("private").document("bank")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(BankAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logStreamError(userId, OperationType.GET, path)
        )
    }

    fun observeDraws(userId: String): Flow<List<LotteryDraw>> = flow {
        val path = "draws"
        emitAll(
            db.collection("draws")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LotteryDraw::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logStreamError(userId, OperationType.LIST, path)
        )
    }

    fun observeMyTickets(userId: String): Flow<List<LotteryTicket>> = flow {
        val path = "tickets"
        emitAll(
            db.collection("tickets")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LotteryTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logStreamError(userId, OperationType.LIST, path)
        )
    }

    fun observeDrawResults(userId: String): Flow<List<DrawResult>> = flow {
        val path = "draw_results"
        emitAll(
            db.collection("draw_results")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DrawResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logStreamError(userId, OperationType.LIST, path)
        )
    }

    fun observeMyTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
        val path = "transactions"
        emitAll(
            db.collection("transactions")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logStreamError(userId, OperationType.LIST, path)
        )
    }

    fun observeMyNotifications(userId: String): Flow<List<AppNotification>> = flow {
        val path = "notifications"
        emitAll(
            db.collection("notifications")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logStreamError(userId, OperationType.LIST, path)
        )
    }

    // Admin streams
    fun observeAllUsers(adminUid: String): Flow<List<UserProfile>> = flow {
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logStreamError(adminUid, OperationType.LIST, "users")
        )
    }

    fun observeAllTickets(adminUid: String): Flow<List<LotteryTicket>> = flow {
        emitAll(
            db.collection("tickets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LotteryTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logStreamError(adminUid, OperationType.LIST, "tickets")
        )
    }

    fun observeAllTransactions(adminUid: String): Flow<List<WalletTransaction>> = flow {
        emitAll(
            db.collection("transactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logStreamError(adminUid, OperationType.LIST, "transactions")
        )
    }

    suspend fun fetchBankAccountForAdmin(targetUserId: String): BankAccount? {
        return try {
            val snap = db.collection("users").document(targetUserId)
                .collection("private").document("bank")
                .get().await()
            if (snap.exists()) {
                snap.toObject(BankAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/$targetUserId/private/bank")
            null
        }
    }

    suspend fun registerUser(
        fullName: String,
        phone: String,
        languageCode: String
    ): Result<String> {
        val cleanName = fullName.trim()
        val cleanPhone = phone.filter { it.isDigit() }
        var path = "users"
        return try {
            val uid = requireUserId()
            require(cleanName.length in 2..60) { "Name must be 2-60 characters" }
            require(cleanPhone.length in 10..15) { "Phone must be 10-15 digits" }

            val lotteryNumber = generateUniqueLotteryNumber()
            val email = auth.currentUser?.email?.take(120) ?: ""
            path = "users/$uid"

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "fullName" to cleanName,
                "phone" to cleanPhone,
                "primaryLotteryNumber" to lotteryNumber,
                "walletBalance" to 0L,
                "bankStatus" to "NONE",
                "language" to if (languageCode == "en") "en" else "hi",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (email.isNotBlank()) {
                payload["email"] = email
            }

            val batch = db.batch()
            val userRef = db.collection("users").document(uid)
            batch.set(userRef, payload)

            val notifRef = db.collection("notifications").document()
            batch.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "titleEn" to "Welcome to Vaaav Lucky Star!",
                    "titleHi" to "वाव लकी स्टार में आपका स्वागत है!",
                    "bodyEn" to "Your unique lottery number is $lotteryNumber. Add your bank account to enable withdrawals.",
                    "bodyHi" to "आपका यूनिक लॉटरी नंबर $lotteryNumber है। निकासी के लिए अपना बैंक खाता जोड़ें।",
                    "category" to "TICKET",
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(lotteryNumber)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(fullName: String, phone: String): Result<Unit> {
        val cleanName = fullName.trim()
        val cleanPhone = phone.filter { it.isDigit() }
        var path = "users"
        return try {
            val uid = requireUserId()
            require(cleanName.length in 2..60)
            require(cleanPhone.length in 10..15)
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "fullName" to cleanName,
                    "phone" to cleanPhone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLanguage(languageCode: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "language" to if (languageCode == "en") "en" else "hi",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBankAccount(
        bankName: String,
        accountHolderName: String,
        accountNumber: String,
        ifscCode: String
    ): Result<Unit> {
        val cleanBank = bankName.trim()
        val cleanHolder = accountHolderName.trim()
        val cleanNumber = accountNumber.filter { it.isDigit() }
        val cleanIfsc = ifscCode.trim().uppercase(Locale.ROOT).filter { it.isLetterOrDigit() }
        var path = "users"
        return try {
            val uid = requireUserId()
            require(cleanBank.length in 2..80) { "Bank name invalid" }
            require(cleanHolder.length in 2..80) { "Holder name invalid" }
            require(cleanNumber.length in 6..24) { "Account number must be 6-24 digits" }
            require(cleanIfsc.length in 6..15) { "IFSC must be 6-15 alphanumeric characters" }

            val masked = maskAccountNumber(cleanNumber)
            val last4 = cleanNumber.takeLast(4)
            path = "users/$uid/private/bank"
            val bankRef = db.collection("users").document(uid).collection("private").document("bank")
            val exists = bankRef.get().await().exists()

            val batch = db.batch()
            if (!exists) {
                batch.set(
                    bankRef,
                    mapOf(
                        "userId" to uid,
                        "bankName" to cleanBank,
                        "accountHolderName" to cleanHolder,
                        "accountNumber" to cleanNumber,
                        "ifscCode" to cleanIfsc,
                        "accountMasked" to masked,
                        "verificationStatus" to "PENDING",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    bankRef,
                    mapOf(
                        "bankName" to cleanBank,
                        "accountHolderName" to cleanHolder,
                        "accountNumber" to cleanNumber,
                        "ifscCode" to cleanIfsc,
                        "accountMasked" to masked,
                        "verificationStatus" to "PENDING",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val userRef = db.collection("users").document(uid)
            batch.update(
                userRef,
                mapOf(
                    "bankStatus" to "PENDING",
                    "bankAccountLast4" to last4,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun claimFreeStarterTicket(
        profile: UserProfile,
        draw: LotteryDraw,
        preferredTitle: String
    ): Result<String> {
        var path = "tickets"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("tickets").document()
            path = docRef.path
            val ticketNum = profile.primaryLotteryNumber.ifBlank { generateUniqueLotteryNumber() }
            val batch = db.batch()
            batch.set(
                docRef,
                mapOf(
                    "userId" to uid,
                    "ownerName" to profile.fullName.take(60),
                    "drawId" to draw.id,
                    "drawTitle" to preferredTitle.take(80),
                    "ticketNumber" to ticketNum,
                    "pricePaid" to 0L,
                    "status" to "ACTIVE",
                    "starterTicket" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val notifRef = db.collection("notifications").document()
            batch.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "titleEn" to "Entry Confirmed: $ticketNum",
                    "titleHi" to "एंट्री पक्की: $ticketNum",
                    "bodyEn" to "You joined ${draw.titleEn} with your free welcome ticket.",
                    "bodyHi" to "आप अपने स्वागत टिकट के साथ ${draw.titleHi} में शामिल हो गए हैं।",
                    "category" to "TICKET",
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(ticketNum)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitDepositRequest(
        profile: UserProfile,
        amount: Long,
        referenceNote: String
    ): Result<Unit> {
        var path = "transactions"
        return try {
            val uid = requireUserId()
            require(amount in 1..1_000_000) { "Amount out of range" }
            val docRef = db.collection("transactions").document()
            path = docRef.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "userName" to profile.fullName.take(60),
                "txType" to "DEPOSIT",
                "amount" to amount,
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanRef = referenceNote.trim().take(120)
            if (cleanRef.isNotBlank()) payload["referenceNote"] = cleanRef
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitWithdrawRequest(
        profile: UserProfile,
        amount: Long,
        bankLast4: String,
        note: String
    ): Result<Unit> {
        var path = "transactions"
        return try {
            val uid = requireUserId()
            require(amount in 1..1_000_000) { "Amount out of range" }
            require(amount <= profile.walletBalance) { "Insufficient balance" }
            require(profile.bankStatus == "VERIFIED") { "Bank not verified" }
            val docRef = db.collection("transactions").document()
            path = docRef.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "userName" to profile.fullName.take(60),
                "txType" to "WITHDRAW",
                "amount" to amount,
                "status" to "PENDING",
                "bankLast4" to bankLast4.take(4),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanNote = note.trim().take(120)
            if (cleanNote.isNotBlank()) payload["referenceNote"] = cleanNote
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitTicketPurchaseRequest(
        profile: UserProfile,
        draw: LotteryDraw
    ): Result<Unit> {
        var path = "transactions"
        return try {
            val uid = requireUserId()
            require(draw.ticketPrice > 0) { "Use free entry for free draws" }
            val docRef = db.collection("transactions").document()
            path = docRef.path
            val refText = "${draw.id}|${draw.titleEn}".take(120)
            val payload = mapOf(
                "userId" to uid,
                "userName" to profile.fullName.take(60),
                "txType" to "TICKET",
                "amount" to draw.ticketPrice,
                "status" to "PENDING",
                "referenceNote" to refText,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        val path = "notifications/$notifId"
        return try {
            requireUserId()
            db.collection("notifications").document(notifId).update(
                mapOf(
                    "readFlag" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(notifications: List<AppNotification>): Result<Unit> {
        return try {
            requireUserId()
            val unread = notifications.filter { !it.readFlag && it.id.isNotBlank() }
            if (unread.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            unread.take(400).forEach { n ->
                batch.update(
                    db.collection("notifications").document(n.id),
                    mapOf("readFlag" to true, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications")
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(notifId: String): Result<Unit> {
        val path = "notifications/$notifId"
        return try {
            requireUserId()
            db.collection("notifications").document(notifId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- ADMIN OPERATIONS ----

    suspend fun createDraw(
        titleEn: String,
        titleHi: String,
        prizeAmount: Long,
        ticketPrice: Long
    ): Result<String> {
        var path = "draws"
        return try {
            requireUserId()
            val cleanEn = titleEn.trim().take(80)
            val cleanHi = titleHi.trim().take(80)
            require(cleanEn.length >= 2 && cleanHi.length >= 2)
            require(prizeAmount in 1..100_000_000)
            require(ticketPrice in 0..100_000)

            val codeNum = 100 + secureRandom.nextInt(900)
            val drawCode = "VLS-$codeNum"
            val docRef = db.collection("draws").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "drawCode" to drawCode,
                    "titleEn" to cleanEn,
                    "titleHi" to cleanHi,
                    "prizeAmount" to prizeAmount,
                    "ticketPrice" to ticketPrice,
                    "status" to "OPEN",
                    "totalTickets" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(drawCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun verifyBankAccount(targetUserId: String, approve: Boolean): Result<Unit> {
        val status = if (approve) "VERIFIED" else "REJECTED"
        return try {
            requireUserId()
            val batch = db.batch()
            val bankRef = db.collection("users").document(targetUserId).collection("private").document("bank")
            batch.update(
                bankRef,
                mapOf(
                    "verificationStatus" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val userRef = db.collection("users").document(targetUserId)
            batch.update(
                userRef,
                mapOf(
                    "bankStatus" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val notifRef = db.collection("notifications").document()
            batch.set(
                notifRef,
                mapOf(
                    "userId" to targetUserId,
                    "titleEn" to if (approve) "Bank Account Verified" else "Bank Verification Rejected",
                    "titleHi" to if (approve) "बैंक खाता सत्यापित हुआ" else "बैंक सत्यापन अस्वीकृत हुआ",
                    "bodyEn" to if (approve) "You can now withdraw money to your verified bank account." else "Please review and resubmit your bank account details.",
                    "bodyHi" to if (approve) "अब आप अपने सत्यापित बैंक खाते में पैसे निकाल सकते हैं।" else "कृपया अपने बैंक विवरण जाँचकर दोबारा सेव करें।",
                    "category" to "BANK",
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUserId/private/bank")
            Result.failure(e)
        }
    }

    suspend fun processTransaction(
        tx: WalletTransaction,
        approve: Boolean,
        adminNote: String
    ): Result<Unit> {
        val newStatus = if (approve) "APPROVED" else "REJECTED"
        return try {
            requireUserId()
            val txRef = db.collection("transactions").document(tx.id)
            val userRef = db.collection("users").document(tx.userId)
            val notifRef = db.collection("notifications").document()
            val cleanNote = adminNote.trim().take(160)

            db.runTransaction { transaction ->
                val userSnap = transaction.get(userRef)
                val currentBalance = userSnap.getLong("walletBalance") ?: 0L
                val ownerName = userSnap.getString("fullName") ?: tx.userName

                val txUpdate = mutableMapOf<String, Any>(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanNote.isNotBlank()) txUpdate["adminNote"] = cleanNote
                transaction.update(txRef, txUpdate)

                if (approve) {
                    when (tx.txType) {
                        "DEPOSIT" -> {
                            transaction.update(
                                userRef,
                                mapOf(
                                    "walletBalance" to (currentBalance + tx.amount),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                        "WITHDRAW" -> {
                            val updatedBalance = (currentBalance - tx.amount)
                            if (updatedBalance < 0L) {
                                throw IllegalStateException("Insufficient balance for withdrawal approval")
                            }
                            transaction.update(
                                userRef,
                                mapOf(
                                    "walletBalance" to updatedBalance,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                        "TICKET" -> {
                            val updatedBalance = (currentBalance - tx.amount)
                            if (updatedBalance < 0L) {
                                throw IllegalStateException("Insufficient balance for ticket approval")
                            }
                            transaction.update(
                                userRef,
                                mapOf(
                                    "walletBalance" to updatedBalance,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                            val parts = tx.referenceNote.split("|", limit = 2)
                            val drawId = parts.getOrNull(0)?.takeIf { it.isNotBlank() } ?: "general"
                            val drawTitle = parts.getOrNull(1)?.takeIf { it.isNotBlank() } ?: "Lucky Star Draw"
                            val newTicketRef = db.collection("tickets").document()
                            val newTicketNumber = generateUniqueLotteryNumber()
                            transaction.set(
                                newTicketRef,
                                mapOf(
                                    "userId" to tx.userId,
                                    "ownerName" to ownerName.take(60),
                                    "drawId" to drawId,
                                    "drawTitle" to drawTitle.take(80),
                                    "ticketNumber" to newTicketNumber,
                                    "pricePaid" to tx.amount,
                                    "status" to "ACTIVE",
                                    "starterTicket" to false,
                                    "createdAt" to FieldValue.serverTimestamp(),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                }

                val titleEn = when {
                    approve && tx.txType == "DEPOSIT" -> "₹${tx.amount} Added to Wallet"
                    approve && tx.txType == "WITHDRAW" -> "₹${tx.amount} Withdrawal Approved"
                    approve && tx.txType == "TICKET" -> "Lottery Ticket Issued!"
                    else -> "${tx.txType} Request Rejected"
                }
                val titleHi = when {
                    approve && tx.txType == "DEPOSIT" -> "वॉलेट में ₹${tx.amount} जोड़े गए"
                    approve && tx.txType == "WITHDRAW" -> "₹${tx.amount} की निकासी स्वीकृत"
                    approve && tx.txType == "TICKET" -> "लॉटरी टिकट जारी हो गया!"
                    else -> "अनुरोध अस्वीकृत हुआ"
                }
                val bodyEn = if (approve) {
                    "Your ${tx.txType.lowercase()} request of ₹${tx.amount} is approved."
                } else {
                    "Your ${tx.txType.lowercase()} request of ₹${tx.amount} was rejected. ${cleanNote}".trim()
                }
                val bodyHi = if (approve) {
                    "आपका ₹${tx.amount} का अनुरोध सफलतापूर्वक स्वीकृत हो गया।"
                } else {
                    "आपका ₹${tx.amount} का अनुरोध अस्वीकृत कर दिया गया। ${cleanNote}".trim()
                }

                transaction.set(
                    notifRef,
                    mapOf(
                        "userId" to tx.userId,
                        "titleEn" to titleEn.take(80),
                        "titleHi" to titleHi.take(80),
                        "bodyEn" to bodyEn.take(240),
                        "bodyHi" to bodyHi.take(240),
                        "category" to if (tx.txType == "TICKET") "TICKET" else "PAYMENT",
                        "readFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "transactions/${tx.id}")
            Result.failure(e)
        }
    }

    suspend fun runFairLuckyDraw(
        draw: LotteryDraw,
        allTicketsForDraw: List<LotteryTicket>
    ): Result<LotteryTicket> {
        return try {
            requireUserId()
            val eligible = allTicketsForDraw.filter { it.status == "ACTIVE" && it.id.isNotBlank() }
            require(eligible.isNotEmpty()) { "At least 1 active ticket is required to run draw" }

            // Cryptographically fair random selection
            val winnerIndex = secureRandom.nextInt(eligible.size)
            val winningTicket = eligible[winnerIndex]

            val batch = db.batch()
            val resultRef = db.collection("draw_results").document()
            batch.set(
                resultRef,
                mapOf(
                    "drawId" to draw.id,
                    "drawCode" to draw.drawCode,
                    "drawTitleEn" to draw.titleEn.take(80),
                    "drawTitleHi" to draw.titleHi.take(80),
                    "winnerUserId" to winningTicket.userId,
                    "winnerName" to winningTicket.ownerName.take(60),
                    "winnerTicketNumber" to winningTicket.ticketNumber.take(24),
                    "prizeAmount" to draw.prizeAmount,
                    "totalParticipants" to eligible.size.toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.update(
                db.collection("draws").document(draw.id),
                mapOf(
                    "status" to "COMPLETED",
                    "totalTickets" to eligible.size.toLong(),
                    "winnerUserId" to winningTicket.userId,
                    "winnerName" to winningTicket.ownerName.take(60),
                    "winnerTicketNumber" to winningTicket.ticketNumber.take(24),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            eligible.take(300).forEach { ticket ->
                batch.update(
                    db.collection("tickets").document(ticket.id),
                    mapOf(
                        "status" to if (ticket.id == winningTicket.id) "WON" else "CLOSED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // Prize ledger + wallet credit for winner
            val prizeTxRef = db.collection("transactions").document()
            batch.set(
                prizeTxRef,
                mapOf(
                    "userId" to winningTicket.userId,
                    "userName" to winningTicket.ownerName.take(60),
                    "txType" to "PRIZE",
                    "amount" to draw.prizeAmount,
                    "status" to "APPROVED",
                    "referenceNote" to "Winner: ${winningTicket.ticketNumber} (${draw.drawCode})".take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.update(
                db.collection("users").document(winningTicket.userId),
                mapOf(
                    "walletBalance" to FieldValue.increment(draw.prizeAmount),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Winner notification
            val winNotifRef = db.collection("notifications").document()
            batch.set(
                winNotifRef,
                mapOf(
                    "userId" to winningTicket.userId,
                    "titleEn" to "Congratulations! You Won ₹${draw.prizeAmount}!",
                    "titleHi" to "बधाई हो! आपने ₹${draw.prizeAmount} जीते!",
                    "bodyEn" to "Winning ticket ${winningTicket.ticketNumber} in ${draw.titleEn}. Prize credited to wallet!",
                    "bodyHi" to "${draw.titleHi} में आपका टिकट ${winningTicket.ticketNumber} विजेता बना! इनाम वॉलेट में जुड़ गया।",
                    "category" to "RESULT",
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(winningTicket)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "draws/${draw.id}")
            Result.failure(e)
        }
    }
}
