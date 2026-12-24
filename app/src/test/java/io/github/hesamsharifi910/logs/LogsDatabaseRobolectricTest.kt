package io.github.hesamsharifi910.logs

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.hesamsharifi910.logs.data.LogCategory
import io.github.hesamsharifi910.logs.data.LogEntry
import io.github.hesamsharifi910.logs.data.LogEventType
import io.github.hesamsharifi910.logs.data.LogsDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LogsDatabaseRobolectricTest {
  private lateinit var db: LogsDatabase

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, LogsDatabase::class.java)
      .allowMainThreadQueries()
      .build()
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `dedup unique index prevents duplicate events`() = runTest {
    val dao = db.logDao()
    val e1 = LogEntry.create(10_100L, LogCategory.BLUETOOTH, LogEventType.BLUETOOTH_ENABLED, "Bluetooth", "test")
    val e2 = LogEntry.create(10_900L, LogCategory.BLUETOOTH, LogEventType.BLUETOOTH_ENABLED, "Bluetooth", "test")

    dao.insertIgnore(e1)
    dao.insertIgnore(e2)

    assertEquals(1, dao.observeTotalCount().first())
  }

  @Test
  fun `deleteInRange leaves records outside selected filter untouched`() = runTest {
    val dao = db.logDao()
    val older = LogEntry.create(1_000_000L, LogCategory.SCREEN, LogEventType.SCREEN_OFF, "Screen", "test")
    val inRange = LogEntry.create(5_000_000L, LogCategory.NETWORK, LogEventType.WIFI_ENABLED, "Wi-Fi", "test")
    val newer = LogEntry.create(9_000_000L, LogCategory.SCREEN, LogEventType.DEVICE_UNLOCKED, "Device", "test")

    dao.insertAllIgnore(listOf(older, inRange, newer))

    val deleted = dao.deleteInRange(4_000_000L, 6_000_000L)
    assertEquals(1, deleted)
    assertEquals(2, dao.observeTotalCount().first())

    val remaining = dao.getNewestPage(0L, 10_000_000L, null, "", 10)
    assertEquals(listOf(9_000_000L, 1_000_000L), remaining.map { it.timestampMillis })
  }
}
