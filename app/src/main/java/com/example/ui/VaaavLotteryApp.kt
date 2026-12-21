package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.remote.signOutUser
import com.example.data.repository.LotteryRepository
import com.example.localization.AppLanguage
import com.example.localization.LanguagePreferences
import com.example.localization.stringsFor
import com.example.notifications.LocalNotifier
import com.example.ui.components.LanguageTogglePill
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.RegisterOnboardingScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.VaaavLotteryTheme
import com.example.viewmodel.LotteryViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class AppDestination(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME(Icons.Rounded.Home, Icons.Outlined.Home),
    WALLET(Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    RESULTS(Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents),
    ALERTS(Icons.Rounded.Notifications, Icons.Outlined.Notifications),
    ADMIN(Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings)
}

@Composable
fun VaaavLotteryApp() {
    val context = LocalContext.current
    val languagePrefs = remember(context) { LanguagePreferences(context.applicationContext) }
    val appLanguage by languagePrefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.HI)
    val scope = rememberCoroutineScope()
    val strings = remember(appLanguage) { stringsFor(appLanguage) }

    val firebaseAuth = remember { runCatching { Firebase.auth }.getOrNull() }
    var currentUser by remember { mutableStateOf(firebaseAuth?.currentUser) }
    DisposableEffect(firebaseAuth) {
        if (firebaseAuth == null) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            firebaseAuth.addAuthStateListener(listener)
            onDispose { firebaseAuth.removeAuthStateListener(listener) }
        }
    }

    VaaavLotteryTheme(isHindi = appLanguage == AppLanguage.HI) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                language = appLanguage,
                strings = strings,
                onToggleLanguage = {
                    val next = if (appLanguage == AppLanguage.HI) AppLanguage.EN else AppLanguage.HI
                    scope.launch { languagePrefs.setLanguage(next) }
                },
                onAuthSuccess = { currentUser = firebaseAuth?.currentUser }
            )
        } else {
            key(user.uid) {
                AuthenticatedLotteryShell(
                    currentUserId = user.uid,
                    userDisplayName = user.displayName ?: "",
                    userEmail = user.email,
                    languagePrefs = languagePrefs
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedLotteryShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
    languagePrefs: LanguagePreferences
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: LotteryViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                LotteryViewModel(
                    repository = LotteryRepository(db),
                    languagePreferences = languagePrefs,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val language by viewModel.language.collectAsStateWithLifecycle()
    val strings = remember(language) { stringsFor(language) }
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val bankState by viewModel.bankState.collectAsStateWithLifecycle()
    val drawsState by viewModel.drawsState.collectAsStateWithLifecycle()
    val myTicketsState by viewModel.myTicketsState.collectAsStateWithLifecycle()
    val resultsState by viewModel.resultsState.collectAsStateWithLifecycle()
    val myTxState by viewModel.myTransactionsState.collectAsStateWithLifecycle()
    val notifState by viewModel.notificationsState.collectAsStateWithLifecycle()

    val adminUsersState by viewModel.adminUsersState.collectAsStateWithLifecycle()
    val adminTicketsState by viewModel.adminTicketsState.collectAsStateWithLifecycle()
    val adminTxState by viewModel.adminTransactionsState.collectAsStateWithLifecycle()
    val adminBankCache by viewModel.adminBankCache.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentDest by remember { mutableStateOf(AppDestination.HOME) }
    var showEditProfile by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(language) {
        viewModel.newAlerts.collect { alert ->
            val title = if (language == AppLanguage.HI) alert.titleHi else alert.titleEn
            val body = if (language == AppLanguage.HI) alert.bodyHi else alert.bodyEn
            LocalNotifier.showAlert(context, alert.id.hashCode(), title, body)
        }
    }

    if (currentDest != AppDestination.HOME) {
        BackHandler { currentDest = AppDestination.HOME }
    }

    val doSignOut: () -> Unit = {
        signOutUser(credentialManager, scope)
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(strings.loadingText, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(pState.message, color = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = doSignOut) { Text(strings.signOut) }
                }
            }
        }
        is UiState.Success -> {
            val profile = pState.data
            if (profile == null) {
                RegisterOnboardingScreen(
                    defaultName = userDisplayName,
                    userEmail = userEmail,
                    language = language,
                    strings = strings,
                    isBusy = isBusy,
                    onToggleLanguage = { viewModel.toggleLanguage() },
                    onRegister = { name, phone -> viewModel.registerUser(name, phone) },
                    onSignOut = doSignOut
                )
            } else {
                val draws = (drawsState as? UiState.Success)?.data ?: emptyList()
                val myTickets = (myTicketsState as? UiState.Success)?.data ?: emptyList()
                val results = (resultsState as? UiState.Success)?.data ?: emptyList()
                val myTx = (myTxState as? UiState.Success)?.data ?: emptyList()
                val notifications = (notifState as? UiState.Success)?.data ?: emptyList()
                val bankAccount = (bankState as? UiState.Success)?.data
                val unreadCount = notifications.count { !it.readFlag }

                val destinations = remember(isAdmin) {
                    if (isAdmin) AppDestination.entries
                    else AppDestination.entries.filter { it != AppDestination.ADMIN }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail) {
                            NavigationRail(
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                Spacer(modifier = Modifier.height(16.dp))
                                destinations.forEach { dest ->
                                    val label = destLabel(dest, strings)
                                    val selected = currentDest == dest
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentDest = dest },
                                        icon = {
                                            NavIconWithBadge(dest, selected, unreadCount)
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }

                        Scaffold(
                            modifier = Modifier.weight(1f),
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            topBar = {
                                TopAppBar(
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.background
                                    ),
                                    title = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { showEditProfile = true }
                                                .padding(vertical = 4.dp, horizontal = 4.dp)
                                                .testTag("edit_profile_header_button")
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.ic_vaaav_logo),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = strings.appTitle,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = profile.primaryLotteryNumber,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                        }
                                    },
                                    actions = {
                                        LanguageTogglePill(
                                            language = language,
                                            onToggle = { viewModel.toggleLanguage() }
                                        )
                                        IconButton(
                                            onClick = doSignOut,
                                            modifier = Modifier.testTag("sign_out_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                                contentDescription = strings.signOut,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                )
                            },
                            bottomBar = {
                                if (!useRail) {
                                    NavigationBar {
                                        destinations.forEach { dest ->
                                            val label = destLabel(dest, strings)
                                            val selected = currentDest == dest
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { currentDest = dest },
                                                icon = {
                                                    NavIconWithBadge(dest, selected, unreadCount)
                                                },
                                                label = { Text(label, maxLines = 1) },
                                                modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 720.dp)
                                ) {
                                    when (currentDest) {
                                        AppDestination.HOME -> HomeScreen(
                                            profile = profile,
                                            draws = draws,
                                            myTickets = myTickets,
                                            results = results,
                                            language = language,
                                            strings = strings,
                                            onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                            onNavigateWallet = { currentDest = AppDestination.WALLET },
                                            onNavigateResults = { currentDest = AppDestination.RESULTS },
                                            onClaimFreeTicket = { draw -> viewModel.claimFreeStarterTicket(profile, draw) },
                                            onRequestPaidTicket = { draw ->
                                                viewModel.requestPaidTicket(profile, draw, strings.ticketPendingNote)
                                            }
                                        )
                                        AppDestination.WALLET -> WalletScreen(
                                            profile = profile,
                                            bankAccount = bankAccount,
                                            transactions = myTx,
                                            strings = strings,
                                            isBusy = isBusy,
                                            onSubmitDeposit = { amount, note ->
                                                viewModel.submitDeposit(profile, amount, note, strings.depositPendingNote)
                                            },
                                            onSubmitWithdraw = { amount, last4, note ->
                                                viewModel.submitWithdraw(profile, amount, last4, note, strings.withdrawPendingNote)
                                            },
                                            onSaveBank = { bank, holder, number, ifsc ->
                                                viewModel.saveBankAccount(bank, holder, number, ifsc, strings.bankSavedNote)
                                            }
                                        )
                                        AppDestination.RESULTS -> ResultsScreen(
                                            currentUserId = currentUserId,
                                            results = results,
                                            language = language,
                                            strings = strings
                                        )
                                        AppDestination.ALERTS -> NotificationsScreen(
                                            notifications = notifications,
                                            language = language,
                                            strings = strings,
                                            onMarkRead = { id -> viewModel.markNotificationRead(id) },
                                            onMarkAllRead = { viewModel.markAllNotificationsRead(notifications) },
                                            onDelete = { id -> viewModel.deleteNotification(id) }
                                        )
                                        AppDestination.ADMIN -> AdminPanelScreen(
                                            users = (adminUsersState as? UiState.Success)?.data ?: emptyList(),
                                            bankCache = adminBankCache,
                                            draws = draws,
                                            tickets = (adminTicketsState as? UiState.Success)?.data ?: emptyList(),
                                            transactions = (adminTxState as? UiState.Success)?.data ?: emptyList(),
                                            language = language,
                                            strings = strings,
                                            isBusy = isBusy,
                                            onLoadBanks = { list -> viewModel.loadAdminBankAccounts(list) },
                                            onCreateDraw = { en, hi, prize, price ->
                                                viewModel.createDraw(en, hi, prize, price)
                                            },
                                            onVerifyBank = { uid, approve -> viewModel.verifyUserBank(uid, approve) },
                                            onProcessTx = { tx, approve, note -> viewModel.processTransaction(tx, approve, note) },
                                            onRunDraw = { draw, tks, onWin -> viewModel.runFairLuckyDraw(draw, tks, onWin) },
                                            onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (showEditProfile) {
                    EditProfileDialog(
                        profile = profile,
                        strings = strings,
                        onDismiss = { showEditProfile = false },
                        onSave = { n, p ->
                            viewModel.updateProfile(n, p) { showEditProfile = false }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun NavIconWithBadge(dest: AppDestination, selected: Boolean, unreadCount: Int) {
    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
    if (dest == AppDestination.ALERTS && unreadCount > 0) {
        BadgedBox(badge = { Badge { Text(unreadCount.coerceAtMost(99).toString()) } }) {
            Icon(icon, contentDescription = null)
        }
    } else {
        Icon(icon, contentDescription = null)
    }
}

private fun destLabel(dest: AppDestination, strings: com.example.localization.AppStrings): String = when (dest) {
    AppDestination.HOME -> strings.navHome
    AppDestination.WALLET -> strings.navWallet
    AppDestination.RESULTS -> strings.navResults
    AppDestination.ALERTS -> strings.navAlerts
    AppDestination.ADMIN -> strings.navAdmin
}

@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    strings: com.example.localization.AppStrings,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(profile.fullName) }
    var phone by remember { mutableStateOf(profile.phone) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.editProfile) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60); error = null },
                    label = { Text(strings.fullNameLabel) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { c -> c.isDigit() }.take(12); error = null },
                    label = { Text(strings.phoneLabel) },
                    singleLine = true
                )
                if (error != null) {
                    Text(
                        text = error ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val cleanName = name.trim()
                val cleanPhone = phone.filter { it.isDigit() }
                when {
                    cleanName.length < 2 -> error = strings.invalidNameError
                    cleanPhone.length < 10 -> error = strings.invalidPhoneError
                    else -> onSave(cleanName, cleanPhone)
                }
            }) { Text(strings.saveProfile) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
