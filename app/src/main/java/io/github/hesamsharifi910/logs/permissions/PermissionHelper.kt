package io.github.hesamsharifi910.logs.permissions

import android.Manifest
import android.app.AppOpsManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.SensorPrivacyManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

enum class CapabilityAvailability {
  ACTIVE,
  NEEDS_PERMISSION,
  UNSUPPORTED
}

data class PrivacyCapabilityDetails(
  val deviceReportsCameraToggle: Boolean,
  val deviceReportsMicToggle: Boolean,
  val availability: CapabilityAvailability
)

data class PermissionSnapshot(
  val usageAccessGranted: Boolean,
  val notificationsGranted: Boolean,
  val bluetoothAdapterPresent: Boolean,
  val privacyDetails: PrivacyCapabilityDetails
) {
  val hasMissingActionablePermission: Boolean
    get() = !usageAccessGranted || !notificationsGranted
}

object PermissionHelper {
  fun hasUsageAccess(context: Context): Boolean {
    return try {
      val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
        ?: return false
      val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        appOps.unsafeCheckOpNoThrow(
          AppOpsManager.OPSTR_GET_USAGE_STATS,
          Process.myUid(),
          context.packageName
        )
      } else {
        @Suppress("DEPRECATION")
        appOps.checkOpNoThrow(
          AppOpsManager.OPSTR_GET_USAGE_STATS,
          Process.myUid(),
          context.packageName
        )
      }
      mode == AppOpsManager.MODE_ALLOWED
    } catch (_: Exception) {
      false
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
    return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
  }

  fun hasBluetoothAdapter(context: Context): Boolean {
    return try {
      val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
      manager?.adapter != null
    } catch (_: Exception) {
      false
    }
  }

  /**
   * Honest capability check for device-wide Camera & Microphone privacy switches.
   * On Android 12+ (API 31+), SensorPrivacyManager.supportsSensorToggle() is public,
   * however observing or reading the live toggle state requires the privileged system
   * permission OBSERVE_SENSOR_PRIVACY which ordinary third-party apps cannot hold.
   */
  fun inspectPrivacyToggleCapability(context: Context): PrivacyCapabilityDetails {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
      return PrivacyCapabilityDetails(
        deviceReportsCameraToggle = false,
        deviceReportsMicToggle = false,
        availability = CapabilityAvailability.UNSUPPORTED
      )
    }
    return try {
      val spm = context.getSystemService(SensorPrivacyManager::class.java)
      val supportsCamera = spm?.supportsSensorToggle(
        SensorPrivacyManager.TOGGLE_TYPE_SOFTWARE,
        SensorPrivacyManager.Sensors.CAMERA
      ) == true
      val supportsMic = spm?.supportsSensorToggle(
        SensorPrivacyManager.TOGGLE_TYPE_SOFTWARE,
        SensorPrivacyManager.Sensors.MICROPHONE
      ) == true
      PrivacyCapabilityDetails(
        deviceReportsCameraToggle = supportsCamera,
        deviceReportsMicToggle = supportsMic,
        // Always unsupported for standard third-party apps due to privileged OBSERVE_SENSOR_PRIVACY
        availability = CapabilityAvailability.UNSUPPORTED
      )
    } catch (_: Exception) {
      PrivacyCapabilityDetails(
        deviceReportsCameraToggle = false,
        deviceReportsMicToggle = false,
        availability = CapabilityAvailability.UNSUPPORTED
      )
    }
  }

  fun snapshot(context: Context): PermissionSnapshot {
    return PermissionSnapshot(
      usageAccessGranted = hasUsageAccess(context),
      notificationsGranted = hasNotificationPermission(context),
      bluetoothAdapterPresent = hasBluetoothAdapter(context),
      privacyDetails = inspectPrivacyToggleCapability(context)
    )
  }

  fun openUsageAccessSettings(context: Context) {
    val specificIntent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
      data = Uri.parse("package:${context.packageName}")
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val fallbackIntent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
      context.startActivity(specificIntent)
    } catch (_: Exception) {
      try {
        context.startActivity(fallbackIntent)
      } catch (_: Exception) {
        openAppDetailsSettings(context)
      }
    }
  }

  fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
      putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
      context.startActivity(intent)
    } catch (_: Exception) {
      openAppDetailsSettings(context)
    }
  }

  private fun openAppDetailsSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
      data = Uri.parse("package:${context.packageName}")
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
  }
}
