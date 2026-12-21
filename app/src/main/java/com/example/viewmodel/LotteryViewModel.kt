package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminUserRecord
import com.example.data.model.AppNotification
import com.example.data.model.BankAccount
import com.example.data.model.DrawResult
import com.example.data.model.LotteryDraw
import com.example.data.model.LotteryTicket
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.data.repository.LotteryRepository
import com.example.localization.AppLanguage
import com.example.localization.LanguagePreferences
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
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

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class LotteryViewModel(
    private val repository: LotteryRepository,
    private val languagePreferences: LanguagePreferences,
    val currentUserId: String
) : ViewModel() {

    private companion object {
        const val TAG = "LotteryVM"
        const val STOP_TIMEOUT = 5000L
    }

    val language: StateFlow<AppLanguage> = languagePreferences.languageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), AppLanguage.HI)

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _adminBankCache = MutableStateFlow<Map<String, BankAccount?>>(emptyMap())
    val adminBankCache: StateFlow<Map<String, BankAccount?>> = _adminBankCache.asStateFlow()

    private val _seenNotifIds = mutableSetOf<String>()
    private val _newAlerts = MutableSharedFlow<AppNotification>(extraBufferCapacity = 4)
    val newAlerts: SharedFlow<AppNotification> = _newAlerts.asSharedFlow()
    private var initialNotifLoadDone = false

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiState("profile")

    val bankState: StateFlow<UiState<BankAccount?>> =
        repository.observeBankAccount(currentUserId).toUiState("bank")

    val drawsState: StateFlow<UiState<List<LotteryDraw>>> =
        repository.observeDraws(currentUserId).toUiState("draws")

    val myTicketsState: StateFlow<UiState<List<LotteryTicket>>> =
        repository.observeMyTickets(currentUserId).toUiState("myTickets")

    val resultsState: StateFlow<UiState<List<DrawResult>>> =
        repository.observeDrawResults(currentUserId).toUiState("results")

    val myTransactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        repository.observeMyTransactions(currentUserId).toUiState("myTransactions")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeMyNotifications(currentUserId).toUiState("notifications")

    val adminUsersState: StateFlow<UiState<List<UserProfile>>> = _isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeAllUsers(currentUserId).toUiStateFlow("adminUsers")
            else flowOf(UiState.Success(emptyList()))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), UiState.Loading)

    val adminTicketsState: StateFlow<UiState<List<LotteryTicket>>> = _isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeAllTickets(currentUserId).toUiStateFlow("adminTickets")
            else flowOf(UiState.Success(emptyList()))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), UiState.Loading)

    val adminTransactionsState: StateFlow<UiState<List<WalletTransaction>>> = _isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeAllTransactions(currentUserId).toUiStateFlow("adminTransactions")
            else flowOf(UiState.Success(emptyList()))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), UiState.Loading)

    init {
        viewModelScope.launch {
            val admin = repository.checkIsAdmin()
            _isAdmin.value = admin
        }
        viewModelScope.launch {
            notificationsState.collect { state ->
                if (state is UiState.Success) {
                    val items = state.data
                    if (!initialNotifLoadDone) {
                        items.forEach { _seenNotifIds.add(it.id) }
                        initialNotifLoadDone = true
                    } else {
                        items.filter { !it.readFlag && it.id.isNotBlank() && _seenNotifIds.add(it.id) }
                            .forEach { _newAlerts.tryEmit(it) }
                    }
                }
            }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(tag: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream error in $tag", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to load $tag"))
            }

    private fun <T> Flow<T>.toUiState(tag: String): StateFlow<UiState<T>> =
        this.toUiStateFlow(tag)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), UiState.Loading)

    fun toggleLanguage() {
        val next = if (language.value == AppLanguage.HI) AppLanguage.EN else AppLanguage.HI
        setLanguage(next)
    }

    fun setLanguage(next: AppLanguage) {
        viewModelScope.launch {
            languagePreferences.setLanguage(next)
            val profile = (profileState.value as? UiState.Success)?.data
            if (profile != null) {
                repository.updateLanguage(next.code)
            }
        }
    }

    fun registerUser(fullName: String, phone: String, onSuccess: (String) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.registerUser(fullName, phone, language.value.code)
            _isBusy.value = false
            result.onSuccess { ticketNumber ->
                _snackbarEvents.tryEmit(
                    if (language.value == AppLanguage.HI) "बधाई हो! आपका लकी नंबर: $ticketNumber"
                    else "Welcome! Your lucky number: $ticketNumber"
                )
                onSuccess(ticketNumber)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Registration failed")
            }
        }
    }

    fun updateProfile(fullName: String, phone: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateProfile(fullName, phone)
            _isBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(
                    if (language.value == AppLanguage.HI) "प्रोफ़ाइल अपडेट हो गया!" else "Profile updated!"
                )
                onSuccess()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Update failed")
            }
        }
    }

    fun saveBankAccount(
        bankName: String,
        holderName: String,
        accountNumber: String,
        ifscCode: String,
        successMessage: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveBankAccount(bankName, holderName, accountNumber, ifscCode)
            _isBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(successMessage)
                onSuccess()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to save bank account")
            }
        }
    }

    fun claimFreeStarterTicket(profile: UserProfile, draw: LotteryDraw) {
        viewModelScope.launch {
            _isBusy.value = true
            val title = if (language.value == AppLanguage.HI) draw.titleHi else draw.titleEn
            val result = repository.claimFreeStarterTicket(profile, draw, title)
            _isBusy.value = false
            result.onSuccess { ticketNum ->
                _snackbarEvents.tryEmit(
                    if (language.value == AppLanguage.HI) "टिकट $ticketNum ड्रॉ में जुड़ गया!"
                    else "Ticket $ticketNum entered into draw!"
                )
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to claim ticket")
            }
        }
    }

    fun submitDeposit(profile: UserProfile, amount: Long, note: String, successMsg: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitDepositRequest(profile, amount, note)
            _isBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(successMsg)
                onSuccess()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Deposit request failed")
            }
        }
    }

    fun submitWithdraw(
        profile: UserProfile,
        amount: Long,
        bankLast4: String,
        note: String,
        successMsg: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitWithdrawRequest(profile, amount, bankLast4, note)
            _isBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(successMsg)
                onSuccess()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Withdrawal request failed")
            }
        }
    }

    fun requestPaidTicket(profile: UserProfile, draw: LotteryDraw, successMsg: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitTicketPurchaseRequest(profile, draw)
            _isBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(successMsg)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Ticket request failed")
            }
        }
    }

    fun markNotificationRead(notifId: String) {
        if (notifId.isBlank()) return
        viewModelScope.launch { repository.markNotificationRead(notifId) }
    }

    fun markAllNotificationsRead(list: List<AppNotification>) {
        viewModelScope.launch { repository.markAllNotificationsRead(list) }
    }

    fun deleteNotification(notifId: String) {
        if (notifId.isBlank()) return
        viewModelScope.launch { repository.deleteNotification(notifId) }
    }

    // Admin actions
    fun loadAdminBankAccounts(users: List<UserProfile>) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            val loaded = coroutineScope {
                users.filter { it.bankStatus != "NONE" && it.userId.isNotBlank() }
                    .map { user ->
                        async { user.userId to repository.fetchBankAccountForAdmin(user.userId) }
                    }
                    .awaitAll()
                    .toMap()
            }
            _adminBankCache.value = loaded
        }
    }

    fun createDraw(titleEn: String, titleHi: String, prizeAmount: Long, ticketPrice: Long, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createDraw(titleEn, titleHi, prizeAmount, ticketPrice)
            _isBusy.value = false
            result.onSuccess { code ->
                _snackbarEvents.tryEmit(
                    if (language.value == AppLanguage.HI) "नया ड्रॉ प्रकाशित: $code" else "Draw published: $code"
                )
                onSuccess()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to create draw")
            }
        }
    }

    fun verifyUserBank(targetUserId: String, approve: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.verifyBankAccount(targetUserId, approve)
            _isBusy.value = false
            result.onSuccess {
                val updated = repository.fetchBankAccountForAdmin(targetUserId)
                _adminBankCache.value = _adminBankCache.value + (targetUserId to updated)
                _snackbarEvents.tryEmit(
                    if (approve) {
                        if (language.value == AppLanguage.HI) "बैंक खाता सत्यापित!" else "Bank account verified!"
                    } else {
                        if (language.value == AppLanguage.HI) "बैंक खाता अस्वीकृत" else "Bank account rejected"
                    }
                )
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to update bank status")
            }
        }
    }

    fun processTransaction(tx: WalletTransaction, approve: Boolean, note: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.processTransaction(tx, approve, note)
            _isBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(
                    if (approve) {
                        if (language.value == AppLanguage.HI) "ट्रांज़ैक्शन स्वीकृत!" else "Transaction approved!"
                    } else {
                        if (language.value == AppLanguage.HI) "ट्रांज़ैक्शन अस्वीकृत" else "Transaction rejected"
                    }
                )
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to process transaction")
            }
        }
    }

    fun runFairLuckyDraw(
        draw: LotteryDraw,
        tickets: List<LotteryTicket>,
        onWinnerSelected: (LotteryTicket) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.runFairLuckyDraw(draw, tickets)
            _isBusy.value = false
            result.onSuccess { winner ->
                onWinnerSelected(winner)
                _snackbarEvents.tryEmit(
                    if (language.value == AppLanguage.HI) "विजेता: ${winner.ownerName} (${winner.ticketNumber})"
                    else "Winner: ${winner.ownerName} (${winner.ticketNumber})"
                )
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Lucky draw failed")
            }
        }
    }

    fun buildAdminUserRecords(users: List<UserProfile>, bankCache: Map<String, BankAccount?>): List<AdminUserRecord> =
        users.map { profile -> AdminUserRecord(profile, bankCache[profile.userId]) }
}
