package io.github.hesamsharifi910.logs.collectors

import android.bluetooth.BluetoothAdapter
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
 * Observes Bluetooth adapter ON/OFF state transitions only.
 * Privacy guarantee: never scans or logs nearby device names, addresses, or connections.
 */
class BluetoothActivityCollector(
  private val context: Context,
  private val repository: LogRepository,
  private val scope: CoroutineScope
) {
  private var isRegistered = false

  private val receiver = object : BroadcastReceiver() {
    override fun onReceive(ctx: Context?, intent: Intent?) {
      if (intent?.action != BluetoothAdapter.ACTION_STATE_CHANGED) return
      val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
      val eventType = when (state) {
        BluetoothAdapter.STATE_ON -> LogEventType.BLUETOOTH_ENABLED
        BluetoothAdapter.STATE_OFF -> LogEventType.BLUETOOTH_DISABLED
        BluetoothAdapter.STATE_TURNING_ON -> LogEventType.BLUETOOTH_TURNING_ON
        BluetoothAdapter.STATE_TURNING_OFF -> LogEventType.BLUETOOTH_TURNING_OFF
        else -> return
      }
      val timestamp = System.currentTimeMillis()
      scope.launch(Dispatchers.IO) {
        repository.recordEvent(
          category = LogCategory.BLUETOOTH,
          eventType = eventType,
          subjectLabel = "Bluetooth",
          sourceMetadata = "BluetoothAdapter.ACTION_STATE_CHANGED",
          timestampMillis = timestamp
        )
      }
    }
  }

  fun start() {
    if (isRegistered) return
    isRegistered = true
    try {
      val filter = IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED)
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
}
