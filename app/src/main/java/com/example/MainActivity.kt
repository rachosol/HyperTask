package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.MainViewModel
import com.example.ui.MonitorScreen
import com.example.ui.RoutinesScreen
import com.example.ui.StudioScreen
import com.example.ui.theme.HyperTaskTheme

object HyperRoutes {
  const val ROUTINES = "routines"
  const val STUDIO = "studio"
  const val MONITOR = "monitor"
}

private data class NavDestination(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val TopDestinations =
  listOf(
    NavDestination(
      route = HyperRoutes.ROUTINES,
      labelRes = R.string.nav_routines,
      selectedIcon = Icons.Rounded.Bolt,
      unselectedIcon = Icons.Outlined.Bolt,
      testTag = "nav_routines",
    ),
    NavDestination(
      route = HyperRoutes.STUDIO,
      labelRes = R.string.nav_studio,
      selectedIcon = Icons.Rounded.AutoFixHigh,
      unselectedIcon = Icons.Outlined.AutoFixHigh,
      testTag = "nav_studio",
    ),
    NavDestination(
      route = HyperRoutes.MONITOR,
      labelRes = R.string.nav_monitor,
      selectedIcon = Icons.Rounded.Sensors,
      unselectedIcon = Icons.Outlined.Sensors,
      testTag = "nav_monitor",
    ),
  )

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      HyperTaskTheme {
        HyperTaskRoot()
      }
    }
  }
}

@Composable
fun HyperTaskRoot(viewModel: MainViewModel = viewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route ?: HyperRoutes.ROUTINES
  val snackbarHostState = remember { SnackbarHostState() }

  // Refresh device telemetry whenever Activity resumes
  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshTelemetry()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  // Hot-reload localized templates, telemetry labels, TTS, and notification channels when locale changes
  val configuration = LocalConfiguration.current
  val localeTag = remember(configuration) { AppContainer.currentLocaleTag(configuration) }
  LaunchedEffect(localeTag) {
    viewModel.onLocaleChanged(localeTag)
  }

  LaunchedEffect(uiState.bannerMessage) {
    val msg = uiState.bannerMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.consumeBanner()
  }

  val navigateTopLevel: (String) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 700.dp

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      floatingActionButton = {
        if (currentRoute == HyperRoutes.ROUTINES) {
          FloatingActionButton(
            onClick = {
              viewModel.startNewRoutineInStudio()
              navigateTopLevel(HyperRoutes.STUDIO)
            },
            modifier = Modifier.testTag("fab_new_routine"),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_new_routine))
          }
        }
      },
      bottomBar = {
        if (!useRail) {
          NavigationBar(windowInsets = WindowInsets.navigationBars) {
            TopDestinations.forEach { dest ->
              val selected = currentRoute == dest.route
              NavigationBarItem(
                selected = selected,
                onClick = { navigateTopLevel(dest.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = stringResource(dest.labelRes),
                  )
                },
                label = { Text(stringResource(dest.labelRes)) },
                modifier = Modifier.testTag(dest.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useRail) {
          NavigationRail {
            TopDestinations.forEach { dest ->
              val selected = currentRoute == dest.route
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTopLevel(dest.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = stringResource(dest.labelRes),
                  )
                },
                label = { Text(stringResource(dest.labelRes)) },
                modifier = Modifier.testTag(dest.testTag),
              )
            }
          }
        }

        NavHost(
          navController = navController,
          startDestination = HyperRoutes.ROUTINES,
          modifier = Modifier.weight(1f).fillMaxSize(),
        ) {
          composable(HyperRoutes.ROUTINES) {
            RoutinesScreen(
              uiState = uiState,
              onCreateNewRoutine = {
                viewModel.startNewRoutineInStudio()
                navigateTopLevel(HyperRoutes.STUDIO)
              },
              onEditRoutine = { routine ->
                viewModel.loadRoutineIntoStudio(routine)
                navigateTopLevel(HyperRoutes.STUDIO)
              },
              onRunRoutineNow = viewModel::runRoutineNow,
              onToggleRoutine = viewModel::toggleRoutineEnabled,
              onDeleteRoutine = viewModel::deleteRoutine,
              onInstallTemplate = viewModel::installTemplateDirectly,
              onCustomizeTemplate = { tpl ->
                viewModel.loadTemplateIntoStudio(tpl)
                navigateTopLevel(HyperRoutes.STUDIO)
              },
              onEvaluateNow = viewModel::evaluateConditionsNow,
            )
          }

          composable(HyperRoutes.STUDIO) {
            StudioScreen(
              uiState = uiState,
              onUpdateMetadata = { name, accent, logic, revertOnExit ->
                viewModel.updateDraftMetadata(
                  name = name,
                  accent = accent,
                  logicOperator = logic,
                  revertOnExit = revertOnExit,
                )
              },
              onAddTrigger = viewModel::addTriggerBlock,
              onUpdateTrigger = viewModel::updateTriggerBlock,
              onRemoveTrigger = viewModel::removeTriggerBlock,
              onMoveTrigger = viewModel::moveTriggerBlock,
              onAddAction = viewModel::addActionBlock,
              onUpdateAction = viewModel::updateActionBlock,
              onRemoveAction = viewModel::removeActionBlock,
              onMoveAction = viewModel::moveActionBlock,
              onAddExitAction = viewModel::addExitActionBlock,
              onUpdateExitAction = viewModel::updateExitActionBlock,
              onRemoveExitAction = viewModel::removeExitActionBlock,
              onMoveExitAction = viewModel::moveExitActionBlock,
              onSaveRoutine = {
                viewModel.saveDraftRoutine { navigateTopLevel(HyperRoutes.ROUTINES) }
              },
              onTestRoutine = viewModel::testDraftRoutine,
              onTestExitRoutine = viewModel::testDraftExitRoutine,
              onCaptureLocation = viewModel::captureCurrentLocationForTrigger,
              onRefreshTelemetry = viewModel::refreshTelemetry,
            )
          }

          composable(HyperRoutes.MONITOR) {
            MonitorScreen(
              uiState = uiState,
              onRefreshTelemetry = viewModel::refreshTelemetry,
              onCheckAdbPermissions = { viewModel.checkAdbPrivileges(showFeedback = true) },
              onRepairAccessibilityService = viewModel::repairAccessibilityService,
              onToggleBackgroundEngine = viewModel::toggleBackgroundEngine,
              onClearLogs = viewModel::clearLogs,
              onExportJson = viewModel::exportRoutinesJson,
              onImportJson = viewModel::importRoutinesJson,
              onShowMessage = viewModel::showBanner,
            )
          }
        }
      }
    }
  }
}
