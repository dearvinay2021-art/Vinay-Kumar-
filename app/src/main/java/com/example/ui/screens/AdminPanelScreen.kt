package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminUserRecord
import com.example.data.model.BankAccount
import com.example.data.model.BankStatus
import com.example.data.model.LotteryDraw
import com.example.data.model.LotteryTicket
import com.example.data.model.TxStatus
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LuckyDrawSpinDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusChip
import com.example.ui.components.StatusTone
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.FestiveRuby
import com.example.ui.theme.LuminousGold
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.RoyalIndigo
import kotlinx.coroutines.delay

@Composable
fun AdminPanelScreen(
    users: List<UserProfile>,
    bankCache: Map<String, BankAccount?>,
    draws: List<LotteryDraw>,
    tickets: List<LotteryTicket>,
    transactions: List<WalletTransaction>,
    language: AppLanguage,
    strings: AppStrings,
    isBusy: Boolean,
    onLoadBanks: (List<UserProfile>) -> Unit,
    onCreateDraw: (String, String, Long, Long) -> Unit,
    onVerifyBank: (String, Boolean) -> Unit,
    onProcessTx: (WalletTransaction, Boolean, String) -> Unit,
    onRunDraw: (LotteryDraw, List<LotteryTicket>, (LotteryTicket) -> Unit) -> Unit,
    onShowMessage: (String) -> Unit
) {
    var activeTab by remember { mutableStateOf("OVERVIEW") }
    var searchQuery by remember { mutableStateOf("") }
    var showCreateDrawDialog by remember { mutableStateOf(false) }

    var spinningDraw by remember { mutableStateOf<LotteryDraw?>(null) }
    var spinningCandidates by remember { mutableStateOf<List<LotteryTicket>>(emptyList()) }
    var drawWinner by remember { mutableStateOf<LotteryTicket?>(null) }

    LaunchedEffect(users.size, activeTab) {
        if (activeTab == "USERS" && users.isNotEmpty()) {
            onLoadBanks(users)
        }
    }

    val pendingDeposits = transactions.count { it.txType == "DEPOSIT" && it.status == "PENDING" }
    val pendingWithdraws = transactions.count { it.txType == "WITHDRAW" && it.status == "PENDING" }
    val openDraws = draws.filter { it.status == "OPEN" }
    val pendingTx = transactions.filter { it.status == "PENDING" }

    val records = remember(users, bankCache) {
        users.map { AdminUserRecord(it, bankCache[it.userId]) }
    }
    val filteredRecords = remember(records, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) records
        else records.filter { rec ->
            rec.profile.fullName.lowercase().contains(q) ||
                rec.profile.phone.contains(q) ||
                rec.profile.primaryLotteryNumber.lowercase().contains(q) ||
                (rec.bankAccount?.accountNumber?.contains(q) == true) ||
                (rec.bankAccount?.bankName?.lowercase()?.contains(q) == true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(title = strings.adminPanelTitle)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "OVERVIEW" to strings.adminTabOverview,
                    "USERS" to strings.adminTabUsers,
                    "TX" to "${strings.adminTabTx} (${pendingTx.size})",
                    "DRAW" to strings.adminTabDraw
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = activeTab == key,
                        onClick = { activeTab = key },
                        label = { Text(label) },
                        modifier = Modifier.testTag("admin_tab_$key")
                    )
                }
            }
        }

        when (activeTab) {
            "OVERVIEW" -> {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AdminKpiCard(Icons.Rounded.Groups, strings.totalUsers, "${users.size}", RoyalIndigo, Modifier.weight(1f))
                        AdminKpiCard(Icons.Rounded.Star, strings.openDraws, "${openDraws.size}", MarigoldGold, Modifier.weight(1f))
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AdminKpiCard(Icons.Rounded.Payments, strings.pendingDeposits, "$pendingDeposits", EmeraldWin, Modifier.weight(1f))
                        AdminKpiCard(Icons.Rounded.AccountBalance, strings.pendingWithdrawals, "$pendingWithdraws", FestiveRuby, Modifier.weight(1f))
                    }
                }
                item {
                    Button(
                        onClick = { showCreateDrawDialog = true },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo, contentColor = LuminousGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("admin_create_draw_button")
                    ) {
                        Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.createNewDraw, fontWeight = FontWeight.Bold)
                    }
                }
            }

            "USERS" -> {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text(strings.searchUsersPlaceholder) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_user_search_input")
                    )
                }
                items(filteredRecords, key = { it.profile.userId }) { rec ->
                    val bStatus = BankStatus.safeParse(rec.profile.bankStatus)
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rec.profile.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${rec.profile.phone} • ${rec.profile.primaryLotteryNumber}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = formatInr(rec.profile.walletBalance),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = EmeraldWin
                                )
                            }

                            if (rec.bankAccount != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(rec.bankAccount.bankName, style = MaterialTheme.typography.labelLarge)
                                            StatusChip(
                                                text = bStatus.name,
                                                tone = when (bStatus) {
                                                    BankStatus.VERIFIED -> StatusTone.SUCCESS
                                                    BankStatus.PENDING -> StatusTone.WARNING
                                                    BankStatus.REJECTED -> StatusTone.ERROR
                                                    BankStatus.NONE -> StatusTone.INFO
                                                }
                                            )
                                        }
                                        Text(
                                            text = "A/C: ${rec.bankAccount.accountNumber}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "IFSC: ${rec.bankAccount.ifscCode} • ${rec.bankAccount.accountHolderName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (bStatus == BankStatus.PENDING) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            enabled = !isBusy,
                                            onClick = { onVerifyBank(rec.profile.userId, true) },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = Color.White),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(strings.verifyBankBtn)
                                        }
                                        OutlinedButton(
                                            enabled = !isBusy,
                                            onClick = { onVerifyBank(rec.profile.userId, false) },
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Text(strings.rejectBankBtn, color = FestiveRuby)
                                        }
                                    }
                                }
                            } else {
                                StatusChip(text = strings.bankStatusNone, tone = StatusTone.INFO)
                            }
                        }
                    }
                }
            }

            "TX" -> {
                if (pendingTx.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Payments,
                            title = strings.noPendingTx,
                            tip = strings.transactionHistory
                        )
                    }
                } else {
                    items(pendingTx, key = { it.id }) { tx ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${tx.txType} • ${tx.userName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = buildString {
                                                append(formatTimestamp(tx.createdAt))
                                                if (tx.referenceNote.isNotBlank()) append(" • ${tx.referenceNote}")
                                                if (tx.bankLast4.isNotBlank()) append(" • A/C ••••${tx.bankLast4}")
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = formatInr(tx.amount),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = if (tx.txType == "DEPOSIT") EmeraldWin else FestiveRuby
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        enabled = !isBusy,
                                        onClick = { onProcessTx(tx, true, "Approved by Admin") },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = Color.White),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.approveBtn)
                                    }
                                    OutlinedButton(
                                        enabled = !isBusy,
                                        onClick = { onProcessTx(tx, false, "Rejected by Admin") },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, tint = FestiveRuby, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.rejectBtn, color = FestiveRuby)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "DRAW" -> {
                item {
                    Button(
                        onClick = { showCreateDrawDialog = true },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo, contentColor = LuminousGold),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.createNewDraw, fontWeight = FontWeight.Bold)
                    }
                }
                items(openDraws, key = { it.id }) { draw ->
                    val drawTickets = tickets.filter { it.drawId == draw.id && it.status == "ACTIVE" }
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MarigoldGold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (language == AppLanguage.HI) draw.titleHi else draw.titleEn,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${draw.drawCode} • ${drawTickets.size} ${strings.ticketsCount}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = formatInr(draw.prizeAmount),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = EmeraldWin
                                )
                            }
                            Button(
                                enabled = !isBusy,
                                onClick = {
                                    if (drawTickets.isEmpty()) {
                                        onShowMessage(strings.needTicketsToDraw)
                                    } else {
                                        drawWinner = null
                                        spinningCandidates = drawTickets
                                        spinningDraw = draw
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MarigoldGold, contentColor = Color.White),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("run_draw_${draw.id}")
                            ) {
                                Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.runLuckyDrawBtn, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(10.dp)) }
    }

    if (showCreateDrawDialog) {
        CreateDrawDialog(
            strings = strings,
            isBusy = isBusy,
            onDismiss = { showCreateDrawDialog = false },
            onCreate = { en, hi, prize, price ->
                onCreateDraw(en, hi, prize, price)
                showCreateDrawDialog = false
            }
        )
    }

    val activeSpin = spinningDraw
    if (activeSpin != null) {
        LaunchedEffect(activeSpin.id) {
            delay(2000)
            onRunDraw(activeSpin, spinningCandidates) { winner ->
                drawWinner = winner
            }
        }
        LuckyDrawSpinDialog(
            strings = strings,
            candidates = spinningCandidates,
            finalWinner = drawWinner,
            prizeAmount = activeSpin.prizeAmount,
            onDismiss = {
                spinningDraw = null
                drawWinner = null
            }
        )
    }
}

@Composable
private fun AdminKpiCard(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(value, style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CreateDrawDialog(
    strings: AppStrings,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, String, Long, Long) -> Unit
) {
    var titleEn by remember { mutableStateOf("") }
    var titleHi by remember { mutableStateOf("") }
    var prizeText by remember { mutableStateOf("25000") }
    var priceText by remember { mutableStateOf("50") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.createNewDraw, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = titleEn,
                    onValueChange = { titleEn = it.take(80); error = null },
                    label = { Text(strings.drawTitleEnLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("draw_title_en_input")
                )
                OutlinedTextField(
                    value = titleHi,
                    onValueChange = { titleHi = it.take(80); error = null },
                    label = { Text(strings.drawTitleHiLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("draw_title_hi_input")
                )
                OutlinedTextField(
                    value = prizeText,
                    onValueChange = { prizeText = it.filter { c -> c.isDigit() }.take(8) },
                    label = { Text(strings.prizeAmountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text(strings.ticketPrice) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val prize = prizeText.toLongOrNull() ?: 0L
                    val price = priceText.toLongOrNull() ?: 0L
                    if (titleEn.trim().length < 2 || titleHi.trim().length < 2 || prize <= 0L) {
                        error = strings.invalidAmount
                    } else {
                        onCreate(titleEn, titleHi, prize, price)
                    }
                },
                modifier = Modifier.testTag("publish_draw_confirm")
            ) { Text(strings.createDrawBtn) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
