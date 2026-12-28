package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ThemeMode
import com.example.data.model.HealthStatus
import com.example.data.model.ServiceRequestStatus
import com.example.ui.theme.AmberPending
import com.example.ui.theme.AmberPendingBg
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonAlertBg
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.EmeraldGoBg
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.SkyInfoBg
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.VioletAccentBg
import com.example.util.LocationHelper
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun StatusPill(statusRaw: String, modifier: Modifier = Modifier) {
    val status = ServiceRequestStatus.fromApi(statusRaw)
    val (bg, fg) = when (status) {
        ServiceRequestStatus.PENDING -> AmberPendingBg to AmberPending
        ServiceRequestStatus.ACCEPTED -> SkyInfoBg to SkyInfo
        ServiceRequestStatus.ON_THE_WAY -> VioletAccentBg to VioletAccent
        ServiceRequestStatus.ARRIVED -> SkyInfoBg to SkyInfo
        ServiceRequestStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
        ServiceRequestStatus.COMPLETED -> EmeraldGoBg to EmeraldGo
        ServiceRequestStatus.CANCELLED, ServiceRequestStatus.REJECTED -> CrimsonAlertBg to CrimsonAlert
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(100.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = status.displayLabel.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun GenericStatusPill(label: String, isPositive: Boolean, isWarning: Boolean = false) {
    val (bg, fg) = when {
        isPositive -> EmeraldGoBg to EmeraldGo
        isWarning -> AmberPendingBg to AmberPending
        else -> CrimsonAlertBg to CrimsonAlert
    }
    Surface(color = bg, shape = RoundedCornerShape(100.dp)) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

//@Composable
//fun HealthBadge(
//    healthStatus: HealthStatus?,
//    isChecking: Boolean,
//    onClick: () -> Unit,
//    modifier: Modifier = Modifier
//) {
//    val isHealthy = healthStatus?.isHealthy == true
//    val tint = when {
//        isChecking -> MaterialTheme.colorScheme.onSurfaceVariant
//        healthStatus == null -> MaterialTheme.colorScheme.onSurfaceVariant
//        isHealthy -> EmeraldGo
//        else -> CrimsonAlert
//    }
//    val label = when {
//        isChecking -> "Checking..."
//        healthStatus == null -> "API"
//        isHealthy -> "API Live"
//        else -> "API Offline"
//    }
//
//    Surface(
//        onClick = onClick,
//        shape = RoundedCornerShape(100.dp),
//        color = tint.copy(alpha = 0.12f),
//        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
//        modifier = modifier
//            .minimumInteractiveComponentSize()
//            .testTag("server_health_badge")
//    ) {
//        Row(
//            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
//            verticalAlignment = Alignment.CenterVertically,
//            horizontalArrangement = Arrangement.spacedBy(6.dp)
//        ) {
//            if (isChecking) {
//                CircularProgressIndicator(
//                    modifier = Modifier.size(12.dp),
//                    strokeWidth = 2.dp,
//                    color = tint
//                )
//            } else {
//                Icon(
//                    imageVector = if (isHealthy) Icons.Outlined.CheckCircle else Icons.Outlined.CloudOff,
//                    contentDescription = null,
//                    tint = tint,
//                    modifier = Modifier.size(14.dp)
//                )
//            }
//            Text(
//                text = label,
//                style = MaterialTheme.typography.labelSmall,
//                color = tint,
//                fontWeight = FontWeight.Bold,
//                maxLines = 1,
//                softWrap = false
//            )
//        }
//    }
//}

@Composable
fun InlineBanner(
    message: String?,
    isError: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(visible = !message.isNullOrBlank()) {
        val bg = if (isError) MaterialTheme.colorScheme.errorContainer else EmeraldGoBg
        val fg = if (isError) MaterialTheme.colorScheme.error else EmeraldGo
        Surface(
            color = bg,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
            modifier = modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isError) Icons.Outlined.ErrorOutline else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = message.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = fg,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss message",
                        tint = fg,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun KpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun EmptyStatePanel(
    title: String,
    subtitle: String,
    imageRes: Int? = null,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (imageRes != null) {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(imageRes)
                } else null
                AsyncImage(
                    model = imageRes,
                    contentDescription = title,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Spacer(Modifier.height(16.dp))
            } else if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun RequestTimelineStepper(currentStatusRaw: String, modifier: Modifier = Modifier) {
    val status = ServiceRequestStatus.fromApi(currentStatusRaw)
    val steps = listOf(
        ServiceRequestStatus.PENDING to "Requested",
        ServiceRequestStatus.ACCEPTED to "Accepted",
        ServiceRequestStatus.ON_THE_WAY to "En Route",
        ServiceRequestStatus.ARRIVED to "Arrived",
        ServiceRequestStatus.IN_PROGRESS to "Repair",
        ServiceRequestStatus.COMPLETED to "Done"
    )
    val isTerminated = status == ServiceRequestStatus.CANCELLED || status == ServiceRequestStatus.REJECTED
    val activeIdx = steps.indexOfFirst { it.first == status }.takeIf { it >= 0 } ?: 0

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            steps.forEachIndexed { idx, _ ->
                val isReached = !isTerminated && idx <= activeIdx
                val dotColor = when {
                    isTerminated -> CrimsonAlert.copy(alpha = 0.45f)
                    isReached -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outline
                }
                Box(
                    modifier = Modifier
                        .size(if (idx == activeIdx && !isTerminated) 14.dp else 10.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                if (idx < steps.lastIndex) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.5.dp)
                            .background(
                                if (!isTerminated && idx < activeIdx) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline
                                }
                            )
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            steps.forEachIndexed { idx, pair ->
                val highlight = !isTerminated && idx == activeIdx
                Text(
                    text = pair.second,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (highlight) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun LiveDispatchRadarCanvas(
    customerLat: Double,
    customerLng: Double,
    providerLat: Double?,
    providerLng: Double?,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val emerald = EmeraldGo
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
    val gridColor = MaterialTheme.colorScheme.outline

    val distanceKm = if (providerLat != null && providerLng != null) {
        LocationHelper.haversineKm(customerLat, customerLng, providerLat, providerLng)
    } else null

    Surface(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        color = surfaceColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = (size.minDimension / 2f) - 18f

                    // Subtle grid background
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(primary.copy(alpha = 0.08f), Color.Transparent),
                            center = center,
                            radius = maxRadius * 1.4f
                        )
                    )

                    listOf(0.33f, 0.66f, 1.0f).forEach { fraction ->
                        drawCircle(
                            color = gridColor,
                            radius = maxRadius * fraction,
                            center = center,
                            style = Stroke(width = 1.5f)
                        )
                    }

                    // Crosshairs
                    drawLine(
                        color = gridColor.copy(alpha = 0.7f),
                        start = Offset(center.x, 12f),
                        end = Offset(center.x, size.height - 12f),
                        strokeWidth = 1f
                    )
                    drawLine(
                        color = gridColor.copy(alpha = 0.7f),
                        start = Offset(12f, center.y),
                        end = Offset(size.width - 12f, center.y),
                        strokeWidth = 1f
                    )

                    // Customer pin at center
                    drawCircle(
                        color = primary.copy(alpha = 0.2f),
                        radius = 22f,
                        center = center
                    )
                    drawCircle(
                        color = primary,
                        radius = 9f,
                        center = center
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 3.5f,
                        center = center
                    )

                    // Provider pin relative vector
                    if (providerLat != null && providerLng != null && distanceKm != null) {
                        val dLat = providerLat - customerLat
                        val dLng = providerLng - customerLng
                        val angle = kotlin.math.atan2(-dLat, dLng)
                        val clampedFrac = (distanceKm / 12.0).coerceIn(0.2, 0.9)
                        val px = center.x + (cos(angle) * maxRadius * clampedFrac).toFloat()
                        val py = center.y + (sin(angle) * maxRadius * clampedFrac).toFloat()
                        val providerPoint = Offset(px, py)

                        drawLine(
                            color = emerald,
                            start = center,
                            end = providerPoint,
                            strokeWidth = 4f,
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                        drawCircle(
                            color = emerald.copy(alpha = 0.24f),
                            radius = 20f,
                            center = providerPoint
                        )
                        drawCircle(
                            color = emerald,
                            radius = 8.5f,
                            center = providerPoint
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 3f,
                            center = providerPoint
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (distanceKm != null) {
                            "Mechanic ${LocationHelper.formatDistance(distanceKm)} away"
                        } else {
                            "Waiting for mechanic GPS ping"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${LocationHelper.formatCoord(customerLat)}, ${LocationHelper.formatCoord(customerLng)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (providerLat != null && providerLng != null) {
                    GenericStatusPill("Live GPS", isPositive = true)
                } else {
                    GenericStatusPill("Standby", isPositive = false, isWarning = true)
                }
            }
        }
    }
}

@Composable
fun InteractiveStarRating(
    rating: Int,
    onRatingSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..5) {
            IconButton(
                onClick = { onRatingSelected(i) },
                modifier = Modifier.testTag("star_rating_$i")
            ) {
                Icon(
                    imageVector = if (i <= rating) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                    contentDescription = "Rate $i stars",
                    tint = if (i <= rating) AmberPending else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerSettingsBottomSheet(
    currentBaseUrl: String,
    healthStatus: HealthStatus?,
    isCheckingHealth: Boolean,
    healthError: String?,
    themeMode: ThemeMode,
    onDismiss: () -> Unit,
    onSaveUrl: (String) -> Unit,
    onCheckHealth: (String) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit
) {
//    var urlInput by remember(currentBaseUrl) { mutableStateOf(currentBaseUrl) }
//
//    ModalBottomSheet(onDismissRequest = onDismiss) {
//        Column(
//            modifier = Modifier
//                .fillMaxWidth()
//                .padding(horizontal = 20.dp)
//                .padding(bottom = 28.dp)
//        ) {
//            Row(
//                verticalAlignment = Alignment.CenterVertically,
//                horizontalArrangement = Arrangement.spacedBy(10.dp)
//            ) {
//                Icon(
//                    imageVector = Icons.Rounded.SettingsEthernet,
//                    contentDescription = null,
//                    tint = MaterialTheme.colorScheme.primary
//                )
//                Text(
//                    text = "Server & Appearance",
//                    style = MaterialTheme.typography.headlineMedium
//                )
//            }
//            Spacer(Modifier.height(6.dp))
//            Text(
//                text = "Point the app to your live RoadSide Fix FastAPI server. Use 10.0.2.2:8000 for local emulator testing or your HTTPS deployment URL.",
//                style = MaterialTheme.typography.bodySmall,
//                color = MaterialTheme.colorScheme.onSurfaceVariant
//            )
//            Spacer(Modifier.height(14.dp))
//
//            OutlinedTextField(
//                value = urlInput,
//                onValueChange = { urlInput = it },
//                label = { Text("API Base URL") },
//                placeholder = { Text("https://your-api.example.com/") },
//                singleLine = true,
//                modifier = Modifier
//                    .fillMaxWidth()
//                    .testTag("server_url_input")
//            )
//            Spacer(Modifier.height(10.dp))
//
//            Row(
//                modifier = Modifier.fillMaxWidth(),
//                horizontalArrangement = Arrangement.spacedBy(10.dp),
//                verticalAlignment = Alignment.CenterVertically
//            ) {
//                OutlinedButton(
//                    onClick = { onCheckHealth(urlInput) },
//                    enabled = !isCheckingHealth,
//                    modifier = Modifier
//                        .weight(1f)
//                        .testTag("test_health_button")
//                ) {
//                    if (isCheckingHealth) {
//                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
//                    } else {
//                        Text("Check Health")
//                    }
//                }
//                Button(
//                    onClick = {
//                        onSaveUrl(urlInput)
//                        onDismiss()
//                    },
//                    modifier = Modifier
//                        .weight(1f)
//                        .testTag("save_server_url_button")
//                ) {
//                    Text("Save URL")
//                }
//            }
//
//            if (healthStatus != null || healthError != null) {
//                Spacer(Modifier.height(10.dp))
//                val ok = healthStatus?.isHealthy == true && healthError == null
//                Surface(
//                    color = if (ok) EmeraldGoBg else CrimsonAlertBg,
//                    shape = RoundedCornerShape(10.dp),
//                    modifier = Modifier.fillMaxWidth()
//                ) {
//                    Text(
//                        text = if (ok) {
//                            "Connected: ${healthStatus?.summary ?: "Healthy"}"
//                        } else {
//                            "Unreachable: ${healthError ?: "Check server URL and network"}"
//                        },
//                        style = MaterialTheme.typography.bodySmall,
//                        color = if (ok) EmeraldGo else CrimsonAlert,
//                        modifier = Modifier.padding(12.dp)
//                    )
//                }
//            }
//
//            Spacer(Modifier.height(20.dp))
//            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Spacer(Modifier.height(16.dp))

            Text(
                text = "Appearance",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = themeMode == mode,
                        onClick = { onSelectTheme(mode) },
                        label = { Text(mode.label, maxLines = 1, softWrap = false) },
                        leadingIcon = {
                            Icon(
                                imageVector = when (mode) {
                                    ThemeMode.LIGHT -> Icons.Outlined.LightMode
                                    ThemeMode.DARK -> Icons.Outlined.DarkMode
                                    ThemeMode.SYSTEM -> Icons.Outlined.Settings
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }
        }
//    }
//}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun BrandIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun SettingsActionRow(
    onOpenSettings: () -> Unit,
    healthStatus: HealthStatus?,
    isCheckingHealth: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
//        HealthBadge(
//            healthStatus = healthStatus,
//            isChecking = isCheckingHealth,
//            onClick = onOpenSettings
//        )
        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier.testTag("settings_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = stringResource(R.string.cd_settings),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun DestructiveOutlinedButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.6f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAlert),
        modifier = modifier
    ) {
        Text(label, maxLines = 1, softWrap = false)
    }
}

@Composable
fun DetailInfoRow(label: String, value: String, mono: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.4f)
        )
        Text(
            text = value,
            style = if (mono) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.6f)
        )
    }
}

@Composable
fun ProfileAvatarBadge(name: String, modifier: Modifier = Modifier) {
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "R"
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondary)
            .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}
