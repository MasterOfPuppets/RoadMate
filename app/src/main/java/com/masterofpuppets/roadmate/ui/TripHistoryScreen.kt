package com.masterofpuppets.roadmate.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masterofpuppets.roadmate.R
import com.masterofpuppets.roadmate.domain.model.StopEvent
import com.masterofpuppets.roadmate.domain.model.StopType
import com.masterofpuppets.roadmate.domain.model.Trip
import com.masterofpuppets.roadmate.domain.model.TripLeg
import com.masterofpuppets.roadmate.domain.model.TripSummaryStats
import com.masterofpuppets.roadmate.ui.theme.RoadDarkSurface
import com.masterofpuppets.roadmate.ui.theme.RoadDarkSurfaceVariant
import com.masterofpuppets.roadmate.ui.theme.RoadMateTheme
import com.masterofpuppets.roadmate.ui.theme.StateDrivingColor
import com.masterofpuppets.roadmate.ui.theme.StateRestBreakColor
import com.masterofpuppets.roadmate.ui.theme.StateTechnicalStopColor
import com.masterofpuppets.roadmate.ui.theme.StateTrafficStopColor
import com.masterofpuppets.roadmate.ui.util.FormatUtils
import com.masterofpuppets.roadmate.ui.viewmodel.TripDetailData
import com.masterofpuppets.roadmate.ui.viewmodel.TripHistoryUiState
import com.masterofpuppets.roadmate.ui.viewmodel.TripHistoryViewModel

@Composable
fun TripHistoryScreen(
    viewModel: TripHistoryViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedTripId by viewModel.selectedTripId.collectAsStateWithLifecycle()

    var tripToDelete by remember { mutableStateOf<Trip?>(null) }
    var showDeleteAllDialog by remember { mutableStateOf(false) }

    TripHistoryContent(
        uiState = uiState,
        selectedTripId = selectedTripId,
        onSelectTrip = { tripId ->
            if (selectedTripId == tripId) {
                viewModel.clearSelectedTrip()
            } else {
                viewModel.selectTrip(tripId)
            }
        },
        onRequestDeleteTrip = { trip -> tripToDelete = trip },
        onRequestDeleteAll = { showDeleteAllDialog = true },
        modifier = modifier,
    )

    // Delete Single Trip Confirmation Dialog
    tripToDelete?.let { trip ->
        AlertDialog(
            onDismissRequest = { tripToDelete = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.history_delete_confirm_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
            },
            text = {
                Text(text = stringResource(R.string.history_delete_confirm_message))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteTrip(trip.id)
                        tripToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(text = stringResource(R.string.action_delete), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { tripToDelete = null }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }

    // Delete All Trips Dialog
    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.action_clear_all),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
            },
            text = {
                Text(text = stringResource(R.string.history_delete_confirm_message))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteAllTrips()
                        showDeleteAllDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(text = stringResource(R.string.action_delete), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDialog = false }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
fun TripHistoryContent(
    uiState: TripHistoryUiState,
    selectedTripId: Long?,
    onSelectTrip: (Long) -> Unit,
    onRequestDeleteTrip: (Trip) -> Unit,
    onRequestDeleteAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Top Header with Clear All Action
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.history_title),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onBackground,
                ),
            )

            if (uiState.trips.isNotEmpty()) {
                IconButton(onClick = onRequestDeleteAll) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.action_clear_all),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }

        // Daily / Overall Summary Card
        SummaryStatsCard(stats = uiState.totalStats)

        // Trip List or Empty State
        if (uiState.isLoading && uiState.trips.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (uiState.trips.isEmpty()) {
            EmptyHistoryView(modifier = Modifier.weight(1f))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(
                    items = uiState.trips,
                    key = { it.id },
                ) { trip ->
                    val isExpanded = trip.id == selectedTripId
                    val detailData = if (isExpanded) uiState.selectedTripDetails else null

                    TripCard(
                        trip = trip,
                        isExpanded = isExpanded,
                        detailData = detailData,
                        onToggleExpand = { onSelectTrip(trip.id) },
                        onDelete = { onRequestDeleteTrip(trip) },
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
fun SummaryStatsCard(
    stats: TripSummaryStats,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.label_summary_stats).uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SummaryMetricItem(
                    title = stringResource(R.string.label_total_distance),
                    value = FormatUtils.formatDistanceKm(stats.totalDistanceMeters) + " " + stringResource(R.string.unit_km),
                    icon = Icons.Rounded.Route,
                    color = MaterialTheme.colorScheme.primary,
                )

                SummaryMetricItem(
                    title = stringResource(R.string.label_driving_time),
                    value = FormatUtils.formatDurationCompact(stats.totalDrivingDurationSeconds),
                    icon = Icons.Rounded.Schedule,
                    color = MaterialTheme.colorScheme.secondary,
                )

                SummaryMetricItem(
                    title = stringResource(R.string.label_rest_time),
                    value = FormatUtils.formatDurationCompact(stats.totalRestDurationSeconds),
                    icon = Icons.Rounded.Coffee,
                    color = StateRestBreakColor,
                )

                SummaryMetricItem(
                    title = stringResource(R.string.label_total_trips),
                    value = stats.totalTrips.toString(),
                    icon = Icons.Rounded.DirectionsCar,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}

@Composable
fun SummaryMetricItem(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp),
            )
        }

        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface,
            ),
        )

        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun TripCard(
    trip: Trip,
    isExpanded: Boolean,
    detailData: TripDetailData?,
    onToggleExpand: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(300)),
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
            // Card Header: Date & Active Status
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (trip.isActive) StateDrivingColor.copy(alpha = 0.2f)
                                else MaterialTheme.colorScheme.surfaceVariant,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (trip.isActive) Icons.Rounded.DirectionsCar else Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = if (trip.isActive) StateDrivingColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Column {
                        Text(
                            text = FormatUtils.formatDateTime(trip.startTime),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                        )
                        if (trip.isActive) {
                            Text(
                                text = stringResource(R.string.label_active_trip).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    color = StateDrivingColor,
                                    letterSpacing = 1.sp,
                                ),
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    IconButton(onClick = onToggleExpand) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (isExpanded) stringResource(R.string.action_collapse) else stringResource(R.string.action_expand),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // High-Contrast Key Metrics Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Distance
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Route,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = FormatUtils.formatDistanceKm(trip.totalDistanceMeters) + " " + stringResource(R.string.unit_km),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                }

                // Driving Time
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = FormatUtils.formatDurationCompact(trip.totalDrivingDurationSeconds),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                }

                // Rest Time
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Coffee,
                        contentDescription = null,
                        tint = StateRestBreakColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = FormatUtils.formatDurationCompact(trip.totalRestDurationSeconds),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                }
            }

            // Expanded Breakdown: Legs and Stops
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Legs Section
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.label_trip_legs).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                                letterSpacing = 1.sp,
                            ),
                        )

                        if ((detailData == null) || detailData.legs.isEmpty()) {
                            Text(
                                text = stringResource(R.string.label_no_legs),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        } else {
                            detailData.legs.forEach { leg ->
                                LegItemRow(leg = leg)
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Stops Section
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.label_trip_stops).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary,
                                letterSpacing = 1.sp,
                            ),
                        )

                        if (detailData == null || detailData.stops.isEmpty()) {
                            Text(
                                text = stringResource(R.string.label_no_stops),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        } else {
                            detailData.stops.forEachIndexed { index, stop ->
                                StopItemRow(index = index + 1, stop = stop)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LegItemRow(
    leg: TripLeg,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = stringResource(R.string.label_leg_number, leg.legOrder),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                )
                Text(
                    text = FormatUtils.formatTimeOnly(leg.startTime) +
                            if (leg.endTime != null) " - " + FormatUtils.formatTimeOnly(leg.endTime) else " (active)",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                    ),
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = FormatUtils.formatDistanceKm(leg.distanceMeters) + " " + stringResource(R.string.unit_km),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.primary,
                        ),
                    )
                    Text(
                        text = FormatUtils.formatDurationCompact(leg.durationSeconds),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                        ),
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = FormatUtils.formatSpeed(leg.averageSpeedKmh) + " " + stringResource(R.string.label_speed_unit_kmh),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.secondary,
                        ),
                    )
                    Text(
                        text = "Max " + FormatUtils.formatSpeed(leg.maxSpeedKmh) + " km/h",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
fun StopItemRow(
    index: Int,
    stop: StopEvent,
    modifier: Modifier = Modifier,
) {
    val (color, icon, nameRes) = when (stop.stopType) {
        StopType.TRAFFIC -> Triple(StateTrafficStopColor, Icons.Rounded.Traffic, R.string.stop_type_traffic)
        StopType.TECHNICAL -> Triple(StateTechnicalStopColor, Icons.Rounded.Build, R.string.stop_type_technical)
        StopType.REST -> Triple(StateRestBreakColor, Icons.Rounded.Coffee, R.string.stop_type_rest)
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.1f),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp),
                )
                Column {
                    Text(
                        text = stringResource(R.string.label_stop_event_number, index) + " - " + stringResource(nameRes),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = color,
                        ),
                    )
                    Text(
                        text = FormatUtils.formatTimeOnly(stop.startTime) +
                                if (stop.endTime != null) " - " + FormatUtils.formatTimeOnly(stop.endTime) else "",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                        ),
                    )
                }
            }

            Text(
                text = FormatUtils.formatDurationCompact(stop.durationSeconds),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = color,
                ),
            )
        }
    }
}

@Composable
fun EmptyHistoryView(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(32.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(40.dp),
                )
            }

            Text(
                text = stringResource(R.string.history_empty_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
            )

            Text(
                text = stringResource(R.string.history_empty_message),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                ),
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun TripHistoryPreview() {
    RoadMateTheme(darkTheme = true) {
        TripHistoryContent(
            uiState = TripHistoryUiState(
                trips = listOf(
                    Trip(
                        id = 1L,
                        startTime = System.currentTimeMillis() - 7200000L,
                        endTime = System.currentTimeMillis(),
                        totalDistanceMeters = 84200.0,
                        totalDurationSeconds = 7200L,
                        totalDrivingDurationSeconds = 6300L,
                        totalRestDurationSeconds = 900L,
                        isActive = false,
                    ),
                ),
                totalStats = TripSummaryStats(
                    totalTrips = 1,
                    totalDistanceMeters = 84200.0,
                    totalDrivingDurationSeconds = 6300L,
                    totalRestDurationSeconds = 900L,
                ),
            ),
            selectedTripId = null,
            onSelectTrip = {},
            onRequestDeleteTrip = {},
            onRequestDeleteAll = {},
        )
    }
}
