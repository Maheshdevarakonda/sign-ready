package com.signready.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.signready.app.ui.components.OfflineStatusBadge
import com.signready.app.ui.components.StatSummaryCard
import com.signready.app.ui.theme.BorderOutline
import com.signready.app.ui.theme.InkDark
import com.signready.app.ui.theme.SuccessContainer
import com.signready.app.ui.theme.SuccessGreen
import com.signready.app.ui.theme.TealPrimary
import com.signready.app.ui.viewmodel.ProgressUiState

@Composable
fun HomeScreen(
    progressState: ProgressUiState,
    onStartPractice: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenGame: () -> Unit,
    onOpenSettings: () -> Unit,
    onActivateDemoMode: () -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = progressState.summary
    val avgPercent = (summary.averageAccuracy * 100).toInt()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Sign Ready",
                style = MaterialTheme.typography.headlineLarge,
                color = TealPrimary
            )
            Text(
                text = "Offline Indian Sign Language practice coach for hearing parents and deaf children.",
                style = MaterialTheme.typography.bodyLarge,
                color = InkDark
            )
        }

        // Visible Airplane-Mode / Offline Badge
        OfflineStatusBadge(
            offlineStatus = progressState.offlineStatus,
            modifier = Modifier.fillMaxWidth()
        )

        // Status banner when Demo Mode is loaded
        progressState.statusBanner?.let { banner ->
            Surface(
                color = SuccessContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = SuccessGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = banner,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SuccessGreen,
                        modifier = Modifier.weight(1f),
                        fontWeight = FontWeight.Medium
                    )
                    IconButton(
                        onClick = onDismissBanner,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss message",
                            tint = SuccessGreen
                        )
                    }
                }
            }
        }

        // Primary CTA
        Button(
            onClick = onStartPractice,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Start Practice",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }

        // Progress Summary
        Text(
            text = "Your Family Progress",
            style = MaterialTheme.typography.titleMedium,
            color = InkDark
        )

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
                label = "Avg accuracy",
                value = if (summary.signsPracticed == 0) "--" else "$avgPercent%",
                modifier = Modifier.weight(1f)
            )
            StatSummaryCard(
                label = "Day streak",
                value = "${summary.currentStreakDays}d",
                modifier = Modifier.weight(1f)
            )
        }

        // Quick Navigation Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HomeFeatureButton(
                title = "Progress",
                subtitle = "12 signs & streak",
                icon = Icons.Rounded.BarChart,
                onClick = onOpenProgress,
                modifier = Modifier.weight(1f)
            )
            HomeFeatureButton(
                title = "Family Game",
                subtitle = "Parent & child",
                icon = Icons.Rounded.FamilyRestroom,
                onClick = onOpenGame,
                modifier = Modifier.weight(1f)
            )
        }

        // One-tap Demo Mode & Settings
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onActivateDemoMode,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, TealPrimary)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = TealPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Demo Mode",
                    style = MaterialTheme.typography.labelLarge,
                    color = TealPrimary
                )
            }

            OutlinedButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderOutline)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    tint = InkDark,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkDark
                )
            }
        }

        // Plain-language privacy promise
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, BorderOutline)
        ) {
            Text(
                text = "Privacy promise: Your camera stays on your phone. No video is saved, uploaded, or shared.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(14.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun HomeFeatureButton(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 84.dp),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderOutline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TealPrimary,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = InkDark
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
