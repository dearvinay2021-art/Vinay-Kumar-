package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DrawResult
import com.example.data.model.LotteryDraw
import com.example.data.model.LotteryTicket
import com.example.data.model.UserProfile
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PerforatedLotteryTicketCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusChip
import com.example.ui.components.StatusTone
import com.example.ui.components.formatInr
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.FestiveRuby
import com.example.ui.theme.LuminousGold
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.RoyalPlum

@Composable
fun HomeScreen(
    profile: UserProfile,
    draws: List<LotteryDraw>,
    myTickets: List<LotteryTicket>,
    results: List<DrawResult>,
    language: AppLanguage,
    strings: AppStrings,
    onShowMessage: (String) -> Unit,
    onNavigateWallet: () -> Unit,
    onNavigateResults: () -> Unit,
    onClaimFreeTicket: (LotteryDraw) -> Unit,
    onRequestPaidTicket: (LotteryDraw) -> Unit
) {
    val context = LocalContext.current
    val openDraws = draws.filter { it.status == "OPEN" }
    val latestResult = results.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Festive Hero Banner + Balance
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(176.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_lucky_hero),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        RoyalIndigo.copy(alpha = 0.92f),
                                        RoyalPlum.copy(alpha = 0.55f),
                                        Color.Transparent
                                    )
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
                                text = "${strings.welcomeGreeting} ${profile.fullName.substringBefore(" ")}",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = strings.walletBalance,
                                style = MaterialTheme.typography.labelMedium,
                                color = LuminousGold.copy(alpha = 0.9f)
                            )
                            Text(
                                text = formatInr(profile.walletBalance),
                                style = MaterialTheme.typography.displayLarge,
                                color = Color.White
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = LuminousGold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onNavigateWallet)
                                    .testTag("home_add_money_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddCircle,
                                        contentDescription = null,
                                        tint = RoyalIndigo,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.addMoney,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = RoyalIndigo
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onNavigateResults)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = LuminousGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.results,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Perforated Unique Lottery Number Ticket
        item {
            PerforatedLotteryTicketCard(
                ticketNumber = profile.primaryLotteryNumber.ifBlank { "VLS-000000" },
                subtitle = strings.myLotteryNumber,
                badgeText = strings.starterEntryBadge,
                onCopy = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Lottery Number", profile.primaryLotteryNumber))
                    onShowMessage(strings.copiedNumberMsg)
                }
            )
        }

        // Quick Actions 4-tile grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    label = strings.addMoney,
                    tint = EmeraldWin,
                    onClick = onNavigateWallet,
                    modifier = Modifier.weight(1f).testTag("quick_add_money")
                )
                QuickActionTile(
                    icon = Icons.Rounded.ArrowDownward,
                    label = strings.withdrawMoney,
                    tint = FestiveRuby,
                    onClick = onNavigateWallet,
                    modifier = Modifier.weight(1f).testTag("quick_withdraw")
                )
                QuickActionTile(
                    icon = Icons.Rounded.AccountBalance,
                    label = strings.bankDetails,
                    tint = RoyalIndigo,
                    onClick = onNavigateWallet,
                    modifier = Modifier.weight(1f).testTag("quick_bank")
                )
                QuickActionTile(
                    icon = Icons.Rounded.EmojiEvents,
                    label = strings.results,
                    tint = MarigoldGold,
                    onClick = onNavigateResults,
                    modifier = Modifier.weight(1f).testTag("quick_results")
                )
            }
        }

        // Latest Winner Spotlight
        if (latestResult != null) {
            item {
                SectionHeader(
                    title = strings.latestWinner,
                    actionLabel = strings.results,
                    onActionClick = onNavigateResults
                )
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    border = BorderStroke(1.dp, MarigoldGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onNavigateResults)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(RoyalIndigo),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = LuminousGold,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = latestResult.winnerName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "${strings.winningNumber}: ${latestResult.winnerTicketNumber}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Text(
                            text = formatInr(latestResult.prizeAmount),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = EmeraldWin
                        )
                    }
                }
            }
        }

        // Active Draws
        item {
            SectionHeader(title = strings.activeDraws)
        }

        if (openDraws.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Star,
                    title = strings.noActiveDraws,
                    tip = strings.noActiveDrawsTip
                )
            }
        } else {
            items(openDraws, key = { it.id }) { draw ->
                val enteredFree = myTickets.any { it.drawId == draw.id && it.starterTicket }
                val drawTitle = if (language == AppLanguage.HI) draw.titleHi else draw.titleEn
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = drawTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = draw.drawCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusChip(
                                text = if (draw.ticketPrice == 0L) strings.freeEntry else formatInr(draw.ticketPrice),
                                tone = if (draw.ticketPrice == 0L) StatusTone.SUCCESS else StatusTone.WARNING
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = strings.prizePool,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatInr(draw.prizeAmount),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = EmeraldWin
                                )
                            }

                            if (!enteredFree) {
                                Button(
                                    onClick = { onClaimFreeTicket(draw) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = RoyalIndigo,
                                        contentColor = LuminousGold
                                    ),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("claim_free_ticket_${draw.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ConfirmationNumber,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.claimFreeTicket, fontWeight = FontWeight.Bold)
                                }
                            } else if (draw.ticketPrice > 0L) {
                                Button(
                                    onClick = { onRequestPaidTicket(draw) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MarigoldGold,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("buy_ticket_${draw.id}")
                                ) {
                                    Text(
                                        text = "${strings.buyTicketRequest} (${formatInr(draw.ticketPrice)})",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else {
                                StatusChip(text = strings.alreadyEntered, tone = StatusTone.INFO)
                            }
                        }
                    }
                }
            }
        }

        // My Tickets
        if (myTickets.isNotEmpty()) {
            item {
                SectionHeader(title = strings.myTicketsTitle)
            }
            items(myTickets.take(10), key = { it.id }) { ticket ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ticket.ticketNumber,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = ticket.drawTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusChip(
                            text = ticket.status,
                            tone = when (ticket.status) {
                                "WON" -> StatusTone.SUCCESS
                                "CLOSED" -> StatusTone.ERROR
                                else -> StatusTone.INFO
                            }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
