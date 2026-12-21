package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BankAccount
import com.example.data.model.BankStatus
import com.example.data.model.TxStatus
import com.example.data.model.TxType
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.localization.AppStrings
import com.example.ui.components.EmptyStateCard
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

@Composable
fun WalletScreen(
    profile: UserProfile,
    bankAccount: BankAccount?,
    transactions: List<WalletTransaction>,
    strings: AppStrings,
    isBusy: Boolean,
    onSubmitDeposit: (Long, String) -> Unit,
    onSubmitWithdraw: (Long, String, String) -> Unit,
    onSaveBank: (String, String, String, String) -> Unit
) {
    var showDepositDialog by remember { mutableStateOf(false) }
    var showWithdrawDialog by remember { mutableStateOf(false) }
    var showBankDialog by remember { mutableStateOf(false) }
    var revealAccount by remember { mutableStateOf(false) }
    var accountSearchQuery by remember { mutableStateOf("") }
    var txFilter by remember { mutableStateOf("ALL") }

    val bankStatus = BankStatus.safeParse(profile.bankStatus)
    val filteredTx = remember(transactions, txFilter) {
        when (txFilter) {
            "DEPOSIT" -> transactions.filter { it.txType == "DEPOSIT" || it.txType == "PRIZE" }
            "WITHDRAW" -> transactions.filter { it.txType == "WITHDRAW" }
            "TICKET" -> transactions.filter { it.txType == "TICKET" }
            else -> transactions
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Wallet Balance Banner
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(172.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_wallet_banner),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xE6042F2E), Color(0x66042F2E), Color.Transparent)
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = strings.walletBalance,
                                style = MaterialTheme.typography.labelLarge,
                                color = LuminousGold
                            )
                            Text(
                                text = formatInr(profile.walletBalance),
                                style = MaterialTheme.typography.displayLarge,
                                color = Color.White
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { showDepositDialog = true },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LuminousGold,
                                    contentColor = RoyalIndigo
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("wallet_add_money_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.addMoney, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { showWithdrawDialog = true },
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("wallet_withdraw_button")
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.withdrawMoney, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Private Bank Account Card + Own Account Search
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalance,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.bankAccountTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        val (statusLabel, tone) = when (bankStatus) {
                            BankStatus.VERIFIED -> strings.bankStatusVerified to StatusTone.SUCCESS
                            BankStatus.PENDING -> strings.bankStatusPending to StatusTone.WARNING
                            BankStatus.REJECTED -> strings.bankStatusRejected to StatusTone.ERROR
                            BankStatus.NONE -> strings.bankStatusNone to StatusTone.INFO
                        }
                        StatusChip(text = statusLabel, tone = tone)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = EmeraldWin,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.bankProtectedNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (bankAccount != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = bankAccount.bankName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = bankAccount.accountHolderName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (revealAccount) bankAccount.accountNumber else bankAccount.accountMasked,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    IconButton(
                                        onClick = { revealAccount = !revealAccount },
                                        modifier = Modifier.testTag("toggle_account_reveal_button")
                                    ) {
                                        Icon(
                                            imageVector = if (revealAccount) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = if (revealAccount) strings.hideNumber else strings.revealNumber,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "IFSC: ${bankAccount.ifscCode}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // User's own Account Number Search / Check
                        OutlinedTextField(
                            value = accountSearchQuery,
                            onValueChange = { q -> accountSearchQuery = q.filter { it.isDigit() }.take(24) },
                            label = { Text(strings.bankSearchLabel) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("user_account_search_input")
                        )

                        if (accountSearchQuery.length >= 4) {
                            val matched = bankAccount.accountNumber.contains(accountSearchQuery)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = if (matched) EmeraldWin else FestiveRuby,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (matched) "${strings.bankSearchFound} ${bankAccount.accountMasked}" else strings.bankSearchNotFound,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (matched) EmeraldWin else FestiveRuby
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { showBankDialog = true },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalIndigo,
                            contentColor = LuminousGold
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("manage_bank_account_button")
                    ) {
                        Text(
                            text = if (bankAccount == null) strings.addBankAccount else strings.updateBankAccount,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Transaction History
        item {
            SectionHeader(title = strings.transactionHistory)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to strings.filterAll,
                    "DEPOSIT" to strings.filterAdded,
                    "WITHDRAW" to strings.filterWithdrawn,
                    "TICKET" to strings.filterTickets
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = txFilter == key,
                        onClick = { txFilter = key },
                        label = { Text(label) },
                        modifier = Modifier.testTag("tx_filter_$key")
                    )
                }
            }
        }

        if (filteredTx.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.ReceiptLong,
                    title = strings.noTransactions,
                    tip = strings.noTransactionsTip
                )
            }
        } else {
            items(filteredTx, key = { it.id }) { tx ->
                TransactionRow(tx = tx, strings = strings)
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }

    if (showDepositDialog) {
        WalletAmountDialog(
            title = strings.addMoney,
            submitLabel = strings.submitDeposit,
            strings = strings,
            showReference = true,
            maxAmount = 1_000_000L,
            isBusy = isBusy,
            onDismiss = { showDepositDialog = false },
            onSubmit = { amount, note ->
                onSubmitDeposit(amount, note)
                showDepositDialog = false
            }
        )
    }

    if (showWithdrawDialog) {
        if (bankStatus != BankStatus.VERIFIED) {
            AlertDialog(
                onDismissRequest = { showWithdrawDialog = false },
                title = { Text(strings.withdrawMoney) },
                text = { Text(strings.withdrawRequiresVerifiedBank) },
                confirmButton = {
                    Button(onClick = {
                        showWithdrawDialog = false
                        showBankDialog = true
                    }) {
                        Text(if (bankAccount == null) strings.addBankAccount else strings.updateBankAccount)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showWithdrawDialog = false }) { Text(strings.cancel) }
                }
            )
        } else {
            WalletAmountDialog(
                title = strings.withdrawMoney,
                submitLabel = strings.submitWithdraw,
                strings = strings,
                showReference = false,
                maxAmount = profile.walletBalance,
                isBusy = isBusy,
                onDismiss = { showWithdrawDialog = false },
                onSubmit = { amount, note ->
                    onSubmitWithdraw(amount, profile.bankAccountLast4, note)
                    showWithdrawDialog = false
                }
            )
        }
    }

    if (showBankDialog) {
        BankAccountFormDialog(
            existing = bankAccount,
            defaultHolder = profile.fullName,
            strings = strings,
            isBusy = isBusy,
            onDismiss = { showBankDialog = false },
            onSave = { bank, holder, number, ifsc ->
                onSaveBank(bank, holder, number, ifsc)
                showBankDialog = false
            }
        )
    }
}

@Composable
private fun TransactionRow(tx: WalletTransaction, strings: AppStrings) {
    val txType = TxType.safeParse(tx.txType)
    val txStatus = TxStatus.safeParse(tx.status)
    val isCredit = txType == TxType.DEPOSIT || txType == TxType.PRIZE
    val icon = when (txType) {
        TxType.DEPOSIT -> Icons.Rounded.ArrowDownward
        TxType.WITHDRAW -> Icons.Rounded.ArrowUpward
        TxType.PRIZE -> Icons.Rounded.EmojiEvents
        TxType.TICKET -> Icons.Rounded.ConfirmationNumber
    }
    val typeLabel = when (txType) {
        TxType.DEPOSIT -> strings.txDeposit
        TxType.WITHDRAW -> strings.txWithdraw
        TxType.PRIZE -> strings.txPrize
        TxType.TICKET -> strings.txTicket
    }
    val (statusLabel, tone) = when (txStatus) {
        TxStatus.APPROVED -> strings.statusApproved to StatusTone.SUCCESS
        TxStatus.PENDING -> strings.statusPending to StatusTone.WARNING
        TxStatus.REJECTED -> strings.statusRejected to StatusTone.ERROR
    }
    val accent = when (txType) {
        TxType.DEPOSIT, TxType.PRIZE -> EmeraldWin
        TxType.WITHDRAW -> FestiveRuby
        TxType.TICKET -> MarigoldGold
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(typeLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = buildString {
                        append(formatTimestamp(tx.createdAt))
                        if (tx.bankLast4.isNotBlank()) append(" • ••••${tx.bankLast4}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (tx.referenceNote.isNotBlank() && txType != TxType.TICKET) {
                    Text(
                        text = tx.referenceNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${if (isCredit) "+" else "-"}${formatInr(tx.amount)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isCredit) EmeraldWin else FestiveRuby
                )
                Spacer(modifier = Modifier.height(4.dp))
                StatusChip(text = statusLabel, tone = tone)
            }
        }
    }
}

@Composable
private fun WalletAmountDialog(
    title: String,
    submitLabel: String,
    strings: AppStrings,
    showReference: Boolean,
    maxAmount: Long,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (Long, String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(100L, 250L, 500L, 1000L).forEach { preset ->
                        FilterChip(
                            selected = amountText == preset.toString(),
                            onClick = {
                                amountText = preset.toString()
                                error = null
                            },
                            label = { Text(formatInr(preset)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it.filter { c -> c.isDigit() }.take(7)
                        error = null
                    },
                    label = { Text(strings.amountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("wallet_amount_input")
                )
                if (showReference) {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(120) },
                        label = { Text(strings.referenceNoteLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("wallet_reference_input")
                    )
                }
                if (error != null) {
                    Text(error ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val value = amountText.toLongOrNull() ?: 0L
                    when {
                        value <= 0L -> error = strings.invalidAmount
                        value > maxAmount -> error = strings.insufficientBalance
                        else -> onSubmit(value, note)
                    }
                },
                modifier = Modifier.testTag("wallet_dialog_submit")
            ) { Text(submitLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
private fun BankAccountFormDialog(
    existing: BankAccount?,
    defaultHolder: String,
    strings: AppStrings,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var bankName by remember { mutableStateOf(existing?.bankName ?: "") }
    var holderName by remember { mutableStateOf(existing?.accountHolderName ?: defaultHolder) }
    var accountNumber by remember { mutableStateOf(existing?.accountNumber ?: "") }
    var ifsc by remember { mutableStateOf(existing?.ifscCode ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.bankAccountTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = bankName,
                    onValueChange = { bankName = it.take(80); error = null },
                    label = { Text(strings.bankNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("bank_name_input")
                )
                OutlinedTextField(
                    value = holderName,
                    onValueChange = { holderName = it.take(80); error = null },
                    label = { Text(strings.holderNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("bank_holder_input")
                )
                OutlinedTextField(
                    value = accountNumber,
                    onValueChange = { accountNumber = it.filter { c -> c.isDigit() }.take(24); error = null },
                    label = { Text(strings.accountNumberLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("bank_account_number_input")
                )
                OutlinedTextField(
                    value = ifsc,
                    onValueChange = { ifsc = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(15); error = null },
                    label = { Text(strings.ifscLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("bank_ifsc_input")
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
                    when {
                        bankName.trim().length < 2 -> error = strings.bankNameLabel
                        holderName.trim().length < 2 -> error = strings.holderNameLabel
                        accountNumber.length < 6 -> error = strings.accountNumberLabel
                        ifsc.length < 6 -> error = strings.ifscLabel
                        else -> onSave(bankName, holderName, accountNumber, ifsc)
                    }
                },
                modifier = Modifier.testTag("bank_save_button")
            ) { Text(strings.saveBankDetails) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
