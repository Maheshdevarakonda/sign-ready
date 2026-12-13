package com.signready.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.signready.app.ui.components.SignTypeChip
import com.signready.app.ui.theme.BorderOutline
import com.signready.app.ui.theme.InkDark
import com.signready.app.ui.theme.RetryContainer
import com.signready.app.ui.theme.RetryOrange
import com.signready.app.ui.theme.SuccessContainer
import com.signready.app.ui.theme.SuccessGreen
import com.signready.app.ui.theme.TealContainer
import com.signready.app.ui.theme.TealPrimary
import com.signready.app.ui.viewmodel.GameUiState

@Composable
fun GameScreen(
    uiState: GameUiState,
    onSelectOption: (String) -> Unit,
    onNextRound: () -> Unit,
    onToggleChildGuide: () -> Unit,
    onToggleTimer: () -> Unit,
    onResetGame: () -> Unit,
    modifier: Modifier = Modifier
) {
    val round = uiState.currentRound

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Family Practice Game",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TealPrimary
                )
                Text(
                    text = "Child signs the word • Parent guesses",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            OutlinedButton(
                onClick = onResetGame,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reset")
            }
        }

        // Player Scoreboard + Optional 45s Timer (<= 60s)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScoreBadge(
                label = "Child Score",
                score = uiState.childScore,
                modifier = Modifier.weight(1f)
            )
            ScoreBadge(
                label = "Parent Score",
                score = uiState.parentScore,
                modifier = Modifier.weight(1f)
            )
            Surface(
                onClick = onToggleTimer,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 72.dp),
                color = if (uiState.isTimerRunning) TealContainer else MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (uiState.isTimerRunning) TealPrimary else BorderOutline)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (uiState.isTimerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = TealPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${uiState.secondsRemaining}s",
                            style = MaterialTheme.typography.titleLarge,
                            color = TealPrimary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (uiState.isTimerRunning) "Tap pause" else "45s timer",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (uiState.isRoundComplete) {
            Surface(
                color = TealContainer,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Time is up! Great team practice (${uiState.roundsPlayed} rounds played). Tap the timer or Next Word to keep playing.",
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkDark,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        if (round == null) return@Column

        // Step 1: Child Prompt Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, BorderOutline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "1. Child signs this word:",
                        style = MaterialTheme.typography.titleMedium,
                        color = TealPrimary
                    )
                    OutlinedButton(
                        onClick = onToggleChildGuide,
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.showChildGuide) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (uiState.showChildGuide) "Hide" else "Show")
                    }
                }

                if (uiState.showChildGuide) {
                    Text(
                        text = round.targetSign.displayName,
                        style = MaterialTheme.typography.headlineLarge,
                        color = InkDark
                    )
                    SignTypeChip(
                        isDynamic = round.targetSign.isDynamic,
                        requiresTwoHands = round.targetSign.requiresTwoHands
                    )
                    Text(
                        text = round.targetSign.description,
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Text(
                        text = "Word hidden from parent! Tap Show if the child needs another look.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // Step 2: Parent 4-option Guess Card
        Text(
            text = "2. Parent picks the sign:",
            style = MaterialTheme.typography.titleMedium,
            color = InkDark
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            round.options.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { option ->
                        val answered = round.selectedOptionId != null
                        val isSelected = round.selectedOptionId == option.id
                        val isTarget = option.id == round.targetSign.id

                        val bg = when {
                            !answered -> MaterialTheme.colorScheme.surface
                            isTarget -> SuccessContainer
                            isSelected && !isTarget -> RetryContainer
                            else -> MaterialTheme.colorScheme.surface
                        }
                        val borderCol = when {
                            !answered -> BorderOutline
                            isTarget -> SuccessGreen
                            isSelected && !isTarget -> RetryOrange
                            else -> BorderOutline
                        }
                        val textCol = when {
                            !answered -> InkDark
                            isTarget -> SuccessGreen
                            isSelected && !isTarget -> RetryOrange
                            else -> InkDark
                        }

                        Surface(
                            onClick = { onSelectOption(option.id) },
                            enabled = !answered,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 58.dp),
                            color = bg,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, borderCol)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (answered && (isTarget || isSelected)) {
                                    Icon(
                                        imageVector = if (isTarget) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = textCol,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(
                                    text = option.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = textCol
                                )
                            }
                        }
                    }
                }
            }
        }

        if (round.selectedOptionId != null) {
            val isCorrect = round.isCorrect == true
            Surface(
                color = if (isCorrect) SuccessContainer else RetryContainer,
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                        contentDescription = null,
                        tint = if (isCorrect) SuccessGreen else RetryOrange
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isCorrect) {
                            "Great teamwork! Both players earned a point."
                        } else {
                            "Close! The sign was ${round.targetSign.displayName}. Tip: ${round.targetSign.correctiveTip}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isCorrect) SuccessGreen else RetryOrange,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Button(
                onClick = onNextRound,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
            ) {
                Text("Next Word", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimary)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.Rounded.SkipNext, contentDescription = null)
            }
        }
    }
}

@Composable
private fun ScoreBadge(
    label: String,
    score: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.heightIn(min = 72.dp),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderOutline)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = score.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = InkDark
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
