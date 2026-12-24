package io.github.hesamsharifi910.logs.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "activity_logs",
  indices = [
    Index(value = ["timestamp_millis", "id"], name = "idx_logs_timestamp_id"),
    Index(value = ["category", "timestamp_millis"], name = "idx_logs_category_timestamp"),
    Index(value = ["dedup_key"], unique = true, name = "idx_logs_dedup_unique")
  ]
)
data class LogEntry(
  @PrimaryKey(autoGenerate = true)
  val id: Long = 0L,
  @ColumnInfo(name = "timestamp_millis")
  val timestampMillis: Long,
  @ColumnInfo(name = "formatted_timestamp")
  val formattedTimestamp: String,
  @ColumnInfo(name = "category")
  val category: String,
  @ColumnInfo(name = "event_type")
  val eventType: String,
  @ColumnInfo(name = "subject_label")
  val subjectLabel: String,
  @ColumnInfo(name = "description_en")
  val descriptionEn: String,
  @ColumnInfo(name = "source_metadata")
  val sourceMetadata: String,
  @ColumnInfo(name = "dedup_key")
  val dedupKey: String
) {
  fun parsedCategory(): LogCategory =
    LogCategory.entries.firstOrNull { it.name == category } ?: LogCategory.SYSTEM

  fun parsedEventType(): LogEventType? =
    LogEventType.entries.firstOrNull { it.name == eventType }

  companion object {
    fun create(
      timestampMillis: Long,
      category: LogCategory,
      eventType: LogEventType,
      subjectLabel: String,
      sourceMetadata: String
    ): LogEntry {
      return LogEntry(
        timestampMillis = timestampMillis,
        formattedTimestamp = TimestampFormatter.formatBracketed(timestampMillis),
        category = category.name,
        eventType = eventType.name,
        subjectLabel = subjectLabel,
        descriptionEn = LogMessageFormatter.describe(eventType, subjectLabel, AppLanguage.EN),
        sourceMetadata = sourceMetadata,
        dedupKey = LogMessageFormatter.buildDedupKey(category, eventType, timestampMillis, subjectLabel)
      )
    }
  }
}
