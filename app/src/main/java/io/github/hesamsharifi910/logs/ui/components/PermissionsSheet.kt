package io.github.hesamsharifi910.logs.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.ScreenLockPortrait
import androidx.compose.material.icons.outlined.VideocamOff
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.hesamsharifi910.logs.permissions.PermissionSnapshot
import io.github.hesamsharifi910.logs.ui.strings.LogsStrings
import io.github.hesamsharifi910.logs.ui.theme.EmeraldCore
import io.github.hesamsharifi910.logs.ui.theme.GraphiteElevated
import io.github.hesamsharifi910.logs.ui.theme.GraphiteSurface
import io.github.hesamsharifi910.logs.ui.theme.HairlineBorder
import io.github.hesamsharifi910.logs.ui.theme.ObsidianVoid
import io.github.hesamsharifi910.logs.ui.theme.StatusAmber
import io.github.hesamsharifi910.logs.ui.theme.TextMuted
import io.github.hesamsharifi910.logs.ui.theme.TextPrimary
import io.github.hesamsharifi910.logs.ui.theme.TextSecondary
import io.github.hesamsharifi910.logs.ui.theme.VioletCore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsSheet(
  strings: LogsStrings,
  snapshot: PermissionSnapshot,
  isStartPromptMode: Boolean,
  onOpenUsageSettings: () -> Unit,
  onRequestNotifications: () -> Unit,
  onStartNow: () -> Unit,
  onDismiss: () -> Unit
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = GraphiteSurface,
    contentColor = TextPrimary,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Text(
        text = strings.permSheetTitle,
        style = MaterialTheme.typography.headlineSmall,
        color = TextPrimary
      )
      Text(
        text = strings.permSheetSubtitle,
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary
      )

      Spacer(modifier = Modifier.height(4.dp))

      CapabilityRow(
        icon = Icons.Outlined.Apps,
        title = strings.permUsageTitle,
        description = strings.permUsageDesc,
        statusLabel = if (snapshot.usageAccessGranted) strings.statusGranted else strings.statusNeeded,
        statusColor = if (snapshot.usageAccessGranted) EmeraldCore else StatusAmber,
        actionLabel = if (!snapshot.usageAccessGranted) strings.actionOpenSettings else null,
        onAction = onOpenUsageSettings,
        actionTestTag = "open_usage_settings_button"
      )

      val showNotifAction = !snapshot.notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
      CapabilityRow(
        icon = Icons.Outlined.Notifications,
        title = strings.permNotifTitle,
        description = strings.permNotifDesc,
        statusLabel = if (snapshot.notificationsGranted) strings.statusGranted else strings.statusNeeded,
        statusColor = if (snapshot.notificationsGranted) EmeraldCore else StatusAmber,
        actionLabel = if (!snapshot.notificationsGranted) {
          if (showNotifAction) strings.actionRequestNotif else strings.actionOpenSettings
        } else null,
        onAction = onRequestNotifications,
        actionTestTag = "request_notif_permission_button"
      )

      CapabilityRow(
        icon = Icons.Outlined.Wifi,
        title = strings.permNetworkTitle,
        description = strings.permNetworkDesc,
        statusLabel = strings.statusActive,
        statusColor = EmeraldCore
      )

      CapabilityRow(
        icon = Icons.Outlined.Bluetooth,
        title = strings.permBtTitle,
        description = strings.permBtDesc,
        statusLabel = if (snapshot.bluetoothAdapterPresent) strings.statusActive else strings.statusUnavailable,
        statusColor = if (snapshot.bluetoothAdapterPresent) EmeraldCore else TextMuted
      )

      CapabilityRow(
        icon = Icons.Outlined.ScreenLockPortrait,
        title = strings.permScreenTitle,
        description = strings.permScreenDesc,
        statusLabel = strings.statusActive,
        statusColor = EmeraldCore
      )

      CapabilityRow(
        icon = Icons.Outlined.VideocamOff,
        title = strings.permPrivacyTitle,
        description = strings.permPrivacyDesc,
        statusLabel = strings.statusUnsupported,
        statusColor = TextMuted
      )

      Spacer(modifier = Modifier.height(6.dp))

      if (isStartPromptMode && snapshot.usageAccessGranted && snapshot.notificationsGranted) {
        Button(
          onClick = {
            onStartNow()
            onDismiss()
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = EmeraldCore,
            contentColor = ObsidianVoid
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("confirm_start_logging_button")
        ) {
          Text(
            text = strings.actionStartNow,
            style = MaterialTheme.typography.titleMedium
          )
        }
      }

      TextButton(
        onClick = onDismiss,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("close_permissions_sheet_button")
      ) {
        Text(text = strings.actionClose, color = TextSecondary)
      }
    }
  }
}

@Composable
private fun CapabilityRow(
  icon: ImageVector,
  title: String,
  description: String,
  statusLabel: String,
  statusColor: Color,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  actionTestTag: String? = null
) {
  Surface(
    color = GraphiteElevated,
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(statusColor.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = statusColor,
            modifier = Modifier.size(18.dp)
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
          modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(statusColor.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
          Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelMedium,
            color = statusColor
          )
        }
      }

      Text(
        text = description,
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary
      )

      if (actionLabel != null && onAction != null) {
        OutlinedButton(
          onClick = onAction,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .height(48.dp)
            .let { if (actionTestTag != null) it.testTag(actionTestTag) else it }
        ) {
          Text(text = actionLabel, color = TextPrimary)
        }
      }
    }
  }
}
