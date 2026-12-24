package io.github.hesamsharifi910.logs.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LogDao {
  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertIgnore(entry: LogEntry): Long

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertAllIgnore(entries: List<LogEntry>): List<Long>

  @Query("SELECT * FROM activity_logs ORDER BY timestamp_millis DESC, id DESC LIMIT 5")
  fun observeLatestFive(): Flow<List<LogEntry>>

  @Query("SELECT COUNT(*) FROM activity_logs")
  fun observeTotalCount(): Flow<Int>

  @Query("SELECT COUNT(*) FROM activity_logs WHERE timestamp_millis BETWEEN :startMillis AND :endMillis")
  fun observeCountInRange(startMillis: Long, endMillis: Long): Flow<Int>

  @Query("SELECT COUNT(*) FROM activity_logs WHERE timestamp_millis BETWEEN :startMillis AND :endMillis")
  suspend fun countInRange(startMillis: Long, endMillis: Long): Int

  @Query(
    """
    SELECT COUNT(*) FROM activity_logs
    WHERE timestamp_millis BETWEEN :startMillis AND :endMillis
      AND (:category IS NULL OR category = :category)
      AND (
        :search = ''
        OR description_en LIKE '%' || :search || '%'
        OR subject_label LIKE '%' || :search || '%'
        OR source_metadata LIKE '%' || :search || '%'
        OR formatted_timestamp LIKE '%' || :search || '%'
      )
    """
  )
  fun observeFilteredCount(
    startMillis: Long,
    endMillis: Long,
    category: String?,
    search: String
  ): Flow<Int>

  /**
   * Keyset-paginated fetch ordered newest-first so the terminal LazyColumn
   * with reverseLayout = true renders newest entries at the bottom and oldest
   * entries above, keeping memory usage flat even for 100k+ records.
   */
  @Query(
    """
    SELECT * FROM activity_logs
    WHERE timestamp_millis BETWEEN :startMillis AND :endMillis
      AND (:category IS NULL OR category = :category)
      AND (
        :search = ''
        OR description_en LIKE '%' || :search || '%'
        OR subject_label LIKE '%' || :search || '%'
        OR source_metadata LIKE '%' || :search || '%'
        OR formatted_timestamp LIKE '%' || :search || '%'
      )
    ORDER BY timestamp_millis DESC, id DESC
    LIMIT :limit
    """
  )
  suspend fun getNewestPage(
    startMillis: Long,
    endMillis: Long,
    category: String?,
    search: String,
    limit: Int
  ): List<LogEntry>

  @Query(
    """
    SELECT * FROM activity_logs
    WHERE timestamp_millis BETWEEN :startMillis AND :endMillis
      AND (timestamp_millis < :beforeTimestamp OR (timestamp_millis = :beforeTimestamp AND id < :beforeId))
      AND (:category IS NULL OR category = :category)
      AND (
        :search = ''
        OR description_en LIKE '%' || :search || '%'
        OR subject_label LIKE '%' || :search || '%'
        OR source_metadata LIKE '%' || :search || '%'
        OR formatted_timestamp LIKE '%' || :search || '%'
      )
    ORDER BY timestamp_millis DESC, id DESC
    LIMIT :limit
    """
  )
  suspend fun getOlderPage(
    startMillis: Long,
    endMillis: Long,
    beforeTimestamp: Long,
    beforeId: Long,
    category: String?,
    search: String,
    limit: Int
  ): List<LogEntry>

  /**
   * Chronological (oldest-to-newest) keyset batch query for zero-OOM SAF text export.
   */
  @Query(
    """
    SELECT * FROM activity_logs
    WHERE timestamp_millis BETWEEN :startMillis AND :endMillis
      AND (timestamp_millis > :afterTimestamp OR (timestamp_millis = :afterTimestamp AND id > :afterId))
    ORDER BY timestamp_millis ASC, id ASC
    LIMIT :limit
    """
  )
  suspend fun getExportBatch(
    startMillis: Long,
    endMillis: Long,
    afterTimestamp: Long,
    afterId: Long,
    limit: Int
  ): List<LogEntry>

  @Query("DELETE FROM activity_logs WHERE timestamp_millis BETWEEN :startMillis AND :endMillis")
  suspend fun deleteInRange(startMillis: Long, endMillis: Long): Int
}
