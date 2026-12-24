package io.github.hesamsharifi910.logs.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [LogEntry::class],
  version = 1,
  exportSchema = false
)
abstract class LogsDatabase : RoomDatabase() {
  abstract fun logDao(): LogDao

  companion object {
    @Volatile
    private var INSTANCE: LogsDatabase? = null

    fun getInstance(context: Context): LogsDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          LogsDatabase::class.java,
          "logs_activity.db"
        ).build().also { INSTANCE = it }
      }
    }
  }
}
