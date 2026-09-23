package com.masterofpuppets.roadmate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.masterofpuppets.roadmate.R
import com.masterofpuppets.roadmate.ui.viewmodel.DashboardViewModel
import com.masterofpuppets.roadmate.ui.viewmodel.RoadMateViewModelFactory
import com.masterofpuppets.roadmate.ui.viewmodel.SettingsViewModel
import com.masterofpuppets.roadmate.ui.viewmodel.TripHistoryViewModel
import kotlinx.serialization.Serializable

@Serializable
sealed interface TopLevelDestination {
    val icon: ImageVector
    val labelRes: Int
}

@Serializable
data object DashboardDestination : TopLevelDestination {
    override val icon: ImageVector = Icons.Rounded.Dashboard
    override val labelRes: Int = R.string.action_dashboard
}

@Serializable
data object HistoryDestination : TopLevelDestination {
    override val icon: ImageVector = Icons.Rounded.History
    override val labelRes: Int = R.string.action_history
}

@Serializable
data object SettingsDestination : TopLevelDestination {
    override val icon: ImageVector = Icons.Rounded.Settings
    override val labelRes: Int = R.string.action_settings
}

val TOP_LEVEL_DESTINATIONS: List<TopLevelDestination> = listOf(
    DashboardDestination,
    HistoryDestination,
    SettingsDestination,
)

class TopLevelBackStack<T : Any>(startKey: T) {
    private var topLevelStacks: LinkedHashMap<T, SnapshotStateList<T>> = linkedMapOf(
        startKey to mutableStateListOf(startKey),
    )

    var topLevelKey by mutableStateOf(startKey)
        private set

    val backStack = mutableStateListOf(startKey)

    private fun updateBackStack() {
        backStack.clear()
        backStack.addAll(topLevelStacks.flatMap { it.value })
    }

    fun addTopLevel(key: T) {
        if (topLevelStacks[key] == null) {
            topLevelStacks[key] = mutableStateListOf(key)
        } else {
            topLevelStacks.apply {
                remove(key)?.let { put(key, it) }
            }
        }
        topLevelKey = key
        updateBackStack()
    }

    fun removeLast() {
        val currentStack = topLevelStacks[topLevelKey]
        if ((currentStack != null) && (currentStack.size > 1)) {
            currentStack.removeLastOrNull()
        } else if (topLevelStacks.size > 1) {
            topLevelStacks.remove(topLevelKey)
            topLevelKey = topLevelStacks.keys.last()
        }
        updateBackStack()
    }
}

@Composable
fun RoadMateApp(
    modifier: Modifier = Modifier,
) {
    val topLevelBackStack = remember { TopLevelBackStack<TopLevelDestination>(DashboardDestination) }

    val dashboardViewModel: DashboardViewModel = viewModel(
        factory = RoadMateViewModelFactory.createFactory(),
    )
    val historyViewModel: TripHistoryViewModel = viewModel(
        factory = RoadMateViewModelFactory.createFactory(),
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = RoadMateViewModelFactory.createFactory(),
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                TOP_LEVEL_DESTINATIONS.forEach { destination ->
                    val isSelected = destination == topLevelBackStack.topLevelKey
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            topLevelBackStack.addTopLevel(destination)
                        },
                        icon = {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = stringResource(destination.labelRes),
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(destination.labelRes),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        NavDisplay(
            backStack = topLevelBackStack.backStack,
            onBack = { topLevelBackStack.removeLast() },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            entryProvider = entryProvider {
                entry<DashboardDestination> {
                    DashboardScreen(viewModel = dashboardViewModel)
                }
                entry<HistoryDestination> {
                    TripHistoryScreen(viewModel = historyViewModel)
                }
                entry<SettingsDestination> {
                    SettingsScreen(viewModel = settingsViewModel)
                }
            },
        )
    }
}
