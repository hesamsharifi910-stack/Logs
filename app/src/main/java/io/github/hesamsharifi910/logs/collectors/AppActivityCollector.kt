package io.github.hesamsharifi910.logs.collectors

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import io.github.hesamsharifi910.logs.data.LogCategory
import io.github.hesamsharifi910.logs.data.LogEntry
import io.github.hesamsharifi910.logs.data.LogEventType
import io.github.hesamsharifi910.logs.data.LogRepository
import io.github.hesamsharifi910.logs.data.PreferencesRepository
import io.github.hesamsharifi910.logs.permissions.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap

/**
 * Balanced screen-on app foreground/background collector backed by UsageStatsManager.
 * Uses incremental checkpoints in DataStore + Room deduplication keys so no duplicate
 * entries are written across restarts or overlapping query windows.
 */
class AppActivityCollector(
  private val context: Context,
  private val repository: LogRepository,
  private val preferences: PreferencesRepository,
  private val scope: CoroutineScope,
  private val onPermissionRevoked: (Boolean) -> Unit
) {
  private val usageStatsManager: UsageStatsManager? =
    context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
  private val powerManager: PowerManager? =
    context.getSystemService(Context.POWER_SERVICE) as? PowerManager
  private val packageManager: PackageManager = context.packageManager

  private val labelCache = ConcurrentHashMap<String, String>()
  private val knownBackgroundedPackages = HashSet<String>()
  private var lastForegroundPackage: String? = null
  private var revokedReported = false
  private var pollJob: Job? = null
  private val syncMutex = Mutex()

  @Volatile
  private var isRunning = false

  @Volatile
  private var isScreenInteractive = true

  fun start() {
    if (isRunning) return
    isRunning = true
    revokedReported = false
    isScreenInteractive = powerManager?.isInteractive ?: true
    scope.launch(Dispatchers.IO) {
      val now = System.currentTimeMillis()
      val existingCheckpoint = preferences.getUsageCheckpointMs()
      if (existingCheckpoint == 0L || existingCheckpoint > now) {
        preferences.setUsageCheckpointMs(now)
      }
      syncNowInternal()
      if (isScreenInteractive && isRunning) {
        startPollingLoop()
      }
    }
  }

  fun stop() {
    isRunning = false
    pollJob?.cancel()
    pollJob = null
  }

  suspend fun flushAndStop() {
    syncNowInternal()
    stop()
  }

  fun onScreenInteractiveChanged(interactive: Boolean) {
    isScreenInteractive = interactive
    if (!isRunning) return
    if (interactive) {
      scope.launch(Dispatchers.IO) { syncNowInternal() }
      startPollingLoop()
    } else {
      pollJob?.cancel()
      pollJob = null
      scope.launch(Dispatchers.IO) { syncNowInternal() }
    }
  }

  fun requestImmediateSync() {
    if (!isRunning) return
    scope.launch(Dispatchers.IO) { syncNowInternal() }
  }

  private fun startPollingLoop() {
    pollJob?.cancel()
    pollJob = scope.launch(Dispatchers.IO) {
      while (isActive && isRunning && isScreenInteractive) {
        delay(POLL_INTERVAL_MS)
        if (!isRunning || !isScreenInteractive) break
        syncNowInternal()
      }
    }
  }

  private suspend fun syncNowInternal() = syncMutex.withLock {
    val manager = usageStatsManager ?: return
    if (!PermissionHelper.hasUsageAccess(context)) {
      if (!revokedReported) {
        revokedReported = true
        onPermissionRevoked(true)
        repository.recordEvent(
          category = LogCategory.SYSTEM,
          eventType = LogEventType.PERMISSION_REVOKED,
          subjectLabel = "Usage Access",
          sourceMetadata = "AppActivityCollector"
        )
      }
      return
    }

    if (revokedReported) {
      revokedReported = false
      onPermissionRevoked(false)
    }

    val now = System.currentTimeMillis()
    val storedCheckpoint = preferences.getUsageCheckpointMs()
    val beginTime = when {
      storedCheckpoint <= 0L -> now
      now - storedCheckpoint > MAX_BACKFILL_WINDOW_MS -> now - MAX_BACKFILL_WINDOW_MS
      else -> storedCheckpoint
    }

    if (now <= beginTime) return

    val entries = ArrayList<LogEntry>()
    var latestProcessedTs = beginTime

    try {
      val usageEvents = manager.queryEvents(beginTime, now)
      val event = UsageEvents.Event()
      while (usageEvents.hasNextEvent()) {
        usageEvents.getNextEvent(event)
        val pkg = event.packageName ?: continue
        val eventTime = event.timeStamp
        if (eventTime <= storedCheckpoint) continue

        if (eventTime > latestProcessedTs) {
          latestProcessedTs = eventTime
        }

        val mapped = mapUsageEvent(event.eventType, pkg) ?: continue
        val appName = resolveAppName(pkg)
        entries.add(
          LogEntry.create(
            timestampMillis = eventTime,
            category = LogCategory.APP,
            eventType = mapped,
            subjectLabel = appName,
            sourceMetadata = "UsageEvents:$pkg"
          )
        )
      }
    } catch (_: SecurityException) {
      if (!revokedReported) {
        revokedReported = true
        onPermissionRevoked(true)
        repository.recordEvent(
          category = LogCategory.SYSTEM,
          eventType = LogEventType.PERMISSION_REVOKED,
          subjectLabel = "Usage Access",
          sourceMetadata = "UsageStatsManager.SecurityException"
        )
      }
      return
    } catch (_: Exception) {
      return
    }

    if (entries.isNotEmpty()) {
      repository.recordBatch(entries)
    }
    preferences.setUsageCheckpointMs(maxOf(latestProcessedTs, now))
  }

  private fun mapUsageEvent(eventType: Int, packageName: String): LogEventType? {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      when (eventType) {
        UsageEvents.Event.ACTIVITY_RESUMED -> {
          if (packageName == lastForegroundPackage) {
            null
          } else {
            lastForegroundPackage = packageName
            if (knownBackgroundedPackages.contains(packageName)) {
              LogEventType.APP_RETURNED_FOREGROUND
            } else {
              LogEventType.APP_OPENED
            }
          }
        }
        UsageEvents.Event.ACTIVITY_PAUSED -> {
          if (lastForegroundPackage == packageName) {
            lastForegroundPackage = null
          }
          knownBackgroundedPackages.add(packageName)
          LogEventType.APP_MOVED_BACKGROUND
        }
        UsageEvents.Event.ACTIVITY_STOPPED -> {
          if (lastForegroundPackage == packageName) {
            lastForegroundPackage = null
          }
          knownBackgroundedPackages.add(packageName)
          LogEventType.APP_NO_LONGER_FOREGROUND
        }
        else -> null
      }
    } else {
      @Suppress("DEPRECATION")
      when (eventType) {
        UsageEvents.Event.MOVE_TO_FOREGROUND -> {
          if (packageName == lastForegroundPackage) {
            null
          } else {
            lastForegroundPackage = packageName
            if (knownBackgroundedPackages.contains(packageName)) {
              LogEventType.APP_RETURNED_FOREGROUND
            } else {
              LogEventType.APP_OPENED
            }
          }
        }
        UsageEvents.Event.MOVE_TO_BACKGROUND -> {
          if (lastForegroundPackage == packageName) {
            lastForegroundPackage = null
          }
          knownBackgroundedPackages.add(packageName)
          LogEventType.APP_MOVED_BACKGROUND
        }
        else -> null
      }
    }
  }

  private fun resolveAppName(packageName: String): String {
    labelCache[packageName]?.let { return it }
    val resolved = try {
      val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getApplicationInfo(
          packageName,
          PackageManager.ApplicationInfoFlags.of(0L)
        )
      } else {
        @Suppress("DEPRECATION")
        packageManager.getApplicationInfo(packageName, 0)
      }
      packageManager.getApplicationLabel(appInfo).toString().trim().ifEmpty { packageName }
    } catch (_: Exception) {
      packageName
    }
    labelCache[packageName] = resolved
    return resolved
  }

  companion object {
    const val POLL_INTERVAL_MS = 5_000L
    private const val MAX_BACKFILL_WINDOW_MS = 15L * 60L * 1000L
  }
}
