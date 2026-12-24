package io.github.hesamsharifi910.logs

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.hesamsharifi910.logs.permissions.PermissionHelper
import io.github.hesamsharifi910.logs.ui.components.PermissionsSheet
import io.github.hesamsharifi910.logs.ui.screens.MainLogsScreen
import io.github.hesamsharifi910.logs.ui.screens.PermissionGateScreen
import io.github.hesamsharifi910.logs.ui.screens.TerminalViewerScreen
import io.github.hesamsharifi910.logs.ui.strings.stringsFor
import io.github.hesamsharifi910.logs.ui.theme.LogsTheme
import io.github.hesamsharifi910.logs.ui.theme.ObsidianVoid
import io.github.hesamsharifi910.logs.ui.viewmodel.MainViewModel
import io.github.hesamsharifi910.logs.ui.viewmodel.TerminalViewModel

private enum class LogsRoute {
  GATE,
  MAIN,
  TERMINAL
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(ObsidianVoid.toArgb()),
      navigationBarStyle = SystemBarStyle.dark(ObsidianVoid.toArgb())
    )

    val container = (application as LogsApplication).container

    setContent {
      val mainViewModel: MainViewModel = viewModel(
        factory = MainViewModel.Factory(
          repository = container.repository,
          preferences = container.preferences,
          serviceStatus = container.serviceStatus
        )
      )
      val terminalViewModel: TerminalViewModel = viewModel(
        factory = TerminalViewModel.Factory(
          repository = container.repository,
          preferences = container.preferences
        )
      )

      val mainState by mainViewModel.uiState.collectAsStateWithLifecycle()
      val terminalState by terminalViewModel.uiState.collectAsStateWithLifecycle()
      val context = LocalContext.current
      val lifecycleOwner = LocalLifecycleOwner.current

      var currentRoute by remember { mutableStateOf(LogsRoute.MAIN) }
      var showPermissionsSheet by remember { mutableStateOf(false) }
      var isStartPromptMode by remember { mutableStateOf(false) }
      var requestedNotifOnFirstLaunch by remember { mutableStateOf(false) }

      val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
      ) {
        mainViewModel.refreshPermissions(context)
      }

      // Refresh permission statuses, auto-stop if revoked, and flush UsageEvents on resume
      DisposableEffect(lifecycleOwner, context) {
        mainViewModel.refreshPermissions(context)
        val observer = LifecycleEventObserver { _, event ->
          if (event == Lifecycle.Event.ON_RESUME) {
            mainViewModel.refreshPermissions(context)
            mainViewModel.syncUsageNow(context)
          }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
      }

      // Automatically enforce first-launch / revoked-permission gate
      LaunchedEffect(mainState.permissionsLoaded, mainState.hasAllRequiredPermissions) {
        if (!mainState.permissionsLoaded) return@LaunchedEffect
        if (!mainState.hasAllRequiredPermissions) {
          if (currentRoute != LogsRoute.TERMINAL) {
            currentRoute = LogsRoute.GATE
          }
          // Prompt notification runtime dialog smoothly once on first entry on Android 13+
          if (!requestedNotifOnFirstLaunch &&
            !mainState.permissions.notificationsGranted &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
          ) {
            requestedNotifOnFirstLaunch = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
          }
        } else if (currentRoute == LogsRoute.GATE) {
          currentRoute = LogsRoute.MAIN
        }
      }

      LogsTheme(language = mainState.language) {
        val strings = stringsFor(mainState.language)

        AnimatedContent(
          targetState = currentRoute,
          transitionSpec = {
            val forward = targetState.ordinal >= initialState.ordinal
            val slideIn = slideInHorizontally(
              animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
              ),
              initialOffsetX = { if (forward) it / 4 else -it / 4 }
            ) + fadeIn(tween(260)) + scaleIn(initialScale = 0.97f)
            val slideOut = slideOutHorizontally(
              animationSpec = tween(220),
              targetOffsetX = { if (forward) -it / 5 else it / 5 }
            ) + fadeOut(tween(180))
            slideIn togetherWith slideOut
          },
          label = "screenTransition"
        ) { route ->
          when (route) {
            LogsRoute.GATE -> {
              PermissionGateScreen(
                strings = strings,
                snapshot = mainState.permissions,
                revokedPermissionName = mainState.stoppedByRevokedPermission,
                hasSavedHistory = mainState.totalCount > 0,
                onOpenUsageSettings = {
                  PermissionHelper.openUsageAccessSettings(context)
                },
                onRequestNotifications = {
                  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  } else {
                    PermissionHelper.openNotificationSettings(context)
                  }
                },
                onToggleLanguage = { mainViewModel.toggleLanguage() },
                onOpenSavedHistory = { currentRoute = LogsRoute.TERMINAL },
                onContinueReady = { currentRoute = LogsRoute.MAIN }
              )
            }
            LogsRoute.MAIN -> {
              MainLogsScreen(
                uiState = mainState,
                strings = strings,
                onToggleLogging = {
                  mainViewModel.refreshPermissions(context)
                  if (mainState.isRecording) {
                    mainViewModel.stopLogging(context)
                  } else {
                    val snapshot = PermissionHelper.snapshot(context)
                    if (!snapshot.usageAccessGranted || !snapshot.notificationsGranted) {
                      currentRoute = LogsRoute.GATE
                    } else {
                      mainViewModel.startLogging(context)
                    }
                  }
                },
                onOpenTerminal = { currentRoute = LogsRoute.TERMINAL },
                onOpenPermissions = {
                  mainViewModel.refreshPermissions(context)
                  isStartPromptMode = false
                  showPermissionsSheet = true
                },
                onToggleLanguage = { mainViewModel.toggleLanguage() },
                onOpenUsageSettings = { PermissionHelper.openUsageAccessSettings(context) }
              )
            }
            LogsRoute.TERMINAL -> {
              TerminalViewerScreen(
                viewModel = terminalViewModel,
                uiState = terminalState,
                strings = strings,
                onBack = {
                  currentRoute = if (mainState.hasAllRequiredPermissions) {
                    LogsRoute.MAIN
                  } else {
                    LogsRoute.GATE
                  }
                }
              )
            }
          }
        }

        if (showPermissionsSheet) {
          PermissionsSheet(
            strings = strings,
            snapshot = mainState.permissions,
            isStartPromptMode = isStartPromptMode,
            onOpenUsageSettings = {
              PermissionHelper.openUsageAccessSettings(context)
            },
            onRequestNotifications = {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              } else {
                PermissionHelper.openNotificationSettings(context)
              }
            },
            onStartNow = {
              mainViewModel.startLogging(context)
            },
            onDismiss = {
              showPermissionsSheet = false
              isStartPromptMode = false
            }
          )
        }
      }
    }
  }
}
