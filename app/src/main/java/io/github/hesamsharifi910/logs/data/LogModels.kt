package io.github.hesamsharifi910.logs.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class AppLanguage(val code: String) {
  EN("en"),
  FA("fa");

  companion object {
    fun fromCode(code: String?): AppLanguage =
      entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN
  }
}

enum class LogCategory(val labelEn: String, val labelFa: String) {
  APP("Apps", "برنامه‌ها"),
  NETWORK("Network", "شبکه"),
  BLUETOOTH("Bluetooth", "بلوتوث"),
  SCREEN("Screen", "صفحه"),
  SYSTEM("System", "سیستم"),
  PRIVACY("Privacy", "حریم خصوصی")
}

enum class LogEventType {
  APP_OPENED,
  APP_RETURNED_FOREGROUND,
  APP_MOVED_BACKGROUND,
  APP_NO_LONGER_FOREGROUND,
  WIFI_ENABLED,
  WIFI_DISABLED,
  NETWORK_AVAILABLE,
  NETWORK_LOST,
  NETWORK_TYPE_CHANGED,
  INTERNET_RESTORED,
  INTERNET_LOST,
  BLUETOOTH_ENABLED,
  BLUETOOTH_DISABLED,
  BLUETOOTH_TURNING_ON,
  BLUETOOTH_TURNING_OFF,
  SCREEN_ON,
  SCREEN_OFF,
  DEVICE_UNLOCKED,
  USER_PRESENT,
  MONITORING_STARTED,
  MONITORING_STOPPED,
  MONITORING_INTERRUPTED,
  PERMISSION_REVOKED,
  PRIVACY_API_UNSUPPORTED
}

enum class TimeFilter(
  val labelEn: String,
  val labelFa: String
) {
  ALL("All history", "همه تاریخچه"),
  LAST_MONTH("Last month", "ماه گذشته"),
  LAST_WEEK("Last week", "هفته گذشته"),
  LAST_24_HOURS("Last 24 hours", "۲۴ ساعت گذشته"),
  TODAY("Today", "امروز");

  fun computeRangeMillis(
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault()
  ): Pair<Long, Long> {
    val startMillis = when (this) {
      ALL -> 0L
      LAST_MONTH -> nowMillis - 30L * 24L * 60L * 60L * 1000L
      LAST_WEEK -> nowMillis - 7L * 24L * 60L * 60L * 1000L
      LAST_24_HOURS -> nowMillis - 24L * 60L * 60L * 1000L
      TODAY -> {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        today.atStartOfDay(zoneId).toInstant().toEpochMilli()
      }
    }
    return startMillis to nowMillis
  }
}

object TimestampFormatter {
  private val logFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy:MM:dd|HH:mm:ss", Locale.US)

  private val fileFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss", Locale.US)

  /**
   * Formats an instant into the immutable local-time format:
   * [yyyy:MM:dd|HH:mm:ss]
   */
  fun formatBracketed(
    timestampMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault()
  ): String {
    val dateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(timestampMillis), zoneId)
    return "[${dateTime.format(logFormatter)}]"
  }

  /**
   * Formats an export filename such as:
   * Logs_2026-12-24_16-45-00.txt
   */
  fun formatExportFileName(
    timestampMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault()
  ): String {
    val dateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(timestampMillis), zoneId)
    return "Logs_${dateTime.format(fileFormatter)}.txt"
  }

  fun formatHeaderTimestamp(
    timestampMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault()
  ): String = formatBracketed(timestampMillis, zoneId)
}

object LogMessageFormatter {
  fun describe(
    eventType: LogEventType,
    subjectLabel: String,
    language: AppLanguage
  ): String {
    val subject = subjectLabel.trim().ifEmpty {
      if (language == AppLanguage.FA) "نامشخص" else "Unknown"
    }
    return if (language == AppLanguage.FA) {
      when (eventType) {
        LogEventType.APP_OPENED -> "برنامه $subject باز شد."
        LogEventType.APP_RETURNED_FOREGROUND -> "برنامه $subject به پیش‌زمینه بازگشت."
        LogEventType.APP_MOVED_BACKGROUND -> "برنامه $subject به پس‌زمینه رفت."
        LogEventType.APP_NO_LONGER_FOREGROUND -> "برنامه $subject دیگر در پیش‌زمینه نیست."
        LogEventType.WIFI_ENABLED -> "وای‌فای روشن شد."
        LogEventType.WIFI_DISABLED -> "وای‌فای خاموش شد."
        LogEventType.NETWORK_AVAILABLE -> "اتصال شبکه در دسترس قرار گرفت ($subject)."
        LogEventType.NETWORK_LOST -> "اتصال شبکه قطع شد."
        LogEventType.NETWORK_TYPE_CHANGED -> "نوع شبکه به $subject تغییر کرد."
        LogEventType.INTERNET_RESTORED -> "دسترسی اینترنت بازیابی شد."
        LogEventType.INTERNET_LOST -> "دسترسی اینترنت قطع شد."
        LogEventType.BLUETOOTH_ENABLED -> "بلوتوث روشن شد."
        LogEventType.BLUETOOTH_DISABLED -> "بلوتوث خاموش شد."
        LogEventType.BLUETOOTH_TURNING_ON -> "بلوتوث در حال روشن شدن است."
        LogEventType.BLUETOOTH_TURNING_OFF -> "بلوتوث در حال خاموش شدن است."
        LogEventType.SCREEN_ON -> "صفحه دستگاه روشن شد."
        LogEventType.SCREEN_OFF -> "صفحه دستگاه خاموش شد."
        LogEventType.DEVICE_UNLOCKED -> "قفل دستگاه باز شد."
        LogEventType.USER_PRESENT -> "کاربر پس از صفحه قفل وارد دستگاه شد."
        LogEventType.MONITORING_STARTED -> "ثبت رویدادها آغاز شد."
        LogEventType.MONITORING_STOPPED -> "ثبت رویدادها متوقف شد."
        LogEventType.MONITORING_INTERRUPTED -> "نشست قبلی ثبت رویداد پیش از راه‌اندازی مجدد قطع شده بود."
        LogEventType.PERMISSION_REVOKED -> "دسترسی $subject لغو شد."
        LogEventType.PRIVACY_API_UNSUPPORTED -> "پایش کلید حریم خصوصی $subject توسط اندروید برای برنامه‌های عادی پشتیبانی نمی‌شود."
      }
    } else {
      when (eventType) {
        LogEventType.APP_OPENED -> "$subject app opened."
        LogEventType.APP_RETURNED_FOREGROUND -> "$subject app returned to foreground."
        LogEventType.APP_MOVED_BACKGROUND -> "$subject app moved to background."
        LogEventType.APP_NO_LONGER_FOREGROUND -> "$subject app is no longer in foreground."
        LogEventType.WIFI_ENABLED -> "Wi-Fi enabled."
        LogEventType.WIFI_DISABLED -> "Wi-Fi disabled."
        LogEventType.NETWORK_AVAILABLE -> "Network connection available ($subject)."
        LogEventType.NETWORK_LOST -> "Network connection lost."
        LogEventType.NETWORK_TYPE_CHANGED -> "Network type changed to $subject."
        LogEventType.INTERNET_RESTORED -> "Internet connectivity restored."
        LogEventType.INTERNET_LOST -> "Internet connectivity lost."
        LogEventType.BLUETOOTH_ENABLED -> "Bluetooth enabled."
        LogEventType.BLUETOOTH_DISABLED -> "Bluetooth disabled."
        LogEventType.BLUETOOTH_TURNING_ON -> "Bluetooth enabling."
        LogEventType.BLUETOOTH_TURNING_OFF -> "Bluetooth disabling."
        LogEventType.SCREEN_ON -> "Device screen turned on."
        LogEventType.SCREEN_OFF -> "Device screen turned off."
        LogEventType.DEVICE_UNLOCKED -> "Device unlocked."
        LogEventType.USER_PRESENT -> "User became present after lock screen."
        LogEventType.MONITORING_STARTED -> "Monitoring started."
        LogEventType.MONITORING_STOPPED -> "Monitoring stopped."
        LogEventType.MONITORING_INTERRUPTED -> "Previous monitoring session was interrupted before restart."
        LogEventType.PERMISSION_REVOKED -> "$subject permission was revoked."
        LogEventType.PRIVACY_API_UNSUPPORTED -> "$subject privacy switch observation is unsupported by Android for third-party apps."
      }
    }
  }

  /**
   * Formats a log entry strictly in English with its immutable local timestamp:
   * [yyyy:MM:dd|HH:mm:ss] Event description.
   */
  fun formatLine(entry: LogEntry, @Suppress("UNUSED_PARAMETER") language: AppLanguage = AppLanguage.EN): String {
    val eventType = entry.parsedEventType()
    val description = if (eventType != null) {
      describe(eventType, entry.subjectLabel, AppLanguage.EN)
    } else {
      entry.descriptionEn
    }
    return "${entry.formattedTimestamp} $description"
  }

  fun buildDedupKey(
    category: LogCategory,
    eventType: LogEventType,
    timestampMillis: Long,
    subjectLabel: String
  ): String {
    val bucketSecond = timestampMillis / 1000L
    return "${category.name}|${eventType.name}|$bucketSecond|${subjectLabel.trim()}"
  }
}
