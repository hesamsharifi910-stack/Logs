package io.github.hesamsharifi910.logs.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.hesamsharifi910.logs.data.AppLanguage
import io.github.hesamsharifi910.logs.data.LogEntry
import io.github.hesamsharifi910.logs.data.LogMessageFormatter
import io.github.hesamsharifi910.logs.ui.strings.LogsStrings
import io.github.hesamsharifi910.logs.ui.theme.EmeraldCore
import io.github.hesamsharifi910.logs.ui.theme.EmeraldGlow
import io.github.hesamsharifi910.logs.ui.theme.GraphiteElevated
import io.github.hesamsharifi910.logs.ui.theme.GraphiteSurface
import io.github.hesamsharifi910.logs.ui.theme.HairlineBorder
import io.github.hesamsharifi910.logs.ui.theme.JetBrainsMonoFontFamily
import io.github.hesamsharifi910.logs.ui.theme.ObsidianVoid
import io.github.hesamsharifi910.logs.ui.theme.StatusAmber
import io.github.hesamsharifi910.logs.ui.theme.TextMuted
import io.github.hesamsharifi910.logs.ui.theme.TextPrimary
import io.github.hesamsharifi910.logs.ui.theme.TextSecondary
import io.github.hesamsharifi910.logs.ui.theme.VioletCore
import io.github.hesamsharifi910.logs.ui.theme.VioletGlow
import io.github.hesamsharifi910.logs.ui.viewmodel.MainUiState

@Composable
fun MainLogsScreen(
  uiState: MainUiState,
  strings: LogsStrings,
  onToggleLogging: () -> Unit,
  onOpenTerminal: () -> Unit,
  onOpenPermissions: () -> Unit,
  onToggleLanguage: () -> Unit,
  onOpenUsageSettings: () -> Unit
) {
  val haptics = LocalHapticFeedback.current
  val isRecording = uiState.isRecording

  var entered by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { entered = true }

  val coreAccent by animateColorAsState(
    targetValue = if (isRecording) EmeraldCore else VioletCore,
    animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
    label = "coreAccent"
  )
  val glowAccent by animateColorAsState(
    targetValue = if (isRecording) EmeraldGlow else VioletGlow,
    animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
    label = "glowAccent"
  )

  val infinite = rememberInfiniteTransition(label = "mainAmbientMotion")
  val pulseScale by infinite.animateFloat(
    initialValue = 0.93f,
    targetValue = 1.09f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "pulseScale"
  )
  val auroraDriftX by infinite.animateFloat(
    initialValue = -0.09f,
    targetValue = 0.09f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 7200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "auroraDriftX"
  )
  val auroraDriftY by infinite.animateFloat(
    initialValue = -0.03f,
    targetValue = 0.04f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 5800, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "auroraDriftY"
  )
  val orbitalRotation by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 5400, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "orbitalRotation"
  )
  val sonarProgress1 by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "sonar1"
  )
  val sonarProgress2 by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2400, delayMillis = 1200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "sonar2"
  )
  val statusDotAlpha by infinite.animateFloat(
    initialValue = 0.45f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "dotAlpha"
  )

  val effectivePulse = if (isRecording) pulseScale else 0.99f

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(ObsidianVoid)
  ) {
    // Multi-layered drifting aurora glow centered near top-middle
    Canvas(modifier = Modifier.fillMaxSize()) {
      val primaryCenter = Offset(size.width * (0.5f + auroraDriftX * 0.6f), size.height * (0.26f + auroraDriftY))
      val primaryRadius = size.minDimension * 0.88f * effectivePulse
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            glowAccent.copy(alpha = if (isRecording) 0.30f else 0.25f),
            glowAccent.copy(alpha = 0.11f),
            glowAccent.copy(alpha = 0.03f),
            Color.Transparent
          ),
          center = primaryCenter,
          radius = primaryRadius
        ),
        radius = primaryRadius,
        center = primaryCenter
      )

      val secondaryCenter = Offset(size.width * (0.5f - auroraDriftX), size.height * (0.16f - auroraDriftY * 0.5f))
      val secondaryRadius = size.minDimension * 0.52f * effectivePulse
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            coreAccent.copy(alpha = if (isRecording) 0.22f else 0.16f),
            coreAccent.copy(alpha = 0.05f),
            Color.Transparent
          ),
          center = secondaryCenter,
          radius = secondaryRadius
        ),
        radius = secondaryRadius,
        center = secondaryCenter
      )
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // Top minimal bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 600.dp)
          .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = strings.brandTitle,
          style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 6.sp),
          color = TextPrimary
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
          Surface(
            color = GraphiteSurface.copy(alpha = 0.72f),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
              .border(1.dp, HairlineBorder, RoundedCornerShape(999.dp))
              .clip(RoundedCornerShape(999.dp))
              .clickable(onClick = onToggleLanguage)
              .testTag("language_toggle_button")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
              Icon(
                imageVector = Icons.Outlined.Language,
                contentDescription = strings.languageButtonLabel,
                tint = TextSecondary,
                modifier = Modifier.size(16.dp)
              )
              AnimatedContent(
                targetState = strings.languageButtonLabel,
                transitionSpec = {
                  (slideInVertically { it } + fadeIn()) togetherWith
                    (slideOutVertically { -it } + fadeOut())
                },
                label = "langLabel"
              ) { label ->
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelMedium,
                  color = TextPrimary
                )
              }
            }
          }

          Box {
            IconButton(
              onClick = onOpenPermissions,
              modifier = Modifier.testTag("permissions_button")
            ) {
              Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = strings.permissionsTooltip,
                tint = if (uiState.permissions.hasMissingActionablePermission) {
                  StatusAmber
                } else {
                  TextSecondary
                },
                modifier = Modifier.size(22.dp)
              )
            }
            if (uiState.permissions.hasMissingActionablePermission) {
              Box(
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .padding(top = 10.dp, end = 10.dp)
                  .size(8.dp)
                  .graphicsLayer { alpha = statusDotAlpha }
                  .clip(CircleShape)
                  .background(StatusAmber)
              )
            }
          }
        }
      }

      // Permission revoked warning banner
      AnimatedVisibility(
        visible = uiState.usageRevokedDuringSession,
        enter = slideInVertically { -it / 2 } + fadeIn(),
        exit = slideOutVertically { -it / 2 } + fadeOut()
      ) {
        Surface(
          color = StatusAmber.copy(alpha = 0.14f),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .padding(top = 10.dp)
            .border(1.dp, StatusAmber.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            .clickable(onClick = onOpenUsageSettings)
            .testTag("usage_revoked_banner")
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(
              imageVector = Icons.Outlined.WarningAmber,
              contentDescription = null,
              tint = StatusAmber,
              modifier = Modifier.size(18.dp)
            )
            Text(
              text = strings.usageRevokedBanner,
              style = MaterialTheme.typography.bodySmall,
              color = TextPrimary,
              modifier = Modifier.weight(1f)
            )
            Text(
              text = strings.grantLabel,
              style = MaterialTheme.typography.labelMedium,
              color = StatusAmber
            )
          }
        }
      }

      // Upper-center kinetic ON/OFF power control orb
      Box(
        modifier = Modifier
          .weight(1.15f)
          .fillMaxWidth(),
        contentAlignment = Alignment.Center
      ) {
        androidx.compose.animation.AnimatedVisibility(
          visible = entered,
          enter = fadeIn(tween(450)) + scaleIn(
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
            initialScale = 0.85f
          )
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
          ) {
            PowerControlOrb(
              isRecording = isRecording,
              coreAccent = coreAccent,
              glowAccent = glowAccent,
              pulseScale = effectivePulse,
              orbitalRotation = orbitalRotation,
              sonar1 = sonarProgress1,
              sonar2 = sonarProgress2,
              statusLabel = if (isRecording) strings.statusRecording else strings.statusOff,
              contentDescription = if (isRecording) {
                strings.powerToggleCdStop
              } else {
                strings.powerToggleCdStart
              },
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggleLogging()
              }
            )

            // Pulsing live subtitle crossfade
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(7.dp)
                  .graphicsLayer { alpha = if (isRecording) statusDotAlpha else 0.7f }
                  .clip(CircleShape)
                  .background(coreAccent)
              )
              AnimatedContent(
                targetState = if (isRecording) strings.subtitleActive else strings.subtitleInactive,
                transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(200)) },
                label = "subtitleSwitch"
              ) { subtitle ->
                Text(
                  text = subtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = TextSecondary
                )
              }
            }
          }
        }
      }

      // Bottom elevated latest-five activity panel (English-only LTR lines)
      AnimatedVisibility(
        visible = entered,
        enter = slideInVertically(
          animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
          initialOffsetY = { it / 2 }
        ) + fadeIn(tween(420))
      ) {
        LatestFivePanel(
          entries = uiState.latestFiveChronological,
          totalCount = uiState.totalCount,
          strings = strings,
          accentColor = coreAccent,
          onClick = onOpenTerminal,
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .navigationBarsPadding()
            .padding(bottom = 18.dp)
        )
      }
    }
  }
}

@Composable
private fun PowerControlOrb(
  isRecording: Boolean,
  coreAccent: Color,
  glowAccent: Color,
  pulseScale: Float,
  orbitalRotation: Float,
  sonar1: Float,
  sonar2: Float,
  statusLabel: String,
  contentDescription: String,
  onClick: () -> Unit
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val pressScale by animateFloatAsState(
    targetValue = if (isPressed) 0.92f else 1f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium
    ),
    label = "orbPressScale"
  )
  val iconRotation by animateFloatAsState(
    targetValue = if (isRecording) 360f else 0f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioLowBouncy,
      stiffness = Spring.StiffnessLow
    ),
    label = "iconSpin"
  )

  Box(
    modifier = Modifier
      .size(236.dp)
      .graphicsLayer {
        scaleX = pressScale
        scaleY = pressScale
      },
    contentAlignment = Alignment.Center
  ) {
    // Expanding sonar shockwave rings, ambient halo & sweeping orbital arc
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val haloRadius = (size.minDimension / 2f) * pulseScale
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            glowAccent.copy(alpha = if (isRecording) 0.34f else 0.22f),
            glowAccent.copy(alpha = 0.08f),
            Color.Transparent
          ),
          center = center,
          radius = haloRadius
        ),
        radius = haloRadius,
        center = center
      )

      if (isRecording) {
        val base = size.minDimension * 0.34f
        val maxExpand = size.minDimension * 0.16f
        val r1 = base + maxExpand * sonar1
        val r2 = base + maxExpand * sonar2
        drawCircle(
          color = coreAccent.copy(alpha = (1f - sonar1) * 0.38f),
          radius = r1,
          center = center,
          style = Stroke(width = 1.5.dp.toPx())
        )
        drawCircle(
          color = coreAccent.copy(alpha = (1f - sonar2) * 0.32f),
          radius = r2,
          center = center,
          style = Stroke(width = 1.2.dp.toPx())
        )
      }

      // Base perimeter ring
      val orbitDiameter = size.minDimension * 0.80f
      val orbitTopLeft = Offset(center.x - orbitDiameter / 2f, center.y - orbitDiameter / 2f)
      drawCircle(
        color = coreAccent.copy(alpha = if (isRecording) 0.26f else 0.20f),
        radius = orbitDiameter / 2f,
        center = center,
        style = Stroke(width = 1.2.dp.toPx())
      )

      // Smoothly rotating segmented orbital arcs
      val sweepAlpha = if (isRecording) 0.88f else 0.32f
      drawArc(
        color = coreAccent.copy(alpha = sweepAlpha),
        startAngle = orbitalRotation,
        sweepAngle = if (isRecording) 68f else 42f,
        useCenter = false,
        topLeft = orbitTopLeft,
        size = Size(orbitDiameter, orbitDiameter),
        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
      )
      drawArc(
        color = coreAccent.copy(alpha = sweepAlpha * 0.65f),
        startAngle = orbitalRotation + 180f,
        sweepAngle = if (isRecording) 46f else 28f,
        useCenter = false,
        topLeft = orbitTopLeft,
        size = Size(orbitDiameter, orbitDiameter),
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
      )
    }

    // Tactile clickable disc
    Surface(
      color = GraphiteSurface,
      shape = CircleShape,
      shadowElevation = if (isRecording) 18.dp else 8.dp,
      modifier = Modifier
        .size(162.dp)
        .clip(CircleShape)
        .background(
          brush = Brush.verticalGradient(
            colors = listOf(
              if (isRecording) Color(0xFF0E231A) else Color(0xFF171324),
              GraphiteSurface
            )
          )
        )
        .border(
          width = 2.dp,
          brush = Brush.verticalGradient(
            colors = listOf(
              coreAccent.copy(alpha = 0.92f),
              coreAccent.copy(alpha = 0.32f)
            )
          ),
          shape = CircleShape
        )
        .clickable(
          interactionSource = interactionSource,
          indication = ripple(color = coreAccent),
          onClickLabel = contentDescription,
          onClick = onClick
        )
        .testTag("main_power_toggle_button")
    ) {
      Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
      ) {
        Icon(
          imageVector = Icons.Filled.PowerSettingsNew,
          contentDescription = contentDescription,
          tint = coreAccent,
          modifier = Modifier
            .size(46.dp)
            .graphicsLayer { rotationZ = iconRotation }
        )
        Spacer(modifier = Modifier.height(10.dp))
        AnimatedContent(
          targetState = statusLabel,
          transitionSpec = {
            (slideInVertically { it / 2 } + fadeIn(tween(240)) + scaleIn(initialScale = 0.9f)) togetherWith
              (slideOutVertically { -it / 2 } + fadeOut(tween(180)) + scaleOut(targetScale = 0.9f))
          },
          label = "orbStatusFlip"
        ) { label ->
          Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(letterSpacing = 1.8.sp),
            color = if (isRecording) EmeraldCore else TextPrimary
          )
        }
      }
    }
  }
}

@Composable
private fun LatestFivePanel(
  entries: List<LogEntry>,
  totalCount: Int,
  strings: LogsStrings,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val panelScale by animateFloatAsState(
    targetValue = if (isPressed) 0.985f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
    label = "previewScale"
  )

  Surface(
    color = GraphiteSurface.copy(alpha = 0.92f),
    shape = RoundedCornerShape(22.dp),
    tonalElevation = 4.dp,
    modifier = modifier
      .graphicsLayer {
        scaleX = panelScale
        scaleY = panelScale
      }
      .border(1.dp, HairlineBorder, RoundedCornerShape(22.dp))
      .clip(RoundedCornerShape(22.dp))
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(color = accentColor),
        onClick = onClick
      )
      .testTag("latest_logs_preview_panel")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(
            imageVector = Icons.Outlined.Terminal,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(16.dp)
          )
          Text(
            text = strings.latestActivityTitle,
            style = MaterialTheme.typography.titleSmall,
            color = TextSecondary
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          if (totalCount > 0) {
            AnimatedContent(
              targetState = totalCount,
              transitionSpec = {
                (slideInVertically { it } + fadeIn()) togetherWith
                  (slideOutVertically { -it } + fadeOut())
              },
              label = "previewCountRoll"
            ) { count ->
              Text(
                text = String.format(strings.totalEntriesFormat, count),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
              )
            }
          } else {
            Text(
              text = strings.tapToOpenTerminal,
              style = MaterialTheme.typography.labelMedium,
              color = TextMuted
            )
          }
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = strings.tapToOpenTerminal,
            tint = TextMuted,
            modifier = Modifier.size(18.dp)
          )
        }
      }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(1.dp)
          .background(HairlineBorder.copy(alpha = 0.7f))
      )

      if (entries.isEmpty()) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = strings.emptyLogsTitle,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
          )
          Text(
            text = strings.emptyLogsBody,
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
          )
        }
      } else {
        // Strictly English LTR monospace log lines regardless of outer UI language
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(GraphiteElevated.copy(alpha = 0.65f))
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            entries.forEach { entry ->
              val line = LogMessageFormatter.formatLine(entry, AppLanguage.EN)
              val description = line.removePrefix(entry.formattedTimestamp).trimStart()
              AnimatedContent(
                targetState = "${entry.id}:$line",
                transitionSpec = {
                  (slideInVertically { it / 2 } + fadeIn(tween(240))) togetherWith
                    fadeOut(tween(150))
                },
                label = "previewLine"
              ) {
                Text(
                  text = buildAnnotatedString {
                    withStyle(SpanStyle(color = accentColor.copy(alpha = 0.90f))) {
                      append(entry.formattedTimestamp)
                    }
                    append(" ")
                    withStyle(SpanStyle(color = TextPrimary.copy(alpha = 0.92f))) {
                      append(description)
                    }
                  },
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 11.5.sp,
                  lineHeight = 16.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }
        }
      }
    }
  }
}
