package com.masterofpuppets.roadmate.ui

import android.Manifest
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.MultiplePermissionsState
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.masterofpuppets.roadmate.R
import com.masterofpuppets.roadmate.core.Constants
import com.masterofpuppets.roadmate.domain.model.DrivingState
import com.masterofpuppets.roadmate.domain.statemachine.StateMachineState
import com.masterofpuppets.roadmate.ui.theme.RoadMateTheme
import com.masterofpuppets.roadmate.ui.theme.StateDrivingColor
import com.masterofpuppets.roadmate.ui.theme.StateFatigueCriticalColor
import com.masterofpuppets.roadmate.ui.theme.StateFatigueWarningColor
import com.masterofpuppets.roadmate.ui.theme.StateIdleColor
import com.masterofpuppets.roadmate.ui.theme.StateRestBreakColor
import com.masterofpuppets.roadmate.ui.theme.StateTechnicalStopColor
import com.masterofpuppets.roadmate.ui.theme.StateTrafficStopColor
import com.masterofpuppets.roadmate.ui.util.FormatUtils
import com.masterofpuppets.roadmate.ui.viewmodel.DashboardUiState
import com.masterofpuppets.roadmate.ui.viewmodel.DashboardViewModel

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val permissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            listOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.POST_NOTIFICATIONS,
            )
        } else {
            listOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            )
        }
    }
    val permissionsState = rememberMultiplePermissionsState(permissions = permissions)

    DashboardContent(
        uiState = uiState,
        permissionsState = permissionsState,
        onStartService = viewModel::startTracking,
        onStopService = viewModel::stopTracking,
        onStartTrip = viewModel::startTrip,
        onEndTrip = viewModel::endTrip,
        onForceRest = viewModel::forceRest,
        onResetFatigue = viewModel::resetFatigue,
        onDismissAlert = viewModel::dismissFatigueAlert,
        onSnoozeAlert = { viewModel.snoozeFatigueAlert() },
        modifier = modifier,
    )
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun DashboardContent(
    uiState: DashboardUiState,
    permissionsState: MultiplePermissionsState?,
    onStartService: () -> Unit,
    onStopService: () -> Unit,
    onStartTrip: () -> Unit,
    onEndTrip: () -> Unit,
    onForceRest: () -> Unit,
    onResetFatigue: () -> Unit,
    onDismissAlert: () -> Unit,
    onSnoozeAlert: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val state = uiState.stateMachineState
    val isTracking = uiState.isTrackingRunning
    val hasActiveTrip = state.currentTripId != null || uiState.activeTrip != null

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Permissions banner if not granted
        if (permissionsState != null && !permissionsState.allPermissionsGranted) {
            PermissionRequesterCard(
                onRequestPermissions = { permissionsState.launchMultiplePermissionRequest() },
            )
        }

        // Tracking Service Status Header Bar
        TrackingHeaderBar(
            isTrackingRunning = isTracking,
            hasActiveTrip = hasActiveTrip,
            onToggleService = {
                if (isTracking) onStopService() else onStartService()
            },
        )

        // Fatigue Alert Banner (visible when alert is triggered)
        AnimatedVisibility(
            visible = state.isFatigueAlertTriggered,
            enter = slideInVertically() + fadeIn(),
            exit = slideOutVertically() + fadeOut(),
        ) {
            FatigueAlertBanner(
                snoozeMinutes = Constants.DEFAULT_SNOOZE_MINUTES,
                onSnooze = onSnoozeAlert,
            )
        }

        // Snoozed Status Pill / Card
        AnimatedVisibility(
            visible = state.isSnoozed,
            enter = slideInVertically() + fadeIn(),
            exit = slideOutVertically() + fadeOut(),
        ) {
            SnoozeStatusCard(
                snoozeRemainingSeconds = state.snoozeRemainingSeconds,
            )
        }

        // Status Card: Driving State (Driving, Traffic Stop, Technical Stop, Rest Break, Idle)
        DrivingStatusCard(state = state)

        // Large Fatigue Countdown Gauge
        FatigueGaugeCard(
            fatigueRemainingSeconds = state.fatigueRemainingSeconds,
            continuousDrivingSeconds = state.continuousDrivingSeconds,
            isAlertTriggered = state.isFatigueAlertTriggered,
            totalFatigueLimitSeconds = uiState.currentSettings.fatigueWarningMinutes * 60L,
        )

        // Live Telemetry Stats (Speed, Trip Distance, Extra Info)
        LiveTelemetryCard(
            speedKmh = state.currentSpeedKmh,
            tripDistanceMeters = state.totalTripDistanceMeters,
            tripDurationSeconds = state.totalTripDurationSeconds,
            legsCount = state.legsCount,
            stopsCount = state.stopsCount,
        )

        // Quick-Action Overrides (Large, Glove-Friendly Touch Targets)
        QuickActionsGrid(
            hasActiveTrip = hasActiveTrip,
            onStartTrip = onStartTrip,
            onEndTrip = onEndTrip,
            onForceRest = onForceRest,
            onResetFatigue = onResetFatigue,
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun TrackingHeaderBar(
    isTrackingRunning: Boolean,
    hasActiveTrip: Boolean,
    onToggleService: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Pulsing dot indicator for tracking status
                val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                val pulseAlpha by infiniteTransition.animateFloat(
                    initialValue = 0.4f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(800, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                    label = "pulseAlpha",
                )

                val indicatorColor = if (isTrackingRunning) StateDrivingColor else StateIdleColor
                val currentAlpha = if (isTrackingRunning) pulseAlpha else 1f

                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(indicatorColor.copy(alpha = currentAlpha)),
                )

                Column {
                    Text(
                        text = if (isTrackingRunning) {
                            stringResource(R.string.label_tracking_active)
                        } else {
                            stringResource(R.string.label_tracking_stopped)
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isTrackingRunning) StateDrivingColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                    Text(
                        text = if (hasActiveTrip) {
                            stringResource(R.string.label_trip_in_progress)
                        } else {
                            stringResource(R.string.label_no_active_trip)
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }

            FilledTonalButton(
                onClick = onToggleService,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (isTrackingRunning) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = if (isTrackingRunning) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                ),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isTrackingRunning) {
                        stringResource(R.string.action_stop_service)
                    } else {
                        stringResource(R.string.action_start_service)
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
fun PermissionRequesterCard(
    onRequestPermissions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    text = stringResource(R.string.permission_card_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                )
            }

            Text(
                text = stringResource(R.string.permission_card_desc),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f),
                ),
            )

            Button(
                onClick = onRequestPermissions,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(imageVector = Icons.Rounded.NotificationsActive, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.permission_grant_button),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
fun FatigueAlertBanner(
    onSnooze: () -> Unit,
    modifier: Modifier = Modifier,
    snoozeMinutes: Int = Constants.DEFAULT_SNOOZE_MINUTES,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "alertBorder")
    val borderColor by infiniteTransition.animateColor(
        initialValue = StateFatigueCriticalColor.copy(alpha = 0.3f),
        targetValue = StateFatigueCriticalColor,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "alertBorderColor",
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(2.dp, borderColor, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF33090F),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(StateFatigueCriticalColor.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = StateFatigueCriticalColor,
                        modifier = Modifier.size(28.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.fatigue_alert_critical_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFFF8080),
                        ),
                    )
                    Text(
                        text = stringResource(R.string.fatigue_alert_critical_message),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White.copy(alpha = 0.9f),
                        ),
                    )
                }
            }

            // Single prominent, glove-friendly Snooze button
            Button(
                onClick = onSnooze,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StateFatigueWarningColor,
                    contentColor = Color.Black,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Snooze,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_snooze_with_duration, snoozeMinutes),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }
    }
}

@Composable
fun SnoozeStatusCard(
    snoozeRemainingSeconds: Long,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(StateFatigueWarningColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Snooze,
                        contentDescription = null,
                        tint = StateFatigueWarningColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.label_snooze_status),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                    Text(
                        text = stringResource(R.string.label_snooze_countdown),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }

            Text(
                text = FormatUtils.formatDurationHms(snoozeRemainingSeconds),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = StateFatigueWarningColor,
                ),
            )
        }
    }
}

@Composable
fun DrivingStatusCard(
    state: StateMachineState,
    modifier: Modifier = Modifier,
) {
    val (statusColor, icon, titleRes, descRes) = when (state.drivingState) {
        DrivingState.DRIVING -> Quadruple(
            StateDrivingColor,
            Icons.Rounded.DirectionsCar,
            R.string.state_driving,
            R.string.state_desc_driving,
        )
        DrivingState.STOP_TRAFFIC -> Quadruple(
            StateTrafficStopColor,
            Icons.Rounded.Traffic,
            R.string.state_stop_traffic,
            R.string.state_desc_traffic,
        )
        DrivingState.STOP_TECHNICAL -> Quadruple(
            StateTechnicalStopColor,
            Icons.Rounded.Build,
            R.string.state_stop_technical,
            R.string.state_desc_technical,
        )
        DrivingState.STOP_REST -> Quadruple(
            StateRestBreakColor,
            Icons.Rounded.Coffee,
            R.string.state_stop_rest,
            R.string.state_desc_rest,
        )
        DrivingState.IDLE -> Quadruple(
            StateIdleColor,
            Icons.Rounded.Pause,
            R.string.state_idle,
            R.string.state_desc_idle,
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.horizontalGradient(
                listOf(statusColor.copy(alpha = 0.8f), statusColor.copy(alpha = 0.2f)),
            ),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(statusColor.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(32.dp),
                        )
                    }

                    Column {
                        Text(
                            text = stringResource(titleRes).uppercase(),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.2.sp,
                                color = statusColor,
                            ),
                        )
                        Text(
                            text = stringResource(descRes),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // If stopped, show the stop duration timer banner inside status card
            if (state.drivingState != DrivingState.DRIVING && state.drivingState != DrivingState.IDLE) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusColor.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.label_stop_duration),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                            ),
                        )
                        Text(
                            text = FormatUtils.formatDurationHms(state.currentStopDurationSeconds),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                color = statusColor,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FatigueGaugeCard(
    fatigueRemainingSeconds: Long,
    continuousDrivingSeconds: Long,
    isAlertTriggered: Boolean,
    totalFatigueLimitSeconds: Long,
    modifier: Modifier = Modifier,
) {
    val totalLimit = if (totalFatigueLimitSeconds > 0) totalFatigueLimitSeconds.toFloat() else 7200f
    val remaining = fatigueRemainingSeconds.toFloat().coerceIn(0f, totalLimit)
    val progress = ((totalLimit - remaining) / totalLimit).coerceIn(0f, 1f)

    val gaugeColor = when {
        isAlertTriggered || fatigueRemainingSeconds <= 0 -> StateFatigueCriticalColor
        fatigueRemainingSeconds <= 1800 -> StateFatigueWarningColor // < 30 min
        else -> StateDrivingColor
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.label_time_to_rest).uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )

            // Large Circular Gauge
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(220.dp),
            ) {
                val trackColor = MaterialTheme.colorScheme.surfaceVariant

                Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    val strokeWidth = 18.dp.toPx()
                    // Background track
                    drawArc(
                        color = trackColor,
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                    // Active progress
                    val sweep = 270f * progress
                    if (sweep > 0f) {
                        drawArc(
                            color = gaugeColor,
                            startAngle = 135f,
                            sweepAngle = sweep,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    if (isAlertTriggered || fatigueRemainingSeconds <= 0) {
                        Text(
                            text = stringResource(R.string.label_overtime),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Black,
                                color = StateFatigueCriticalColor,
                                letterSpacing = 1.5.sp,
                            ),
                        )
                    }

                    Text(
                        text = FormatUtils.formatDurationHms(fatigueRemainingSeconds),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = gaugeColor,
                        ),
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = stringResource(R.string.label_fatigue_countdown),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
            }

            // Elapsed continuous driving time metric
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.label_continuous_driving),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                        )
                    }

                    Text(
                        text = FormatUtils.formatDurationHms(continuousDrivingSeconds),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
fun LiveTelemetryCard(
    speedKmh: Double,
    tripDistanceMeters: Double,
    tripDurationSeconds: Long,
    legsCount: Int,
    stopsCount: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Speed Display (Gigantic High-Contrast for Motorcycle/Car dash)
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(R.string.label_current_speed).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = FormatUtils.formatSpeed(speedKmh),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.secondary,
                        ),
                    )

                    Text(
                        text = stringResource(R.string.label_speed_unit_kmh),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f),
                        ),
                    )
                }
            }

            // Distance & Trip Stats Display
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(R.string.label_total_distance).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = FormatUtils.formatDistanceKm(tripDistanceMeters),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.primary,
                        ),
                    )

                    Text(
                        text = stringResource(R.string.unit_km),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                        ),
                    )
                }
            }
        }

        // Secondary Telemetry Row: Trip Duration & Leg / Stop Count
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = FormatUtils.formatDurationCompact(tripDurationSeconds),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Route,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.history_trip_legs_format, legsCount) +
                                " • " + stringResource(R.string.history_trip_stops_format, stopsCount),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
fun QuickActionsGrid(
    hasActiveTrip: Boolean,
    onStartTrip: () -> Unit,
    onEndTrip: () -> Unit,
    onForceRest: () -> Unit,
    onResetFatigue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Row 1: Start / End Trip (Primary Action)
        Button(
            onClick = {
                if (hasActiveTrip) onEndTrip() else onStartTrip()
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (hasActiveTrip) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                },
                contentColor = if (hasActiveTrip) {
                    MaterialTheme.colorScheme.onError
                } else {
                    MaterialTheme.colorScheme.onPrimary
                },
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
        ) {
            Icon(
                imageVector = if (hasActiveTrip) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(26.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (hasActiveTrip) {
                    stringResource(R.string.action_end_trip)
                } else {
                    stringResource(R.string.action_start_trip)
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
            )
        }

        // Row 2: Force Rest & Reset Fatigue Overrides
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onForceRest,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StateRestBreakColor,
                    contentColor = Color.Black,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Coffee,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_force_rest),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            FilledTonalButton(
                onClick = onResetFatigue,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_reset_fatigue),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
)

@OptIn(ExperimentalPermissionsApi::class)
@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun DashboardPreview() {
    RoadMateTheme(darkTheme = true) {
        DashboardContent(
            uiState = DashboardUiState(
                stateMachineState = StateMachineState(
                    drivingState = DrivingState.DRIVING,
                    currentSpeedKmh = 68.5,
                    totalTripDistanceMeters = 42300.0,
                    continuousDrivingSeconds = 3600L,
                    fatigueRemainingSeconds = 3600L,
                    currentTripId = 1L,
                ),
                isTrackingRunning = true,
            ),
            permissionsState = null,
            onStartService = {},
            onStopService = {},
            onStartTrip = {},
            onEndTrip = {},
            onForceRest = {},
            onResetFatigue = {},
            onDismissAlert = {},
            onSnoozeAlert = {},
        )
    }
}
