package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ThemePreference
import com.example.ui.AppTab
import com.example.ui.MainViewModel
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.MeterScreen
import com.example.ui.screens.ReferenceScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.SonometroTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  private val viewModel: MainViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    setContent {
      val settings by viewModel.settings.collectAsStateWithLifecycle()
      val soundFrame by viewModel.soundFrame.collectAsStateWithLifecycle()
      val sessions by viewModel.sessions.collectAsStateWithLifecycle()
      val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
      val chartMode by viewModel.chartMode.collectAsStateWithLifecycle()
      val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

      val darkTheme = when (settings.themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
      }

      // Keep screen awake when actively measuring if enabled in settings
      val shouldKeepAwake = settings.keepScreenOn && soundFrame.isRecording && !soundFrame.isPaused
      DisposableEffect(shouldKeepAwake) {
        if (shouldKeepAwake) {
          window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
          window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
          window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
      }

      val context = LocalContext.current
      val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
      var hasMicPermission by remember {
        mutableStateOf(
          ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        )
      }
      var askedPermissionOnce by remember { mutableStateOf(false) }

      DisposableEffect(lifecycleOwner, context) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
          if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
            hasMicPermission =
              ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
          }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
      }

      val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
      ) { granted ->
        hasMicPermission = granted
        askedPermissionOnce = true
        if (granted) {
          viewModel.startMeasuringIfIdle()
        }
      }

      val permanentlyDenied = !hasMicPermission &&
        askedPermissionOnce &&
        !ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.RECORD_AUDIO)

      val snackbarHostState = remember { SnackbarHostState() }
      val scope = rememberCoroutineScope()

      LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Short)
        viewModel.clearSnackbarMessage()
      }

      BackHandler(enabled = currentTab != AppTab.METER) {
        viewModel.selectTab(AppTab.METER)
      }

      SonometroTheme(darkTheme = darkTheme) {
        BoxWithConstraints(
          modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
        ) {
          val useRail = maxWidth >= 600.dp

          Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
              if (!useRail) {
                NavigationBar(
                  containerColor = MaterialTheme.colorScheme.surface,
                  tonalElevation = 0.dp
                ) {
                  AppTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    NavigationBarItem(
                      selected = selected,
                      onClick = { viewModel.selectTab(tab) },
                      icon = {
                        Icon(
                          imageVector = tabIcon(tab, selected),
                          contentDescription = tab.label
                        )
                      },
                      label = { Text(tab.label, maxLines = 1) },
                      modifier = Modifier.testTag("nav_${tab.route}")
                    )
                  }
                }
              }
            }
          ) { innerPadding ->
            Row(
              modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
            ) {
              if (useRail) {
                NavigationRail(
                  containerColor = MaterialTheme.colorScheme.surface,
                  modifier = Modifier
                    .fillMaxHeight()
                    .windowInsetsPadding(WindowInsets(0))
                ) {
                  Spacer(modifier = Modifier.weight(1f))
                  AppTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    NavigationRailItem(
                      selected = selected,
                      onClick = { viewModel.selectTab(tab) },
                      icon = {
                        Icon(
                          imageVector = tabIcon(tab, selected),
                          contentDescription = tab.label
                        )
                      },
                      label = { Text(tab.label, maxLines = 1) },
                      modifier = Modifier.testTag("rail_${tab.route}")
                    )
                  }
                  Spacer(modifier = Modifier.weight(1f))
                }
              }

              Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                when (currentTab) {
                  AppTab.METER -> MeterScreen(
                    frame = soundFrame,
                    settings = settings,
                    chartMode = chartMode,
                    hasMicPermission = hasMicPermission,
                    permissionPermanentlyDenied = permanentlyDenied,
                    onRequestPermission = {
                      permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onOpenAppSettings = {
                      val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", packageName, null)
                      )
                      startActivity(intent)
                    },
                    onToggleStartPause = { viewModel.startOrResume() },
                    onReset = { viewModel.resetStats() },
                    onSaveSession = { label, note -> viewModel.saveCurrentMeasurement(label, note) },
                    onToggleWeighting = { viewModel.toggleWeighting() },
                    onToggleSpeed = { viewModel.toggleSpeed() },
                    onSelectChartMode = { viewModel.selectChartMode(it) },
                    onOpenCalibration = { viewModel.selectTab(AppTab.SETTINGS) }
                  )

                  AppTab.HISTORY -> HistoryScreen(
                    sessions = sessions,
                    onDeleteSession = { session ->
                      viewModel.deleteSession(session)
                      scope.launch {
                        val res = snackbarHostState.showSnackbar(
                          message = "Medición eliminada",
                          actionLabel = "Deshacer",
                          duration = SnackbarDuration.Short
                        )
                        if (res == SnackbarResult.ActionPerformed) {
                          viewModel.undoDelete()
                        }
                      }
                    }
                  )

                  AppTab.REFERENCE -> ReferenceScreen(frame = soundFrame)

                  AppTab.SETTINGS -> SettingsScreen(
                    settings = settings,
                    sessionCount = sessions.size,
                    onCalibrationChange = { viewModel.setCalibrationOffset(it) },
                    onWeightingChange = { viewModel.setWeighting(it) },
                    onSpeedChange = { viewModel.setResponseSpeed(it) },
                    onAlertEnabledChange = { viewModel.setAlertEnabled(it) },
                    onAlertThresholdChange = { viewModel.setAlertThreshold(it) },
                    onKeepScreenOnChange = { viewModel.setKeepScreenOn(it) },
                    onThemeChange = { viewModel.setThemePreference(it) },
                    onClearHistory = { viewModel.clearAllSessions() }
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

private fun tabIcon(tab: AppTab, selected: Boolean): ImageVector {
  return when (tab) {
    AppTab.METER -> if (selected) Icons.Filled.GraphicEq else Icons.Outlined.GraphicEq
    AppTab.HISTORY -> if (selected) Icons.Filled.History else Icons.Outlined.History
    AppTab.REFERENCE -> if (selected) Icons.Filled.MenuBook else Icons.Outlined.MenuBook
    AppTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
  }
}
