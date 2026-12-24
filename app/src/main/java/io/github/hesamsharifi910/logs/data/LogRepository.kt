package io.github.hesamsharifi910.logs.data

import android.net.Uri
import kotlinx.coroutines.flow.Flow

class LogRepository(
  private val logDao: LogDao,
  private val safExporter: SafLogExporter
) {
  val latestFive: Flow<List<LogEntry>> = logDao.observeLatestFive()
  val totalCount: Flow<Int> = logDao.observeTotalCount()

  fun observeCountInRange(startMillis: Long, endMillis: Long): Flow<Int> =
    logDao.observeCountInRange(startMillis, endMillis)

  fun observeFilteredCount(
    startMillis: Long,
    endMillis: Long,
    category: LogCategory?,
    search: String
  ): Flow<Int> = logDao.observeFilteredCount(
    startMillis = startMillis,
    endMillis = endMillis,
    category = category?.name,
    search = search.trim()
  )

  suspend fun recordEvent(
    category: LogCategory,
    eventType: LogEventType,
    subjectLabel: String = "",
    sourceMetadata: String,
    timestampMillis: Long = System.currentTimeMillis()
  ): Long {
    val entry = LogEntry.create(
      timestampMillis = timestampMillis,
      category = category,
      eventType = eventType,
      subjectLabel = subjectLabel,
      sourceMetadata = sourceMetadata
    )
    return logDao.insertIgnore(entry)
  }

  suspend fun recordBatch(entries: List<LogEntry>) {
    if (entries.isEmpty()) return
    logDao.insertAllIgnore(entries)
  }

  suspend fun loadNewestPage(
    startMillis: Long,
    endMillis: Long,
    category: LogCategory?,
    search: String,
    limit: Int = 80
  ): List<LogEntry> = logDao.getNewestPage(
    startMillis = startMillis,
    endMillis = endMillis,
    category = category?.name,
    search = search.trim(),
    limit = limit
  )

  suspend fun loadOlderPage(
    startMillis: Long,
    endMillis: Long,
    beforeEntry: LogEntry,
    category: LogCategory?,
    search: String,
    limit: Int = 80
  ): List<LogEntry> = logDao.getOlderPage(
    startMillis = startMillis,
    endMillis = endMillis,
    beforeTimestamp = beforeEntry.timestampMillis,
    beforeId = beforeEntry.id,
    category = category?.name,
    search = search.trim(),
    limit = limit
  )

  suspend fun deleteInRange(startMillis: Long, endMillis: Long): Int =
    logDao.deleteInRange(startMillis, endMillis)

  suspend fun exportFiltered(
    uri: Uri,
    filter: TimeFilter,
    startMillis: Long,
    endMillis: Long,
    language: AppLanguage,
    suggestedFileName: String
  ): Result<ExportResult> = safExporter.exportToUri(
    uri = uri,
    filter = filter,
    startMillis = startMillis,
    endMillis = endMillis,
    language = language,
    suggestedFileName = suggestedFileName
  )
}
