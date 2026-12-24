package io.github.hesamsharifi910.logs.collectors

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import io.github.hesamsharifi910.logs.data.LogCategory
import io.github.hesamsharifi910.logs.data.LogEventType
import io.github.hesamsharifi910.logs.data.LogRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Dynamically observes screen ON/OFF and lock-screen unlock broadcasts.
 * Also notifies AppActivityCollector so 5s foreground polling pauses when screen is off.
 */
class ScreenLockCollector(
  private val context: Context,
  private val repository: LogRepository,
  private val scope: CoroutineScope,
  private val onScreenInteractiveChanged: (Boolean) -> Unit
) {
  private var isRegistered = false

  private val receiver = object : BroadcastReceiver() {
    override fun onReceive(ctx: Context?, intent: Intent?) {
      val action = intent?.action ?: return
      val timestamp = System.currentTimeMillis()
      when (action) {
        Intent.ACTION_SCREEN_ON -> {
          onScreenInteractiveChanged(true)
          emit(LogEventType.SCREEN_ON, "Screen", action, timestamp)
        }
        Intent.ACTION_SCREEN_OFF -> {
          onScreenInteractiveChanged(false)
          emit(LogEventType.SCREEN_OFF, "Screen", action, timestamp)
        }
        Intent.ACTION_USER_PRESENT -> {
          emit(LogEventType.DEVICE_UNLOCKED, "Device", action, timestamp)
        }
      }
    }
  }

  fun start() {
    if (isRegistered) return
    isRegistered = true
    try {
      val filter = IntentFilter().apply {
        addAction(Intent.ACTION_SCREEN_ON)
        addAction(Intent.ACTION_SCREEN_OFF)
        addAction(Intent.ACTION_USER_PRESENT)
      }
      ContextCompat.registerReceiver(
        context,
        receiver,
        filter,
        ContextCompat.RECEIVER_EXPORTED
      )
    } catch (_: Exception) {
      isRegistered = false
    }
  }

  fun stop() {
    if (!isRegistered) return
    isRegistered = false
    runCatching { context.unregisterReceiver(receiver) }
  }

  private fun emit(eventType: LogEventType, subject: String, source: String, timestamp: Long) {
    scope.launch(Dispatchers.IO) {
      repository.recordEvent(
        category = LogCategory.SCREEN,
        eventType = eventType,
        subjectLabel = subject,
        sourceMetadata = source,
        timestampMillis = timestamp
      )
    }
  }
}
