package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.LotteryTicket
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.ui.theme.DeepIndigoContainer
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.FestiveRuby
import com.example.ui.theme.LuminousGold
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.SoftEmeraldContainer
import com.example.ui.theme.SoftGoldContainer
import com.example.ui.theme.SoftRubyContainer
import com.example.ui.theme.OnSoftEmeraldContainer
import com.example.ui.theme.OnSoftGoldContainer
import com.example.ui.theme.OnSoftRubyContainer
import com.google.firebase.Timestamp
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatInr(amount: Long): String {
    val nf = NumberFormat.getNumberInstance(Locale("en", "IN"))
    return "₹${nf.format(amount)}"
}

fun formatTimestamp(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    val fmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH)
    return fmt.format(date)
}

@Composable
fun LanguageTogglePill(
    language: AppLanguage,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("language_toggle_button")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Language,
                contentDescription = "Switch language",
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (language == AppLanguage.HI) "EN" else "हिंदी",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun StatusChip(
    text: String,
    tone: StatusTone,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (tone) {
        StatusTone.SUCCESS -> SoftEmeraldContainer to OnSoftEmeraldContainer
        StatusTone.WARNING -> SoftGoldContainer to OnSoftGoldContainer
        StatusTone.ERROR -> SoftRubyContainer to OnSoftRubyContainer
        StatusTone.INFO -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.14f) to MaterialTheme.colorScheme.primary
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

enum class StatusTone { SUCCESS, WARNING, ERROR, INFO }

@Composable
fun PerforatedLotteryTicketCard(
    ticketNumber: String,
    subtitle: String,
    badgeText: String,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cutoutColor = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(RoyalIndigo, RoyalPlum, DeepIndigoContainer)
                )
            )
            .border(1.5.dp, LuminousGold.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cutoutRadius = 11.dp.toPx()
            val dashY = size.height * 0.62f
            drawCircle(
                color = cutoutColor,
                radius = cutoutRadius,
                center = Offset(0f, dashY)
            )
            drawCircle(
                color = cutoutColor,
                radius = cutoutRadius,
                center = Offset(size.width, dashY)
            )
            drawLine(
                color = LuminousGold.copy(alpha = 0.55f),
                start = Offset(cutoutRadius + 10f, dashY),
                end = Offset(size.width - cutoutRadius - 10f, dashY),
                strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
            )
        }

        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.ConfirmationNumber,
                        contentDescription = null,
                        tint = LuminousGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = LuminousGold
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = RoyalIndigo,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = ticketNumber,
                    style = MaterialTheme.typography.displayMedium.copy(
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = LuminousGold
                )
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.testTag("copy_lottery_number_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy lottery number",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = LuminousGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "VAAAV LUCKY STAR OFFICIAL ENTRY",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = LuminousGold,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    tip: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = tip,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun LuckyDrawSpinDialog(
    strings: AppStrings,
    candidates: List<LotteryTicket>,
    finalWinner: LotteryTicket?,
    prizeAmount: Long,
    onDismiss: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "starSpin")
    val angle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "rotation"
    )
    var rollingNumber by remember { mutableStateOf("VLS-••••••") }

    LaunchedEffect(finalWinner, candidates) {
        if (finalWinner == null && candidates.isNotEmpty()) {
            var idx = 0
            while (true) {
                rollingNumber = candidates[idx % candidates.size].ticketNumber
                idx++
                delay(90)
            }
        }
    }

    Dialog(onDismissRequest = { if (finalWinner != null) onDismiss() }) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = RoyalIndigo),
            border = BorderStroke(2.dp, LuminousGold)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(if (finalWinner != null) LuminousGold else RoyalPlum),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (finalWinner != null) Icons.Rounded.EmojiEvents else Icons.Rounded.Star,
                        contentDescription = null,
                        tint = if (finalWinner != null) RoyalIndigo else LuminousGold,
                        modifier = Modifier
                            .size(40.dp)
                            .rotate(if (finalWinner == null) angle else 0f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = if (finalWinner != null) strings.drawWinnerSuccess else strings.drawingInProgress,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, LuminousGold.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = finalWinner?.ticketNumber ?: rollingNumber,
                        style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 2.sp),
                        color = LuminousGold,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)
                    )
                }

                if (finalWinner != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = finalWinner.ownerName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${strings.prizePool}: ${formatInr(prizeAmount)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = EmeraldWin
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LuminousGold,
                            contentColor = RoyalIndigo
                        ),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("draw_dialog_close_button")
                    ) {
                        Text(strings.confirm, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun ColorPillDot(color: Color = FestiveRuby, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(color)
    )
}
