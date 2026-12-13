package com.signready.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MotionPhotosOn
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.signready.app.ui.theme.AmberContainer
import com.signready.app.ui.theme.BorderOutline
import com.signready.app.ui.theme.InkDark
import com.signready.app.ui.theme.OnAmberContainer
import com.signready.app.ui.theme.OnTealContainer
import com.signready.app.ui.theme.SuccessContainer
import com.signready.app.ui.theme.SuccessGreen
import com.signready.app.ui.theme.TealContainer
import com.signready.app.util.OfflineStatus

@Composable
fun OfflineStatusBadge(
    offlineStatus: OfflineStatus,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val bgColor = if (offlineStatus.isAirplaneModeOn) SuccessContainer else TealContainer
    val fgColor = if (offlineStatus.isAirplaneModeOn) SuccessGreen else OnTealContainer
    val icon = if (offlineStatus.isAirplaneModeOn) {
        Icons.Rounded.AirplanemodeActive
    } else {
        Icons.Rounded.WifiOff
    }

    Surface(
        modifier = modifier,
        color = bgColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, fgColor.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 10.dp else 14.dp,
                vertical = if (compact) 6.dp else 10.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = offlineStatus.badgeTitle,
                tint = fgColor,
                modifier = Modifier.size(if (compact) 16.dp else 20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            if (compact) {
                Text(
                    text = if (offlineStatus.isAirplaneModeOn) "Airplane Mode • Offline" else "Works without internet",
                    style = MaterialTheme.typography.labelMedium,
                    color = fgColor,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = offlineStatus.badgeTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = fgColor
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Private on-device",
                            tint = fgColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = offlineStatus.badgeSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = fgColor.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }
}

@Composable
fun SignTypeChip(
    isDynamic: Boolean,
    requiresTwoHands: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = if (isDynamic) AmberContainer else TealContainer,
            shape = RoundedCornerShape(8.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isDynamic) Icons.Rounded.MotionPhotosOn else Icons.Rounded.PanTool,
                    contentDescription = null,
                    tint = if (isDynamic) OnAmberContainer else OnTealContainer,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isDynamic) "Moving sign" else "Hold steady",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isDynamic) OnAmberContainer else OnTealContainer,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (requiresTwoHands) {
            Surface(
                color = Color(0xFFE0E7FF),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "2 hands",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF1E3A8A),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun StatSummaryCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.heightIn(min = 76.dp),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = InkDark
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
