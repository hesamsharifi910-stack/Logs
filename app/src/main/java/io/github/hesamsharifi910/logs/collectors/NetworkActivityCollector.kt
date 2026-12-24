package io.github.hesamsharifi910.logs.collectors

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import androidx.core.content.ContextCompat
import io.github.hesamsharifi910.logs.data.LogCategory
import io.github.hesamsharifi910.logs.data.LogEventType
import io.github.hesamsharifi910.logs.data.LogRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Observes Wi-Fi toggle changes and connectivity state transitions using public Android APIs.
 * Privacy guarantee: never reads or stores SSIDs, BSSIDs, passwords, or IP addresses.
 */
class NetworkActivityCollector(
  private val context: Context,
  private val repository: LogRepository,
  private val scope: CoroutineScope
) {
  private val connectivityManager: ConnectivityManager? =
    context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

  private var isRegistered = false
  private var lastWifiState: Int? = null
  private var lastTransport: String? = null
  private var lastValidated: Boolean? = null

  private val wifiStateReceiver = object : BroadcastReceiver() {
    override fun onReceive(ctx: Context?, intent: Intent?) {
      if (intent?.action != WifiManager.WIFI_STATE_CHANGED_ACTION) return
      val state = intent.getIntExtra(WifiManager.EXTRA_WIFI_STATE, WifiManager.WIFI_STATE_UNKNOWN)
      if (state == lastWifiState) return
      when (state) {
        WifiManager.WIFI_STATE_ENABLED -> {
          // Avoid emitting initial sticky broadcast on startup unless transitioning
          if (lastWifiState != null) {
            emit(LogEventType.WIFI_ENABLED, "Wi-Fi", "WifiManager.WIFI_STATE_CHANGED_ACTION")
          }
          lastWifiState = state
        }
        WifiManager.WIFI_STATE_DISABLED -> {
          if (lastWifiState != null) {
            emit(LogEventType.WIFI_DISABLED, "Wi-Fi", "WifiManager.WIFI_STATE_CHANGED_ACTION")
          }
          lastWifiState = state
        }
      }
    }
  }

  private val networkCallback = object : ConnectivityManager.NetworkCallback() {
    override fun onAvailable(network: Network) {
      val caps = connectivityManager?.getNetworkCapabilities(network)
      val transport = describeTransport(caps)
      lastTransport = transport
      emit(LogEventType.NETWORK_AVAILABLE, transport, "ConnectivityManager.onAvailable")
    }

    override fun onLost(network: Network) {
      lastTransport = null
      lastValidated = false
      emit(LogEventType.NETWORK_LOST, "Network", "ConnectivityManager.onLost")
    }

    override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
      val transport = describeTransport(caps)
      if (lastTransport != null && lastTransport != transport && transport != "Unknown") {
        lastTransport = transport
        emit(LogEventType.NETWORK_TYPE_CHANGED, transport, "ConnectivityManager.onCapabilitiesChanged")
      } else if (lastTransport == null) {
        lastTransport = transport
      }

      val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
      if (lastValidated != null && lastValidated != validated) {
        if (validated) {
          emit(LogEventType.INTERNET_RESTORED, transport, "NET_CAPABILITY_VALIDATED")
        } else {
          emit(LogEventType.INTERNET_LOST, transport, "NET_CAPABILITY_VALIDATED")
        }
      }
      lastValidated = validated
    }
  }

  fun start() {
    if (isRegistered) return
    isRegistered = true
    lastWifiState = null
    lastTransport = null
    lastValidated = null

    try {
      val filter = IntentFilter(WifiManager.WIFI_STATE_CHANGED_ACTION)
      ContextCompat.registerReceiver(
        context,
        wifiStateReceiver,
        filter,
        ContextCompat.RECEIVER_EXPORTED
      )
    } catch (_: Exception) {
      // Ignore if broadcast cannot be registered on device variant
    }

    try {
      connectivityManager?.registerDefaultNetworkCallback(networkCallback)
    } catch (_: Exception) {
      // Ignore SecurityException or unsupported network callback edge cases
    }
  }

  fun stop() {
    if (!isRegistered) return
    isRegistered = false
    runCatching { context.unregisterReceiver(wifiStateReceiver) }
    runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
  }

  private fun describeTransport(caps: NetworkCapabilities?): String {
    if (caps == null) return "Unknown"
    return when {
      caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
      caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile data"
      caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
      caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
      caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> "Bluetooth tethering"
      else -> "Unknown"
    }
  }

  private fun emit(eventType: LogEventType, subject: String, source: String) {
    val timestamp = System.currentTimeMillis()
    scope.launch(Dispatchers.IO) {
      repository.recordEvent(
        category = LogCategory.NETWORK,
        eventType = eventType,
        subjectLabel = subject,
        sourceMetadata = source,
        timestampMillis = timestamp
      )
    }
  }
}
