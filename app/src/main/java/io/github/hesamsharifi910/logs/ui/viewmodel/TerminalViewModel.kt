package io.github.hesamsharifi910.logs.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.hesamsharifi910.logs.data.AppLanguage
import io.github.hesamsharifi910.logs.data.LogCategory
import io.github.hesamsharifi910.logs.data.LogEntry
import io.github.hesamsharifi910.logs.data.LogRepository
import io.github.hesamsharifi910.logs.data.PreferencesRepository
import io.github.hesamsharifi910.logs.data.TimeFilter
import io.github.hesamsharifi910.logs.data.TimestampFormatter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface TerminalFeedback {
  data class ExportSuccess(val count: Int, val fileName: String) : TerminalFeedback
  data object ExportFailure : TerminalFeedback
  data class DeleteSuccess(val count: Int) : TerminalFeedback
}

data class TerminalUiState(
  val selectedFilter: TimeFilter = TimeFilter.ALL,
  val rangeStartMillis: Long = 0L,
  val rangeEndMillis: Long = System.currentTimeMillis(),
  val selectedCategory: LogCategory? = null,
  val searchQuery: String = "",
  val isSearchExpanded: Boolean = false,
  val itemsNewestFirst: List<LogEntry> = emptyList(),
  val filterRangeCount: Int = 0,
  val displayedCount: Int = 0,
  val isInitialLoading: Boolean = true,
  val isLoadingMore: Boolean = false,
  val hasMoreOlder: Boolean = false,
  val isExporting: Boolean = false,
  val isDeleting: Boolean = false,
  val autoScrollEnabled: Boolean = true,
  val showDeleteDialog: Boolean = false,
  val language: AppLanguage = AppLanguage.EN
)

class TerminalViewModel(
  private val repository: LogRepository,
  private val preferences: PreferencesRepository
) : ViewModel() {

  private val _uiState = MutableStateFlow(TerminalUiState())
  val uiState: StateFlow<TerminalUiState> = _uiState.asStateFlow()

  private val _feedback = MutableSharedFlow<TerminalFeedback>()
  val feedback: SharedFlow<TerminalFeedback> = _feedback.asSharedFlow()

  private var countJobs: Job? = null
  private var searchDebounceJob: Job? = null
  private var pendingExportFileName: String = ""

  init {
    viewModelScope.launch {
      preferences.languageFlow.collect { lang ->
        _uiState.update { it.copy(language = lang) }
      }
    }
    viewModelScope.launch {
      preferences.autoScrollFlow.collect { auto ->
        _uiState.update { it.copy(autoScrollEnabled = auto) }
      }
    }
    // Observe new rows arriving while terminal is open and refresh smoothly
    viewModelScope.launch {
      repository.totalCount
        .distinctUntilChanged()
        .drop(1)
        .collect {
          val state = _uiState.value
          if (!state.isDeleting) {
            refreshForCurrentQuery(resetEndTime = true, preserveLoadedSize = true)
          }
        }
    }

    selectTimeFilter(TimeFilter.ALL)
  }

  fun selectTimeFilter(filter: TimeFilter) {
    val (start, end) = filter.computeRangeMillis()
    _uiState.update {
      it.copy(
        selectedFilter = filter,
        rangeStartMillis = start,
        rangeEndMillis = end,
        isInitialLoading = true
      )
    }
    subscribeCounts()
    refreshForCurrentQuery(resetEndTime = false, preserveLoadedSize = false)
  }

  fun selectCategory(category: LogCategory?) {
    val next = if (_uiState.value.selectedCategory == category) null else category
    _uiState.update {
      it.copy(
        selectedCategory = next,
        isInitialLoading = true
      )
    }
    subscribeCounts()
    refreshForCurrentQuery(resetEndTime = false, preserveLoadedSize = false)
  }

  fun onSearchQueryChanged(query: String) {
    _uiState.update { it.copy(searchQuery = query) }
    searchDebounceJob?.cancel()
    searchDebounceJob = viewModelScope.launch {
      delay(220L)
      subscribeCounts()
      refreshForCurrentQuery(resetEndTime = false, preserveLoadedSize = false)
    }
  }

  fun toggleSearchExpanded() {
    _uiState.update { it.copy(isSearchExpanded = !it.isSearchExpanded) }
  }

  fun toggleAutoScroll() {
    val next = !_uiState.value.autoScrollEnabled
    _uiState.update { it.copy(autoScrollEnabled = next) }
    viewModelScope.launch {
      preferences.setAutoScroll(next)
    }
  }

  fun setShowDeleteDialog(show: Boolean) {
    if (show) {
      // Refresh exact upper bound when opening confirmation dialog
      val (start, end) = _uiState.value.selectedFilter.computeRangeMillis()
      _uiState.update {
        it.copy(
          rangeStartMillis = start,
          rangeEndMillis = end,
          showDeleteDialog = true
        )
      }
      subscribeCounts()
    } else {
      _uiState.update { it.copy(showDeleteDialog = false) }
    }
  }

  fun loadOlderPage() {
    val state = _uiState.value
    if (state.isLoadingMore || state.isInitialLoading || !state.hasMoreOlder) return
    val oldestLoaded = state.itemsNewestFirst.lastOrNull() ?: return

    _uiState.update { it.copy(isLoadingMore = true) }
    viewModelScope.launch {
      val older = repository.loadOlderPage(
        startMillis = state.rangeStartMillis,
        endMillis = state.rangeEndMillis,
        beforeEntry = oldestLoaded,
        category = state.selectedCategory,
        search = state.searchQuery,
        limit = PAGE_SIZE
      )
      _uiState.update { current ->
        current.copy(
          itemsNewestFirst = current.itemsNewestFirst + older,
          isLoadingMore = false,
          hasMoreOlder = older.size >= PAGE_SIZE
        )
      }
    }
  }

  fun prepareExportFileName(): String {
    val fileName = TimestampFormatter.formatExportFileName()
    pendingExportFileName = fileName
    return fileName
  }

  fun exportToUri(uri: Uri) {
    val state = _uiState.value
    val (start, end) = state.selectedFilter.computeRangeMillis()
    val fileName = pendingExportFileName.ifBlank { TimestampFormatter.formatExportFileName() }
    _uiState.update { it.copy(isExporting = true) }
    viewModelScope.launch {
      val result = repository.exportFiltered(
        uri = uri,
        filter = state.selectedFilter,
        startMillis = start,
        endMillis = end,
        language = state.language,
        suggestedFileName = fileName
      )
      _uiState.update { it.copy(isExporting = false) }
      result.fold(
        onSuccess = { exported ->
          _feedback.emit(TerminalFeedback.ExportSuccess(exported.exportedCount, exported.fileName))
        },
        onFailure = {
          _feedback.emit(TerminalFeedback.ExportFailure)
        }
      )
    }
  }

  fun confirmDeleteFiltered() {
    val state = _uiState.value
    val start = state.rangeStartMillis
    val end = state.rangeEndMillis
    _uiState.update { it.copy(isDeleting = true, showDeleteDialog = false) }
    viewModelScope.launch {
      val deletedCount = repository.deleteInRange(start, end)
      _uiState.update { it.copy(isDeleting = false) }
      subscribeCounts()
      refreshForCurrentQuery(resetEndTime = true, preserveLoadedSize = false)
      _feedback.emit(TerminalFeedback.DeleteSuccess(deletedCount))
    }
  }

  private fun subscribeCounts() {
    countJobs?.cancel()
    val state = _uiState.value
    countJobs = viewModelScope.launch {
      launch {
        repository.observeCountInRange(state.rangeStartMillis, state.rangeEndMillis)
          .collect { rangeCount ->
            _uiState.update { it.copy(filterRangeCount = rangeCount) }
          }
      }
      launch {
        repository.observeFilteredCount(
          startMillis = state.rangeStartMillis,
          endMillis = state.rangeEndMillis,
          category = state.selectedCategory,
          search = state.searchQuery
        ).collect { filteredCount ->
          _uiState.update { it.copy(displayedCount = filteredCount) }
        }
      }
    }
  }

  private fun refreshForCurrentQuery(
    resetEndTime: Boolean,
    preserveLoadedSize: Boolean
  ) {
    viewModelScope.launch {
      val state = _uiState.value
      val (start, end) = if (resetEndTime) {
        state.selectedFilter.computeRangeMillis()
      } else {
        state.rangeStartMillis to state.rangeEndMillis
      }
      val limit = if (preserveLoadedSize) {
        maxOf(PAGE_SIZE, state.itemsNewestFirst.size.coerceAtMost(MAX_REFRESH_SIZE))
      } else {
        PAGE_SIZE
      }
      val fresh = repository.loadNewestPage(
        startMillis = start,
        endMillis = end,
        category = state.selectedCategory,
        search = state.searchQuery,
        limit = limit
      )
      _uiState.update {
        it.copy(
          rangeStartMillis = start,
          rangeEndMillis = end,
          itemsNewestFirst = fresh,
          isInitialLoading = false,
          isLoadingMore = false,
          hasMoreOlder = fresh.size >= limit
        )
      }
    }
  }

  companion object {
    private const val PAGE_SIZE = 100
    private const val MAX_REFRESH_SIZE = 400
  }

  class Factory(
    private val repository: LogRepository,
    private val preferences: PreferencesRepository
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return TerminalViewModel(repository, preferences) as T
    }
  }
}
