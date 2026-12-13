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
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.signready.app.ui.theme.AmberContainer
import com.signready.app.ui.theme.BorderOutline
import com.signready.app.ui.theme.InkDark
import com.signready.app.ui.theme.OnAmberContainer
import com.signready.app.ui.theme.RetryContainer
import com.signready.app.ui.theme.RetryOrange
import com.signready.app.ui.theme.SuccessContainer
import com.signready.app.ui.theme.SuccessGreen
import com.signready.app.ui.theme.TealPrimary
import com.signready.app.ui.viewmodel.PracticeOutcome

@Composable
fun ResultScreen(
    outcome: PracticeOutcome?,
    onPracticeAgain: () -> Unit,
    onChooseAnotherSign: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Practice Result",
            style = MaterialTheme.typography.headlineLarge,
            color = TealPrimary
        )

        if (outcome == null) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, BorderOutline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "No practice attempt yet.",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Complete a 1.5-second sign on the Practice screen to see your feedback and coaching tip.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = onPracticeAgain,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                    ) {
                        Text("Go to Practice")
                    }
                }
            }
            return@Column
        }

        val scorePercent = (outcome.confidence * 100).toInt()
        val containerColor = when {
            outcome.isUnsure -> AmberContainer
            outcome.isMatch -> SuccessContainer
            else -> RetryContainer
        }
        val accentColor = when {
            outcome.isUnsure -> OnAmberContainer
            outcome.isMatch -> SuccessGreen
            else -> RetryOrange
        }
        val icon = when {
            outcome.isUnsure -> Icons.AutoMirrored.Rounded.HelpOutline
            outcome.isMatch -> Icons.Rounded.CheckCircle
            else -> Icons.Rounded.SwapHoriz
        }
        val titleText = when {
            outcome.isUnsure -> "Not sure, try again"
            outcome.isMatch && scorePercent >= 75 -> "Well done! Clear ${outcome.targetSign.displayName}"
            outcome.isMatch -> "Close match for ${outcome.targetSign.displayName}"
            else -> "Looked more like ${outcome.predictedSign?.displayName ?: "another sign"}"
        }

        // Large Feedback Banner (icon + text, not color alone)
        Surface(
            color = containerColor,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.headlineMedium,
                        color = accentColor
                    )
                }

                Text(
                    text = "Target sign: ${outcome.targetSign.displayName}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = accentColor,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Accuracy Score Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, BorderOutline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Accuracy score",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (outcome.isUnsure) "Unsure ($scorePercent%)" else "$scorePercent%",
                        style = MaterialTheme.typography.headlineMedium,
                        color = accentColor
                    )
                }
                LinearProgressIndicator(
                    progress = { outcome.confidence.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp),
                    color = accentColor,
                    trackColor = BorderOutline
                )
            }
        }

        // One Corrective Tip Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, BorderOutline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lightbulb,
                    contentDescription = null,
                    tint = TealPrimary,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "One tip for next time",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkDark
                    )
                    Text(
                        text = outcome.correctiveCue,
                        style = MaterialTheme.typography.bodyLarge,
                        color = InkDark
                    )
                    Text(
                        text = "Remember: ${outcome.targetSign.correctiveTip}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        if (!outcome.isUnsure && outcome.top3.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, BorderOutline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Closest matches",
                        style = MaterialTheme.typography.titleMedium
                    )
                    outcome.top3.forEachIndexed { idx, (sign, score) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${idx + 1}. ${sign.displayName}",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = "${(score * 100).toInt()}%",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Action buttons
        Button(
            onClick = onPracticeAgain,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Practice again", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimary)
        }

        OutlinedButton(
            onClick = onChooseAnotherSign,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, TealPrimary)
        ) {
            Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = TealPrimary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Choose another sign", style = MaterialTheme.typography.titleMedium, color = TealPrimary)
        }
    }
}
