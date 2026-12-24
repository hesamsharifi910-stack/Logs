package io.github.hesamsharifi910.logs.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedWriter
import java.io.OutputStreamWriter

data class ExportResult(
  val exportedCount: Int,
  val fileName: String
)

class SafLogExporter(
  private val context: Context,
  private val logDao: LogDao
) {
  suspend fun exportToUri(
    uri: Uri,
    filter: TimeFilter,
    startMillis: Long,
    endMillis: Long,
    language: AppLanguage,
    suggestedFileName: String
  ): Result<ExportResult> = withContext(Dispatchers.IO) {
    runCatching {
      val outputStream = context.contentResolver.openOutputStream(uri, "wt")
        ?: error("Unable to open output stream for selected destination.")
      val exportTimestamp = TimestampFormatter.formatHeaderTimestamp(System.currentTimeMillis())
      val totalCount = logDao.countInRange(startMillis, endMillis)
      var written = 0

      BufferedWriter(OutputStreamWriter(outputStream, Charsets.UTF_8)).use { writer ->
        writer.appendLine("LOGS — Device Activity Export")
        writer.appendLine("Time filter: ${filter.labelEn}")
        writer.appendLine("Exported at: $exportTimestamp")
        writer.appendLine("Record count: $totalCount")
        writer.appendLine("----------------------------------------")

        var afterTs = -1L
        var afterId = -1L
        val batchSize = 1000
        while (true) {
          val batch = logDao.getExportBatch(
            startMillis = startMillis,
            endMillis = endMillis,
            afterTimestamp = afterTs,
            afterId = afterId,
            limit = batchSize
          )
          if (batch.isEmpty()) break
          for (entry in batch) {
            writer.appendLine(LogMessageFormatter.formatLine(entry, AppLanguage.EN))
            written++
          }
          val last = batch.last()
          afterTs = last.timestampMillis
          afterId = last.id
          if (batch.size < batchSize) break
        }
        writer.flush()
      }

      ExportResult(exportedCount = written, fileName = suggestedFileName)
    }
  }
}
