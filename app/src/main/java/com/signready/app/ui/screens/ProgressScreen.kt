package com.signready.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.signready.app.ui.components.SignTypeChip
import com.signready.app.ui.components.StatSummaryCard
import com.signready.app.ui.theme.AmberSecondary
import com.signready.app.ui.theme.BorderOutline
import com.signready.app.ui.theme.InkDark
import com.signready.app.ui.theme.InkMuted
import com.signready.app.ui.theme.SuccessContainer
import com.signready.app.ui.theme.SuccessGreen
import com.signready.app.ui.theme.TealContainer
import com.signready.app.ui.theme.TealPrimary
import com.signready.app.ui.viewmodel.ProgressUiState
import com.signready.app.ui.viewmodel.SignProgressRow
import com.signready.app.ui.viewmodel.StreakDayCell

@Composable
fun ProgressScreen(
    uiState: ProgressUiState,
    onPracticeSign: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = uiState.summary

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Practice Progress",
            style = MaterialTheme.typography.headlineLarge,
            color = TealPrimary
        )

        // Summary Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatSummaryCard(
                label = "Signs practiced",
                value = "${summary.signsPracticed}/${summary.totalSigns}",
                modifier = Modifier.weight(1f)
            )
            StatSummaryCard(
                label = "Current streak",
                value = "${summary.currentStreakDays}d",
                modifier = Modifier.weight(1f)
            )
            StatSummaryCard(
                label = "Practice time",
                value = formatDuration(summary.totalPracticeMs),
                modifier = Modifier.weight(1f)
            )
        }

        // Streak Calendar Card (14 days)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, BorderOutline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = TealPrimary
                    )
                    Text(
                        text = "14-Day Streak Calendar",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                val firstWeek = uiState.streakCalendar.take(7)
                val secondWeek = uiState.streakCalendar.drop(7)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CalendarWeekRow(firstWeek)
                    CalendarWeekRow(secondWeek)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = InkMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Total local practice time: ${formatDurationLong(summary.totalPracticeMs)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // Per-sign accuracy list
        Text(
            text = "All 12 Practice Signs",
            style = MaterialTheme.typography.titleLarge,
            color = InkDark
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            uiState.signRows.forEach { row ->
                SignProgressCard(
                    row = row,
                    onClick = { onPracticeSign(row.sign.id) }
                )
            }
        }
    }
}

@Composable
private fun CalendarWeekRow(days: List<StreakDayCell>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        days.forEach { cell ->
            val practiced = cell.sessionsCompleted > 0
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp),
                color = when {
                    practiced -> SuccessContainer
                    cell.isToday -> TealContainer
                    else -> MaterialTheme.colorScheme.background
                },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    width = if (cell.isToday) 1.5.dp else 1.dp,
                    color = if (cell.isToday) TealPrimary else BorderOutline
                )
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = cell.dayShort,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                    Text(
                        text = cell.dayNumber,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (practiced) SuccessGreen else InkDark
                    )
                    if (practiced) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "${cell.sessionsCompleted} sessions",
                            tint = SuccessGreen,
                            modifier = Modifier.size(14.dp)
                        )
                    } else {
                        Box(modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SignProgressCard(
    row: SignProgressRow,
    onClick: () -> Unit
) {
    val pct = (row.bestAccuracy * 100).toInt()
    val statusIcon = when {
        row.attemptCount == 0 -> Icons.Rounded.RadioButtonUnchecked
        pct >= 75 -> Icons.Rounded.CheckCircle
        else -> Icons.AutoMirrored.Rounded.TrendingUp
    }
    val statusColor = when {
        row.attemptCount == 0 -> InkMuted
        pct >= 75 -> SuccessGreen
        else -> AmberSecondary
    }
    val statusLabel = when {
        row.attemptCount == 0 -> "Not tried yet"
        pct >= 75 -> "Best $pct%"
        else -> "Best $pct%"
    }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderOutline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = row.sign.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = InkDark
                    )
                    SignTypeChip(
                        isDynamic = row.sign.isDynamic,
                        requiresTwoHands = row.sign.requiresTwoHands
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = statusColor
                        )
                        Text(
                            text = "${row.attemptCount} ${if (row.attemptCount == 1) "try" else "tries"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (row.attemptCount > 0) {
                LinearProgressIndicator(
                    progress = { row.bestAccuracy.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp),
                    color = statusColor,
                    trackColor = BorderOutline
                )
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).toInt()
    if (totalSec < 60) return "${totalSec}s"
    val mins = totalSec / 60
    return "${mins}m"
}

private fun formatDurationLong(ms: Long): String {
    val totalSec = (ms / 1000L).toInt()
    val mins = totalSec / 60
    val secs = totalSec % 60
    return if (mins == 0) "$secs seconds" else "$mins min $secs sec"
}
