package io.github.hesamsharifi910.logs

import io.github.hesamsharifi910.logs.data.AppLanguage
import io.github.hesamsharifi910.logs.data.LogCategory
import io.github.hesamsharifi910.logs.data.LogEntry
import io.github.hesamsharifi910.logs.data.LogEventType
import io.github.hesamsharifi910.logs.data.LogMessageFormatter
import io.github.hesamsharifi910.logs.data.TimeFilter
import io.github.hesamsharifi910.logs.data.TimestampFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class LogsCoreUnitTest {

  @Test
  fun `timestamp formatter matches exact required bracket pattern`() {
    val zone = ZoneId.of("UTC")
    val millis = LocalDateTime.of(2026, 12, 24, 16, 34, 23)
      .atZone(zone)
      .toInstant()
      .toEpochMilli()

    assertEquals(
      "[2026:12:24|16:34:23]",
      TimestampFormatter.formatBracketed(millis, zone)
    )
    assertEquals(
      "Logs_2026-12-24_16-34-23.txt",
      TimestampFormatter.formatExportFileName(millis, zone)
    )
  }

  @Test
  fun `dedup key ignores sub-second duplicates and separates distinct events`() {
    val k1 = LogMessageFormatter.buildDedupKey(LogCategory.NETWORK, LogEventType.WIFI_ENABLED, 10_100L, "Wi-Fi")
    val k2 = LogMessageFormatter.buildDedupKey(LogCategory.NETWORK, LogEventType.WIFI_ENABLED, 10_950L, "Wi-Fi")
    val k3 = LogMessageFormatter.buildDedupKey(LogCategory.NETWORK, LogEventType.WIFI_DISABLED, 10_950L, "Wi-Fi")

    assertEquals(k1, k2)
    assertNotEquals(k1, k3)
  }

  @Test
  fun `terminal log line stays strictly English across UI languages`() {
    val entry = LogEntry(
      id = 1L,
      timestampMillis = 1798129463000L,
      formattedTimestamp = "[2026:12:24|16:34:23]",
      category = LogCategory.APP.name,
      eventType = LogEventType.APP_OPENED.name,
      subjectLabel = "YouTube",
      descriptionEn = "YouTube app opened.",
      sourceMetadata = "UsageEvents",
      dedupKey = "APP|APP_OPENED|1798129463|YouTube"
    )

    assertEquals(
      "[2026:12:24|16:34:23] YouTube app opened.",
      LogMessageFormatter.formatLine(entry, AppLanguage.EN)
    )
    assertEquals(
      "[2026:12:24|16:34:23] YouTube app opened.",
      LogMessageFormatter.formatLine(entry, AppLanguage.FA)
    )
  }

  @Test
  fun `time filter TODAY starts at exact local midnight`() {
    val zone = ZoneId.of("UTC")
    val now = LocalDateTime.of(2026, 12, 24, 15, 30, 0).atZone(zone).toInstant().toEpochMilli()
    val expectedMidnight = LocalDateTime.of(2026, 12, 24, 0, 0, 0).atZone(zone).toInstant().toEpochMilli()

    val (start, end) = TimeFilter.TODAY.computeRangeMillis(now, zone)
    assertEquals(expectedMidnight, start)
    assertEquals(now, end)
  }
}
