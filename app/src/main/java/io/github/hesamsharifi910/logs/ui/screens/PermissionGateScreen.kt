package io.github.hesamsharifi910.logs.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.hesamsharifi910.logs.permissions.PermissionSnapshot
import io.github.hesamsharifi910.logs.ui.strings.LogsStrings
import io.github.hesamsharifi910.logs.ui.theme.EmeraldCore
import io.github.hesamsharifi910.logs.ui.theme.EmeraldGlow
import io.github.hesamsharifi910.logs.ui.theme.GraphiteElevated
import io.github.hesamsharifi910.logs.ui.theme.GraphiteSurface
import io.github.hesamsharifi910.logs.ui.theme.HairlineBorder
import io.github.hesamsharifi910.logs.ui.theme.ObsidianVoid
import io.github.hesamsharifi910.logs.ui.theme.StatusAmber
import io.github.hesamsharifi910.logs.ui.theme.TextMuted
import io.github.hesamsharifi910.logs.ui.theme.TextPrimary
import io.github.hesamsharifi910.logs.ui.theme.TextSecondary
import io.github.hesamsharifi910.logs.ui.theme.VioletCore
import io.github.hesamsharifi910.logs.ui.theme.VioletGlow
import kotlinx.coroutines.delay

@Composable
fun PermissionGateScreen(
  strings: LogsStrings,
  snapshot: PermissionSnapshot,
  revokedPermissionName: String?,
  hasSavedHistory: Boolean,
  onOpenUsageSettings: () -> Unit,
  onRequestNotifications: () -> Unit,
  onToggleLanguage: () -> Unit,
  onOpenSavedHistory: () -> Unit,
  onContinueReady: () -> Unit
) {
  val grantedCount = listOf(
    snapshot.usageAccessGranted,
    snapshot.notificationsGranted
  ).count { it }
  val allReady = grantedCount == 2

  var revealStep by remember { mutableStateOf(0) }
  LaunchedEffect(Unit) {
    revealStep = 1
    delay(90)
    revealStep = 2
    delay(110)
    revealStep = 3
  }

  val progress by animateFloatAsState(
    targetValue = grantedCount / 2f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioLowBouncy,
      stiffness = Spring.StiffnessLow
    ),
    label = "gateProgress"
  )

  val accent by animateColorAsState(
    targetValue = if (allReady) EmeraldCore else if (revokedPermissionName != null) StatusAmber else VioletCore,
    animationSpec = tween(500, easing = FastOutSlowInEasing),
    label = "gateAccent"
  )
  val glowColor by animateColorAsState(
    targetValue = if (allReady) EmeraldGlow else if (revokedPermissionName != null) StatusAmber else VioletGlow,
    animationSpec = tween(500, easing = FastOutSlowInEasing),
    label = "gateGlow"
  )

  val infinite = rememberInfiniteTransition(label = "gateAurora")
  val drift by infinite.animateFloat(
    initialValue = -0.06f,
    targetValue = 0.06f,
    animationSpec = infiniteRepeatable(
      animation = tween(5000, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "gateDrift"
  )
  val pulse by infinite.animateFloat(
    initialValue = 0.94f,
    targetValue = 1.07f,
    animationSpec = infiniteRepeatable(
      animation = tween(2400, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "gatePulse"
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(ObsidianVoid)
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width * (0.5f + drift), size.height * 0.2f)
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            glowColor.copy(alpha = 0.28f),
            glowColor.copy(alpha = 0.08f),
            Color.Transparent
          ),
          center = center,
          radius = size.minDimension * 0.9f * pulse
        ),
        radius = size.minDimension * 0.9f * pulse,
        center = center
      )
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .navigationBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // Top row: brand + language switch
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 560.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = strings.brandTitle,
          style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 6.sp),
          color = TextPrimary
        )
        Surface(
          color = GraphiteSurface.copy(alpha = 0.78f),
          shape = RoundedCornerShape(999.dp),
          modifier = Modifier
            .border(1.dp, HairlineBorder, RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onToggleLanguage)
            .testTag("gate_language_toggle")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
              imageVector = Icons.Outlined.Language,
              contentDescription = strings.languageButtonLabel,
              tint = TextSecondary,
              modifier = Modifier.size(16.dp)
            )
            Text(
              text = strings.languageButtonLabel,
              style = MaterialTheme.typography.labelMedium,
              color = TextPrimary
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(28.dp))

      // Animated hero shield icon
      AnimatedVisibility(
        visible = revealStep >= 1,
        enter = fadeIn(tween(400)) + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy))
      ) {
        Box(
          modifier = Modifier
            .size(84.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.14f))
            .border(1.5.dp, accent.copy(alpha = 0.5f), CircleShape),
          contentAlignment = Alignment.Center
        ) {
          AnimatedContent(
            targetState = allReady,
            transitionSpec = {
              (scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn()) togetherWith
                (scaleOut() + fadeOut())
            },
            label = "gateHeroIcon"
          ) { ready ->
            Icon(
              imageVector = if (ready) Icons.Outlined.Check else Icons.Outlined.Shield,
              contentDescription = null,
              tint = accent,
              modifier = Modifier.size(38.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 560.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Text(
          text = strings.gateTitle,
          style = MaterialTheme.typography.headlineSmall,
          color = TextPrimary,
          textAlign = TextAlign.Center
        )
        Text(
          text = strings.gateSubtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
          textAlign = TextAlign.Center
        )
      }

      // Revocation auto-stop banner
      AnimatedVisibility(
        visible = revokedPermissionName != null,
        enter = slideInVertically { -it / 2 } + fadeIn(),
        exit = fadeOut()
      ) {
        Surface(
          color = StatusAmber.copy(alpha = 0.14f),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .padding(top = 18.dp)
            .border(1.dp, StatusAmber.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .testTag("gate_revoked_banner")
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(
              imageVector = Icons.Outlined.WarningAmber,
              contentDescription = null,
              tint = StatusAmber,
              modifier = Modifier.size(20.dp)
            )
            Text(
              text = strings.gateRevokedBanner(revokedPermissionName.orEmpty()),
              style = MaterialTheme.typography.bodySmall,
              color = TextPrimary,
              modifier = Modifier.weight(1f)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(22.dp))

      // Progress track
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 560.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = strings.gateProgressLabel(grantedCount, 2),
            style = MaterialTheme.typography.labelMedium,
            color = accent
          )
        }
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(GraphiteElevated)
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth(progress)
              .fillMaxHeight()
              .clip(RoundedCornerShape(999.dp))
              .background(
                Brush.horizontalGradient(listOf(accent.copy(alpha = 0.7f), accent))
              )
          )
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Permission Card 1: Usage Access
      AnimatedVisibility(
        visible = revealStep >= 2,
        enter = slideInVertically(
          animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
          initialOffsetY = { it / 2 }
        ) + fadeIn(tween(350))
      ) {
        GatePermissionCard(
          icon = Icons.Outlined.Apps,
          title = strings.permUsageTitle,
          description = strings.permUsageDesc,
          granted = snapshot.usageAccessGranted,
          grantedLabel = strings.statusGranted,
          neededLabel = strings.statusNeeded,
          buttonLabel = strings.actionOpenSettings,
          onClick = onOpenUsageSettings,
          testTag = "gate_grant_usage_button"
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Permission Card 2: Notifications
      val notifButtonLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        strings.actionRequestNotif
      } else {
        strings.actionOpenSettings
      }
      AnimatedVisibility(
        visible = revealStep >= 3,
        enter = slideInVertically(
          animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
          initialOffsetY = { it / 2 }
        ) + fadeIn(tween(380))
      ) {
        GatePermissionCard(
          icon = Icons.Outlined.Notifications,
          title = strings.permNotifTitle,
          description = strings.permNotifDesc,
          granted = snapshot.notificationsGranted,
          grantedLabel = strings.statusGranted,
          neededLabel = strings.statusNeeded,
          buttonLabel = notifButtonLabel,
          onClick = onRequestNotifications,
          testTag = "gate_grant_notif_button"
        )
      }

      Spacer(modifier = Modifier.height(22.dp))

      AnimatedVisibility(
        visible = allReady,
        enter = fadeIn() + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy))
      ) {
        Button(
          onClick = onContinueReady,
          colors = ButtonDefaults.buttonColors(
            containerColor = EmeraldCore,
            contentColor = ObsidianVoid
          ),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .height(54.dp)
            .testTag("gate_continue_button")
        ) {
          Text(
            text = strings.gateContinueButton,
            style = MaterialTheme.typography.titleMedium
          )
        }
      }

      if (hasSavedHistory) {
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(
          onClick = onOpenSavedHistory,
          modifier = Modifier
            .height(48.dp)
            .testTag("gate_view_history_button")
        ) {
          Icon(
            imageVector = Icons.Outlined.Terminal,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(text = strings.gateViewHistoryLink, color = TextSecondary)
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      Text(
        text = strings.gatePrivacyFootnote,
        style = MaterialTheme.typography.bodySmall,
        color = TextMuted,
        textAlign = TextAlign.Center,
        modifier = Modifier
          .widthIn(max = 520.dp)
          .padding(bottom = 12.dp)
      )
    }
  }
}

@Composable
private fun GatePermissionCard(
  icon: ImageVector,
  title: String,
  description: String,
  granted: Boolean,
  grantedLabel: String,
  neededLabel: String,
  buttonLabel: String,
  onClick: () -> Unit,
  testTag: String
) {
  val statusColor by animateColorAsState(
    targetValue = if (granted) EmeraldCore else StatusAmber,
    animationSpec = tween(360),
    label = "permCardColor"
  )

  Surface(
    color = GraphiteSurface.copy(alpha = 0.94f),
    shape = RoundedCornerShape(20.dp),
    modifier = Modifier
      .fillMaxWidth()
      .widthIn(max = 560.dp)
      .border(
        width = 1.dp,
        color = if (granted) EmeraldCore.copy(alpha = 0.4f) else HairlineBorder,
        shape = RoundedCornerShape(20.dp)
      )
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(statusColor.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center
        ) {
          AnimatedContent(
            targetState = granted,
            transitionSpec = {
              (scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn()) togetherWith
                (scaleOut() + fadeOut())
            },
            label = "permIcon"
          ) { isOk ->
            Icon(
              imageVector = if (isOk) Icons.Outlined.Check else icon,
              contentDescription = title,
              tint = statusColor,
              modifier = Modifier.size(20.dp)
            )
          }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
          modifier = Modifier.weight(1f)
        )
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(statusColor.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
          Text(
            text = if (granted) grantedLabel else neededLabel,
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

      AnimatedVisibility(visible = !granted) {
        Button(
          onClick = onClick,
          colors = ButtonDefaults.buttonColors(
            containerColor = VioletCore,
            contentColor = ObsidianVoid
          ),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag(testTag)
        ) {
          Text(
            text = buttonLabel,
            style = MaterialTheme.typography.labelMedium
          )
        }
      }
    }
  }
}
