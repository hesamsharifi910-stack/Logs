package io.github.hesamsharifi910.logs.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.hesamsharifi910.logs.data.AppLanguage
import io.github.hesamsharifi910.logs.data.LogCategory
import io.github.hesamsharifi910.logs.data.LogEntry
import io.github.hesamsharifi910.logs.data.LogMessageFormatter
import io.github.hesamsharifi910.logs.data.TimeFilter
import io.github.hesamsharifi910.logs.ui.strings.LogsStrings
import io.github.hesamsharifi910.logs.ui.theme.EmeraldCore
import io.github.hesamsharifi910.logs.ui.theme.GraphiteElevated
import io.github.hesamsharifi910.logs.ui.theme.GraphiteSurface
import io.github.hesamsharifi910.logs.ui.theme.HairlineBorder
import io.github.hesamsharifi910.logs.ui.theme.JetBrainsMonoFontFamily
import io.github.hesamsharifi910.logs.ui.theme.ObsidianVoid
import io.github.hesamsharifi910.logs.ui.theme.StatusAmber
import io.github.hesamsharifi910.logs.ui.theme.StatusBlue
import io.github.hesamsharifi910.logs.ui.theme.StatusCyan
import io.github.hesamsharifi910.logs.ui.theme.StatusDanger
import io.github.hesamsharifi910.logs.ui.theme.TerminalDeep
import io.github.hesamsharifi910.logs.ui.theme.TextMuted
import io.github.hesamsharifi910.logs.ui.theme.TextPrimary
import io.github.hesamsharifi910.logs.ui.theme.TextSecondary
import io.github.hesamsharifi910.logs.ui.theme.VioletCore
import io.github.hesamsharifi910.logs.ui.viewmodel.TerminalFeedback
import io.github.hesamsharifi910.logs.ui.viewmodel.TerminalUiState
import io.github.hesamsharifi910.logs.ui.viewmodel.TerminalViewModel
import kotlinx.coroutines.launch

@Composable
fun TerminalViewerScreen(
  viewModel: TerminalViewModel,
  uiState: TerminalUiState,
  strings: LogsStrings,
  onBack: () -> Unit
) {
  BackHandler(onBack = onBack)

  val snackbarHostState = remember { SnackbarHostState() }
  val listState = rememberLazyListState()
  val coroutineScope = rememberCoroutineScope()
  var showFilterMenu by remember { mutableStateOf(false) }

  val infinite = rememberInfiniteTransition(label = "terminalPulse")
  val dotPulse by infinite.animateFloat(
    initialValue = 0.45f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(1200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "terminalDotPulse"
  )

  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/plain")
  ) { uri ->
    if (uri != null) {
      viewModel.exportToUri(uri)
    }
  }

  LaunchedEffect(viewModel, strings) {
    viewModel.feedback.collect { event ->
      val message = when (event) {
        is TerminalFeedback.ExportSuccess -> strings.exportSuccess(event.count, event.fileName)
        TerminalFeedback.ExportFailure -> strings.exportFailed
        is TerminalFeedback.DeleteSuccess -> strings.deleteSuccess(event.count)
      }
      snackbarHostState.showSnackbar(message)
    }
  }

  val shouldLoadMore by remember {
    derivedStateOf {
      val layoutInfo = listState.layoutInfo
      val total = layoutInfo.totalItemsCount
      val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
      total > 0 && lastVisible >= total - 15
    }
  }
  LaunchedEffect(shouldLoadMore, uiState.hasMoreOlder, uiState.isLoadingMore) {
    if (shouldLoadMore && uiState.hasMoreOlder && !uiState.isLoadingMore) {
      viewModel.loadOlderPage()
    }
  }

  val newestId = uiState.itemsNewestFirst.firstOrNull()?.id
  LaunchedEffect(newestId, uiState.autoScrollEnabled) {
    if (uiState.autoScrollEnabled && newestId != null && listState.firstVisibleItemIndex <= 2) {
      listState.animateScrollToItem(0)
    }
  }

  val isScrolledAwayFromBottom by remember {
    derivedStateOf { listState.firstVisibleItemIndex > 3 }
  }

  val activeFilterLabel = if (uiState.language == AppLanguage.FA) {
    uiState.selectedFilter.labelFa
  } else {
    uiState.selectedFilter.labelEn
  }

  Scaffold(
    containerColor = ObsidianVoid,
    snackbarHost = {
      SnackbarHost(snackbarHostState) { data ->
        Snackbar(
          snackbarData = data,
          containerColor = GraphiteElevated,
          contentColor = TextPrimary
        )
      }
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .imePadding()
    ) {
      // Compact 4-button toolbar strictly as requested
      Surface(
        color = GraphiteSurface,
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("terminal_back_button")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = strings.cdBack,
              tint = TextPrimary
            )
          }

          Spacer(modifier = Modifier.width(4.dp))

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.terminalTitle,
              style = MaterialTheme.typography.titleSmall,
              color = TextPrimary
            )
            AnimatedContent(
              targetState = "$activeFilterLabel · ${String.format(strings.recordsShownFormat, uiState.displayedCount)}",
              transitionSpec = {
                (slideInVertically { it / 2 } + fadeIn(tween(200))) togetherWith
                  (slideOutVertically { -it / 2 } + fadeOut(tween(140)))
              },
              label = "terminalHeaderCount"
            ) { caption ->
              Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldCore.copy(alpha = 0.88f),
                maxLines = 1
              )
            }
          }

          IconButton(
            onClick = {
              val suggested = viewModel.prepareExportFileName()
              exportLauncher.launch(suggested)
            },
            enabled = !uiState.isExporting,
            modifier = Modifier.testTag("terminal_export_button")
          ) {
            if (uiState.isExporting) {
              CircularProgressIndicator(
                color = EmeraldCore,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp)
              )
            } else {
              Icon(
                imageVector = Icons.Outlined.Save,
                contentDescription = strings.cdExport,
                tint = EmeraldCore
              )
            }
          }

          Box {
            IconButton(
              onClick = { showFilterMenu = true },
              modifier = Modifier.testTag("terminal_filter_button")
            ) {
              Icon(
                imageVector = Icons.Outlined.FilterList,
                contentDescription = strings.cdFilter,
                tint = if (uiState.selectedFilter != TimeFilter.ALL) EmeraldCore else TextPrimary
              )
            }
            DropdownMenu(
              expanded = showFilterMenu,
              onDismissRequest = { showFilterMenu = false },
              modifier = Modifier.background(GraphiteElevated)
            ) {
              TimeFilter.entries.forEach { filter ->
                val isSelected = filter == uiState.selectedFilter
                val label = if (uiState.language == AppLanguage.FA) filter.labelFa else filter.labelEn
                DropdownMenuItem(
                  text = {
                    Text(
                      text = label,
                      color = if (isSelected) EmeraldCore else TextPrimary,
                      style = MaterialTheme.typography.bodyMedium
                    )
                  },
                  trailingIcon = if (isSelected) {
                    {
                      Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = EmeraldCore,
                        modifier = Modifier.size(18.dp)
                      )
                    }
                  } else null,
                  onClick = {
                    showFilterMenu = false
                    viewModel.selectTimeFilter(filter)
                  },
                  modifier = Modifier.testTag("filter_option_${filter.name.lowercase()}")
                )
              }
            }
          }

          IconButton(
            onClick = { viewModel.setShowDeleteDialog(true) },
            enabled = !uiState.isDeleting,
            modifier = Modifier.testTag("terminal_delete_button")
          ) {
            Icon(
              imageVector = Icons.Outlined.DeleteOutline,
              contentDescription = strings.cdDelete,
              tint = StatusDanger.copy(alpha = 0.9f)
            )
          }
        }
      }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(1.dp)
          .background(HairlineBorder)
      )

      // Secondary slim bar: collapsible search toggle + auto-scroll toggle
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(TerminalDeep)
          .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Surface(
          color = if (uiState.isSearchExpanded || uiState.selectedCategory != null || uiState.searchQuery.isNotBlank()) {
            EmeraldCore.copy(alpha = 0.14f)
          } else {
            GraphiteSurface
          },
          shape = RoundedCornerShape(999.dp),
          modifier = Modifier
            .border(
              1.dp,
              if (uiState.isSearchExpanded) EmeraldCore.copy(alpha = 0.45f) else HairlineBorder,
              RoundedCornerShape(999.dp)
            )
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = { viewModel.toggleSearchExpanded() })
            .testTag("toggle_search_panel_button")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
              imageVector = Icons.Outlined.Search,
              contentDescription = null,
              tint = if (uiState.isSearchExpanded) EmeraldCore else TextSecondary,
              modifier = Modifier.size(16.dp)
            )
            Text(
              text = if (uiState.isSearchExpanded) strings.filterToggleHide else strings.filterToggleShow,
              style = MaterialTheme.typography.labelMedium,
              color = if (uiState.isSearchExpanded) EmeraldCore else TextSecondary
            )
          }
        }

        Surface(
          color = if (uiState.autoScrollEnabled) EmeraldCore.copy(alpha = 0.12f) else GraphiteSurface,
          shape = RoundedCornerShape(999.dp),
          modifier = Modifier
            .border(
              1.dp,
              if (uiState.autoScrollEnabled) EmeraldCore.copy(alpha = 0.4f) else HairlineBorder,
              RoundedCornerShape(999.dp)
            )
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = { viewModel.toggleAutoScroll() })
            .testTag("auto_scroll_toggle_button")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Box(
              modifier = Modifier
                .size(6.dp)
                .graphicsLayer { alpha = if (uiState.autoScrollEnabled) dotPulse else 0.6f }
                .clip(CircleShape)
                .background(if (uiState.autoScrollEnabled) EmeraldCore else TextMuted)
            )
            Text(
              text = strings.autoScrollLabel,
              style = MaterialTheme.typography.labelMedium,
              color = if (uiState.autoScrollEnabled) EmeraldCore else TextMuted
            )
          }
        }
      }

      // Collapsible search input and category pills
      AnimatedVisibility(
        visible = uiState.isSearchExpanded,
        enter = expandVertically(spring(dampingRatio = Spring.DampingRatioLowBouncy)) + fadeIn(tween(240)),
        exit = shrinkVertically(tween(200)) + fadeOut(tween(150))
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .background(GraphiteSurface.copy(alpha = 0.9f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = { viewModel.onSearchQueryChanged(it) },
            placeholder = {
              Text(
                text = strings.searchPlaceholder,
                color = TextMuted,
                style = MaterialTheme.typography.bodySmall
              )
            },
            leadingIcon = {
              Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(18.dp)
              )
            },
            trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
              {
                IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                  Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = strings.cancel,
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                  )
                }
              }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = TerminalDeep,
              unfocusedContainerColor = TerminalDeep,
              focusedBorderColor = EmeraldCore.copy(alpha = 0.65f),
              unfocusedBorderColor = HairlineBorder,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("terminal_search_input")
          )

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            FilterChip(
              selected = uiState.selectedCategory == null,
              onClick = { viewModel.selectCategory(null) },
              label = { Text(strings.allCategories) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = EmeraldCore.copy(alpha = 0.18f),
                selectedLabelColor = EmeraldCore,
                containerColor = TerminalDeep,
                labelColor = TextSecondary
              ),
              modifier = Modifier.testTag("category_chip_all")
            )
            LogCategory.entries.filter { it != LogCategory.PRIVACY }.forEach { category ->
              val selected = uiState.selectedCategory == category
              val label = if (uiState.language == AppLanguage.FA) category.labelFa else category.labelEn
              FilterChip(
                selected = selected,
                onClick = { viewModel.selectCategory(category) },
                label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = categoryColor(category).copy(alpha = 0.18f),
                  selectedLabelColor = categoryColor(category),
                  containerColor = TerminalDeep,
                  labelColor = TextSecondary
                ),
                modifier = Modifier.testTag("category_chip_${category.name.lowercase()}")
              )
            }
          }
        }
      }

      // Main terminal output area — strictly English LTR lines
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .background(TerminalDeep)
          .navigationBarsPadding()
      ) {
        when {
          uiState.isInitialLoading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              CircularProgressIndicator(color = EmeraldCore, strokeWidth = 2.dp)
            }
          }
          uiState.itemsNewestFirst.isEmpty() -> {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center
            ) {
              Icon(
                imageVector = Icons.Outlined.Terminal,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(40.dp)
              )
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = strings.terminalEmptyTitle,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = strings.terminalEmptyBody,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
              )
            }
          }
          else -> {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
              LazyColumn(
                state = listState,
                reverseLayout = true,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                  .fillMaxSize()
                  .testTag("terminal_log_list")
              ) {
                items(
                  items = uiState.itemsNewestFirst,
                  key = { it.id }
                ) { entry ->
                  TerminalLogRow(
                    entry = entry,
                    modifier = Modifier.animateItem(
                      fadeInSpec = tween(220),
                      placementSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                      ),
                      fadeOutSpec = tween(160)
                    )
                  )
                }

                if (uiState.isLoadingMore) {
                  item(key = "loading_older") {
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                      horizontalArrangement = Arrangement.Center,
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      CircularProgressIndicator(
                        color = EmeraldCore,
                        strokeWidth = 1.5.dp,
                        modifier = Modifier.size(14.dp)
                      )
                      Spacer(modifier = Modifier.width(8.dp))
                      Text(
                        text = strings.loadingOlder,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                      )
                    }
                  }
                }
              }
            }
          }
        }

        // Animated Jump-to-latest pill
        androidx.compose.animation.AnimatedVisibility(
          visible = isScrolledAwayFromBottom && uiState.itemsNewestFirst.isNotEmpty(),
          enter = slideInVertically(
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            initialOffsetY = { it }
          ) + scaleIn(initialScale = 0.85f) + fadeIn(),
          exit = slideOutVertically(targetOffsetY = { it }) + scaleOut(targetScale = 0.85f) + fadeOut(),
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 16.dp, bottom = 16.dp)
        ) {
          Surface(
            color = GraphiteElevated.copy(alpha = 0.95f),
            shape = RoundedCornerShape(999.dp),
            shadowElevation = 6.dp,
            modifier = Modifier
              .border(1.dp, EmeraldCore.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
              .clip(RoundedCornerShape(999.dp))
              .clickable {
                coroutineScope.launch { listState.animateScrollToItem(0) }
              }
              .testTag("jump_to_latest_button")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Icon(
                imageVector = Icons.Outlined.ArrowDownward,
                contentDescription = strings.jumpToLatest,
                tint = EmeraldCore,
                modifier = Modifier.size(16.dp)
              )
              Text(
                text = strings.jumpToLatest,
                style = MaterialTheme.typography.labelMedium,
                color = EmeraldCore
              )
            }
          }
        }
      }
    }
  }

  if (uiState.showDeleteDialog) {
    AlertDialog(
      onDismissRequest = { viewModel.setShowDeleteDialog(false) },
      containerColor = GraphiteElevated,
      titleContentColor = TextPrimary,
      textContentColor = TextSecondary,
      title = {
        Text(
          text = strings.deleteDialogTitle,
          style = MaterialTheme.typography.headlineSmall
        )
      },
      text = {
        Text(
          text = strings.deleteDialogBody(activeFilterLabel, uiState.filterRangeCount),
          style = MaterialTheme.typography.bodyMedium
        )
      },
      confirmButton = {
        TextButton(
          onClick = { viewModel.confirmDeleteFiltered() },
          colors = ButtonDefaults.textButtonColors(contentColor = StatusDanger),
          modifier = Modifier.testTag("confirm_delete_button")
        ) {
          Text(strings.deleteConfirm)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { viewModel.setShowDeleteDialog(false) },
          colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary),
          modifier = Modifier.testTag("cancel_delete_button")
        ) {
          Text(strings.cancel)
        }
      }
    )
  }
}

@Composable
private fun TerminalLogRow(
  entry: LogEntry,
  modifier: Modifier = Modifier
) {
  val category = entry.parsedCategory()
  val accent = categoryColor(category)
  // Always strictly English inside terminal
  val formattedLine = LogMessageFormatter.formatLine(entry, AppLanguage.EN)
  val description = formattedLine.removePrefix(entry.formattedTimestamp).trimStart()

  Row(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(6.dp))
      .background(GraphiteSurface.copy(alpha = 0.42f))
      .padding(horizontal = 10.dp, vertical = 7.dp),
    verticalAlignment = Alignment.Top
  ) {
    Box(
      modifier = Modifier
        .padding(top = 6.dp, end = 8.dp)
        .size(6.dp)
        .clip(CircleShape)
        .background(accent.copy(alpha = 0.85f))
    )
    Text(
      text = buildAnnotatedString {
        withStyle(SpanStyle(color = EmeraldCore.copy(alpha = 0.90f))) {
          append(entry.formattedTimestamp)
        }
        append(" ")
        withStyle(SpanStyle(color = TextPrimary.copy(alpha = 0.94f))) {
          append(description)
        }
      },
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 12.sp,
      lineHeight = 18.sp,
      modifier = Modifier.weight(1f)
    )
  }
}

private fun categoryColor(category: LogCategory): Color = when (category) {
  LogCategory.APP -> VioletCore
  LogCategory.NETWORK -> StatusCyan
  LogCategory.BLUETOOTH -> StatusBlue
  LogCategory.SCREEN -> StatusAmber
  LogCategory.SYSTEM -> EmeraldCore
  LogCategory.PRIVACY -> TextMuted
}
