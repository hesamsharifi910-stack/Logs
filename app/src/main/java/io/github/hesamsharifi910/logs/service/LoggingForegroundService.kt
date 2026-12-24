package io.github.hesamsharifi910.logs.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import io.github.hesamsharifi910.logs.LogsApplication
import io.github.hesamsharifi910.logs.MainActivity
import io.github.hesamsharifi910.logs.R
import io.github.hesamsharifi910.logs.collectors.AppActivityCollector
import io.github.hesamsharifi910.logs.collectors.BluetoothActivityCollector
import io.github.hesamsharifi910.logs.collectors.NetworkActivityCollector
import io.github.hesamsharifi910.logs.collectors.ScreenLockCollector
import io.github.hesamsharifi910.logs.data.LogCategory
import io.github.hesamsharifi910.logs.data.LogEventType
import io.github.hesamsharifi910.logs.permissions.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class LoggingForegroundService : Service() {
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private lateinit var appCollector: AppActivityCollector
  private lateinit var networkCollector: NetworkActivityCollector
  private lateinit var bluetoothCollector: BluetoothActivityCollector
  private lateinit var screenLockCollector: ScreenLockCollector

  private var watchdogJob: Job? = null
  private var started = false
  private var stoppedCleanly = false

  override fun onCreate() {
    super.onCreate()
    createNotificationChannel()
    val container = (application as LogsApplication).container

    appCollector = AppActivityCollector(
      context = applicationContext,
      repository = container.repository,
      preferences = container.preferences,
      scope = serviceScope,
      onPermissionRevoked = { revoked ->
        if (revoked && started) {
          stopDueToRevocation("Usage Access")
        }
      }
    )
    networkCollector = NetworkActivityCollector(
      context = applicationContext,
      repository = container.repository,
      scope = serviceScope
    )
    bluetoothCollector = BluetoothActivityCollector(
      context = applicationContext,
      repository = container.repository,
      scope = serviceScope
    )
    screenLockCollector = ScreenLockCollector(
      context = applicationContext,
      repository = container.repository,
      scope = serviceScope,
      onScreenInteractiveChanged = { interactive ->
        appCollector.onScreenInteractiveChanged(interactive)
      }
    )
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_STOP -> {
        stopMonitoringAndSelf()
        return START_NOT_STICKY
      }
      ACTION_SYNC_NOW -> {
        if (started) {
          val missing = firstMissingRequiredPermission()
          if (missing != null) {
            stopDueToRevocation(missing)
          } else {
            appCollector.requestImmediateSync()
          }
        }
        return START_NOT_STICKY
      }
      ACTION_START, null -> {
        if (!started) {
          startMonitoring()
        }
      }
    }
    return START_NOT_STICKY
  }

  private fun firstMissingRequiredPermission(): String? {
    return when {
      !PermissionHelper.hasUsageAccess(applicationContext) -> "Usage Access"
      !PermissionHelper.hasNotificationPermission(applicationContext) -> "Notifications"
      else -> null
    }
  }

  private fun startMonitoring() {
    val container = (application as LogsApplication).container
    val missing = firstMissingRequiredPermission()
    if (missing != null) {
      container.serviceStatus.markStoppedByRevocation(missing)
      stopSelf()
      return
    }

    val notification = buildNotification()
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        ServiceCompat.startForeground(
          this,
          NOTIFICATION_ID,
          notification,
          ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        )
      } else {
        startForeground(NOTIFICATION_ID, notification)
      }
    } catch (e: Exception) {
      container.serviceStatus.reportError(e.message ?: "Unable to start foreground service.")
      container.serviceStatus.markStopped()
      stopSelf()
      return
    }

    started = true
    stoppedCleanly = false
    val startTime = System.currentTimeMillis()
    container.serviceStatus.markStarted(startTime)

    serviceScope.launch {
      val wasUnexpectedlyTerminated = container.preferences.isMonitoringExpectedActive()
      container.preferences.setMonitoringExpectedActive(true)
      if (wasUnexpectedlyTerminated) {
        container.repository.recordEvent(
          category = LogCategory.SYSTEM,
          eventType = LogEventType.MONITORING_INTERRUPTED,
          subjectLabel = "Monitoring",
          sourceMetadata = "LoggingForegroundService",
          timestampMillis = startTime - 1L
        )
      }
      container.repository.recordEvent(
        category = LogCategory.SYSTEM,
        eventType = LogEventType.MONITORING_STARTED,
        subjectLabel = "Monitoring",
        sourceMetadata = "LoggingForegroundService",
        timestampMillis = startTime
      )
    }

    screenLockCollector.start()
    networkCollector.start()
    bluetoothCollector.start()
    appCollector.start()
    startPermissionWatchdog()
  }

  private fun startPermissionWatchdog() {
    watchdogJob?.cancel()
    watchdogJob = serviceScope.launch {
      while (isActive && started) {
        delay(WATCHDOG_INTERVAL_MS)
        if (!started) break
        val missing = firstMissingRequiredPermission()
        if (missing != null) {
          stopDueToRevocation(missing)
          break
        }
      }
    }
  }

  private fun stopDueToRevocation(permissionLabel: String) {
    if (!started) return
    val container = (application as LogsApplication).container
    stoppedCleanly = true
    started = false
    watchdogJob?.cancel()
    watchdogJob = null
    screenLockCollector.stop()
    networkCollector.stop()
    bluetoothCollector.stop()
    appCollector.stop()

    serviceScope.launch {
      container.preferences.setMonitoringExpectedActive(false)
      val now = System.currentTimeMillis()
      container.repository.recordEvent(
        category = LogCategory.SYSTEM,
        eventType = LogEventType.PERMISSION_REVOKED,
        subjectLabel = permissionLabel,
        sourceMetadata = "PermissionWatchdog",
        timestampMillis = now
      )
      container.repository.recordEvent(
        category = LogCategory.SYSTEM,
        eventType = LogEventType.MONITORING_STOPPED,
        subjectLabel = "Monitoring",
        sourceMetadata = "PermissionWatchdog",
        timestampMillis = now + 1L
      )
      container.serviceStatus.markStoppedByRevocation(permissionLabel)
      stopForeground(STOP_FOREGROUND_REMOVE)
      stopSelf()
    }
  }

  private fun stopMonitoringAndSelf() {
    val container = (application as LogsApplication).container
    if (!started) {
      container.serviceStatus.markStopped()
      stopSelf()
      return
    }
    stoppedCleanly = true
    started = false
    watchdogJob?.cancel()
    watchdogJob = null
    screenLockCollector.stop()
    networkCollector.stop()
    bluetoothCollector.stop()

    serviceScope.launch {
      appCollector.flushAndStop()
      container.preferences.setMonitoringExpectedActive(false)
      container.repository.recordEvent(
        category = LogCategory.SYSTEM,
        eventType = LogEventType.MONITORING_STOPPED,
        subjectLabel = "Monitoring",
        sourceMetadata = "LoggingForegroundService"
      )
      container.serviceStatus.markStopped()
      stopForeground(STOP_FOREGROUND_REMOVE)
      stopSelf()
    }
  }

  override fun onDestroy() {
    val container = (application as LogsApplication).container
    watchdogJob?.cancel()
    if (started) {
      started = false
      runCatching { screenLockCollector.stop() }
      runCatching { networkCollector.stop() }
      runCatching { bluetoothCollector.stop() }
      runCatching { appCollector.stop() }
      if (!stoppedCleanly) {
        container.serviceStatus.markStopped()
      }
    }
    serviceScope.cancel()
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  private fun createNotificationChannel() {
    val manager = getSystemService(NotificationManager::class.java) ?: return
    val channel = NotificationChannel(
      CHANNEL_ID,
      getString(R.string.notification_channel_name),
      NotificationManager.IMPORTANCE_LOW
    ).apply {
      description = getString(R.string.notification_channel_desc)
      setShowBadge(false)
    }
    manager.createNotificationChannel(channel)
  }

  private fun buildNotification(): Notification {
    val openIntent = Intent(this, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val openPendingIntent = PendingIntent.getActivity(
      this,
      0,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val stopIntent = Intent(this, LoggingForegroundService::class.java).apply {
      action = ACTION_STOP
    }
    val stopPendingIntent = PendingIntent.getService(
      this,
      1,
      stopIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_stat_logs)
      .setContentTitle(getString(R.string.notification_title))
      .setContentText(getString(R.string.notification_text))
      .setContentIntent(openPendingIntent)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .setCategory(NotificationCompat.CATEGORY_SERVICE)
      .addAction(
        0,
        getString(R.string.notification_action_stop),
        stopPendingIntent
      )
      .build()
  }

  companion object {
    const val CHANNEL_ID = "logs_monitoring_channel"
    const val NOTIFICATION_ID = 1042
    private const val WATCHDOG_INTERVAL_MS = 5_000L
    const val ACTION_START = "io.github.hesamsharifi910.logs.logs.action.START"
    const val ACTION_STOP = "io.github.hesamsharifi910.logs.logs.action.STOP"
    const val ACTION_SYNC_NOW = "io.github.hesamsharifi910.logs.logs.action.SYNC_NOW"

    fun start(context: Context) {
      val intent = Intent(context, LoggingForegroundService::class.java).apply {
        action = ACTION_START
      }
      context.startForegroundService(intent)
    }

    fun stop(context: Context) {
      val intent = Intent(context, LoggingForegroundService::class.java).apply {
        action = ACTION_STOP
      }
      context.startService(intent)
    }

    fun syncNow(context: Context) {
      val intent = Intent(context, LoggingForegroundService::class.java).apply {
        action = ACTION_SYNC_NOW
      }
      runCatching { context.startService(intent) }
    }
  }
}
