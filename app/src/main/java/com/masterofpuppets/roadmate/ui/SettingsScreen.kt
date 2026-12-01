package com.masterofpuppets.roadmate.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoMode
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocationSearching
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masterofpuppets.roadmate.R
import com.masterofpuppets.roadmate.domain.model.OverlayShape
import com.masterofpuppets.roadmate.domain.model.UserSettings
import com.masterofpuppets.roadmate.ui.theme.RoadMateTheme
import com.masterofpuppets.roadmate.ui.theme.StateDrivingColor
import com.masterofpuppets.roadmate.ui.theme.StateFatigueCriticalColor
import com.masterofpuppets.roadmate.ui.theme.StateRestBreakColor
import com.masterofpuppets.roadmate.ui.theme.StateTechnicalStopColor
import com.masterofpuppets.roadmate.ui.theme.StateTrafficStopColor
import com.masterofpuppets.roadmate.ui.viewmodel.SettingsViewModel
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.userSettings.collectAsStateWithLifecycle()
    var showResetDialog by remember { mutableStateOf(false) }

    SettingsContent(
        settings = settings,
        onFatigueLimitChange = viewModel::updateFatigueLimit,
        onTrafficStopThresholdChange = viewModel::updateTrafficStopThreshold,
        onTechnicalStopThresholdChange = viewModel::updateTechnicalStopThreshold,
        onRestStopThresholdChange = viewModel::updateRestStopThreshold,
        onGpsHeartbeatChange = viewModel::updateHeartbeatInterval,
        onSpeedThresholdChange = viewModel::updateSpeedThreshold,
        onVoiceAlertsChange = viewModel::updateVoiceAlerts,
        onAutoStartChange = viewModel::updateAutoStart,
        onOverlaySizeScaleChange = viewModel::updateOverlaySizeScale,
        onOverlayShapeChange = viewModel::updateOverlayShape,
        onRequestResetDefaults = { showResetDialog = true },
        modifier = modifier,
    )

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Restore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.settings_reset_confirm_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
            },
            text = {
                Text(text = stringResource(R.string.settings_reset_confirm_desc))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetToDefaults()
                        showResetDialog = false
                    },
                ) {
                    Text(
                        text = stringResource(R.string.action_confirm),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
fun SettingsContent(
    settings: UserSettings,
    onFatigueLimitChange: (Int) -> Unit,
    onTrafficStopThresholdChange: (Long) -> Unit,
    onTechnicalStopThresholdChange: (Long) -> Unit,
    onRestStopThresholdChange: (Long) -> Unit,
    onGpsHeartbeatChange: (Int) -> Unit,
    onSpeedThresholdChange: (Double) -> Unit,
    onVoiceAlertsChange: (Boolean) -> Unit,
    onAutoStartChange: (Boolean) -> Unit,
    onOverlaySizeScaleChange: (Int) -> Unit,
    onOverlayShapeChange: (OverlayShape) -> Unit,
    onRequestResetDefaults: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onBackground,
            ),
        )

        // Section 1: Driving & Fatigue Thresholds
        Text(
            text = stringResource(R.string.settings_section_thresholds).uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.secondary,
            ),
        )

        // Fatigue Warning Interval
        SettingSliderCard(
            title = stringResource(R.string.settings_fatigue_warning_interval),
            summary = stringResource(R.string.settings_fatigue_warning_interval_summary, settings.fatigueWarningMinutes),
            valueText = "${settings.fatigueWarningMinutes} min (${String.format(Locale.getDefault(), "%.1f", settings.fatigueWarningMinutes / 60.0)} hrs)",
            icon = Icons.Rounded.Timer,
            iconColor = StateFatigueCriticalColor,
            value = settings.fatigueWarningMinutes.toFloat(),
            valueRange = 60f..240f,
            steps = 11, // step 15 min
            onValueChange = { onFatigueLimitChange(it.roundToInt()) },
        )

        // Traffic Stop Threshold
        val trafficSec = settings.trafficStopThresholdSeconds
        SettingSliderCard(
            title = stringResource(R.string.settings_traffic_stop_threshold),
            summary = stringResource(R.string.settings_traffic_stop_threshold_summary, trafficSec),
            valueText = "$trafficSec sec (${String.format(Locale.getDefault(), "%.1f", trafficSec / 60.0)} min)",
            icon = Icons.Rounded.Traffic,
            iconColor = StateTrafficStopColor,
            value = trafficSec.toFloat(),
            valueRange = 30f..300f,
            steps = 8, // step 30s
            onValueChange = { onTrafficStopThresholdChange(it.roundToLong()) },
        )

        // Technical / Short Stop Threshold
        val techMin = (settings.shortStopThresholdSeconds / 60).toInt()
        SettingSliderCard(
            title = stringResource(R.string.settings_short_stop_threshold),
            summary = stringResource(R.string.settings_short_stop_threshold_summary, techMin),
            valueText = "$techMin min",
            icon = Icons.Rounded.Build,
            iconColor = StateTechnicalStopColor,
            value = techMin.toFloat(),
            valueRange = 5f..30f,
            steps = 4, // step 5 min
            onValueChange = { onTechnicalStopThresholdChange((it.roundToInt() * 60).toLong()) },
        )

        // Rest Break Minimum Threshold
        val restMin = (settings.restStopThresholdSeconds / 60).toInt()
        SettingSliderCard(
            title = stringResource(R.string.settings_rest_stop_threshold),
            summary = stringResource(R.string.settings_rest_stop_threshold_summary, restMin),
            valueText = "$restMin min",
            icon = Icons.Rounded.Coffee,
            iconColor = StateRestBreakColor,
            value = restMin.toFloat(),
            valueRange = 10f..45f,
            steps = 6, // step 5 min
            onValueChange = { onRestStopThresholdChange((it.roundToInt() * 60).toLong()) },
        )

        // Minimum Speed Threshold
        SettingSliderCard(
            title = stringResource(R.string.settings_speed_threshold),
            summary = stringResource(R.string.settings_speed_threshold_summary, settings.speedThresholdKmh),
            valueText = "${String.format(Locale.getDefault(), "%.1f", settings.speedThresholdKmh)} km/h",
            icon = Icons.Rounded.Speed,
            iconColor = StateDrivingColor,
            value = settings.speedThresholdKmh.toFloat(),
            valueRange = 5f..35f,
            steps = 11, // step 2.5 km/h
            onValueChange = { onSpeedThresholdChange(it.toDouble()) },
        )

        // GPS Heartbeat Interval
        SettingSliderCard(
            title = stringResource(R.string.settings_gps_heartbeat),
            summary = stringResource(R.string.settings_gps_heartbeat_summary, settings.gpsHeartbeatMinutes),
            valueText = "${settings.gpsHeartbeatMinutes} min",
            icon = Icons.Rounded.LocationSearching,
            iconColor = MaterialTheme.colorScheme.secondary,
            value = settings.gpsHeartbeatMinutes.toFloat(),
            valueRange = 1f..30f,
            steps = 28, // step 1 min
            onValueChange = { onGpsHeartbeatChange(it.roundToInt()) },
        )

        // Section 2: Alerts & Automation
        Text(
            text = stringResource(R.string.settings_section_alerts).uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.secondary,
            ),
        )

        // Voice Alerts (TTS) Switch
        SettingSwitchCard(
            title = stringResource(R.string.settings_voice_alerts),
            summary = stringResource(R.string.settings_voice_alerts_summary),
            icon = Icons.Rounded.RecordVoiceOver,
            iconColor = MaterialTheme.colorScheme.primary,
            checked = settings.isVoiceAlertEnabled,
            onCheckedChange = onVoiceAlertsChange,
        )

        // Auto-Start Trip Switch
        SettingSwitchCard(
            title = stringResource(R.string.settings_auto_start),
            summary = stringResource(R.string.settings_auto_start_summary),
            icon = Icons.Rounded.AutoMode,
            iconColor = MaterialTheme.colorScheme.secondary,
            checked = settings.isAutoStartEnabled,
            onCheckedChange = onAutoStartChange,
        )

        // Section 3: Floating Fatigue Overlay
        Text(
            text = stringResource(R.string.settings_section_overlay).uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.secondary,
            ),
        )

        val context = LocalContext.current
        val canDrawOverlays = remember(settings.overlaySizeScale) {
            Settings.canDrawOverlays(context)
        }

        // Overlay Size Scale Slider (0 = Disabled/Off, 1..10 = 2%..20% screen width)
        val overlayScale = settings.overlaySizeScale
        val scaleText = if (overlayScale == 0) {
            stringResource(R.string.settings_overlay_size_disabled)
        } else {
            stringResource(R.string.settings_overlay_size_format, overlayScale, overlayScale * 2)
        }

        SettingSliderCard(
            title = stringResource(R.string.settings_overlay_size),
            summary = stringResource(R.string.settings_overlay_size_summary),
            valueText = scaleText,
            icon = Icons.Rounded.Layers,
            iconColor = MaterialTheme.colorScheme.tertiary,
            value = overlayScale.toFloat(),
            valueRange = 0f..10f,
            steps = 9, // integer steps 0, 1, 2, ..., 10
            onValueChange = { onOverlaySizeScaleChange(it.roundToInt()) },
        )

        // Overlay Shape Selection Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (settings.overlayShape == OverlayShape.CIRCLE) {
                                Icons.Rounded.RadioButtonChecked
                            } else {
                                Icons.Rounded.ViewAgenda
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Column {
                        Text(
                            text = stringResource(R.string.settings_overlay_shape),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                        )
                        Text(
                            text = stringResource(R.string.settings_overlay_shape_summary),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = settings.overlayShape == OverlayShape.CIRCLE,
                        onClick = { onOverlayShapeChange(OverlayShape.CIRCLE) },
                        label = { Text(text = stringResource(R.string.settings_overlay_shape_circle)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.RadioButtonChecked,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.weight(1f),
                    )

                    FilterChip(
                        selected = settings.overlayShape == OverlayShape.BAR,
                        onClick = { onOverlayShapeChange(OverlayShape.BAR) },
                        label = { Text(text = stringResource(R.string.settings_overlay_shape_bar)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.ViewAgenda,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Overlay Permission Warning / Action Card (if scale > 0 and permission is missing)
        if (overlayScale > 0 && !canDrawOverlays) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = stringResource(R.string.settings_overlay_permission_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            ),
                        )
                    }

                    Text(
                        text = stringResource(R.string.settings_overlay_permission_desc),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                    )

                    Button(
                        onClick = {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_overlay_permission_grant),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Reset to Defaults Button
        Button(
            onClick = onRequestResetDefaults,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Restore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = stringResource(R.string.action_reset_to_defaults),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun SettingSliderCard(
    title: String,
    summary: String,
    valueText: String,
    icon: ImageVector,
    iconColor: Color,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                            .background(iconColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                        )
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Slider(
                    value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                    onValueChange = onValueChange,
                    valueRange = valueRange,
                    steps = steps,
                    colors = SliderDefaults.colors(
                        thumbColor = iconColor,
                        activeTrackColor = iconColor,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
                    modifier = Modifier.weight(1f),
                )

                Spacer(modifier = Modifier.size(12.dp))

                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        color = iconColor,
                    ),
                )
            }
        }
    }
}

@Composable
fun SettingSwitchCard(
    title: String,
    summary: String,
    icon: ImageVector,
    iconColor: Color,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(iconColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Column(modifier = Modifier.padding(end = 8.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun SettingsPreview() {
    RoadMateTheme(darkTheme = true) {
        SettingsContent(
            settings = UserSettings(),
            onFatigueLimitChange = {},
            onTrafficStopThresholdChange = {},
            onTechnicalStopThresholdChange = {},
            onRestStopThresholdChange = {},
            onGpsHeartbeatChange = {},
            onSpeedThresholdChange = {},
            onVoiceAlertsChange = {},
            onAutoStartChange = {},
            onOverlaySizeScaleChange = {},
            onOverlayShapeChange = {},
            onRequestResetDefaults = {},
        )
    }
}
