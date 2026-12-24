package io.github.hesamsharifi910.logs

import android.app.Application
import io.github.hesamsharifi910.logs.data.LogRepository
import io.github.hesamsharifi910.logs.data.LogsDatabase
import io.github.hesamsharifi910.logs.data.PreferencesRepository
import io.github.hesamsharifi910.logs.data.SafLogExporter
import io.github.hesamsharifi910.logs.service.ServiceStatusTracker

class AppContainer(application: Application) {
  val database: LogsDatabase = LogsDatabase.getInstance(application)
  val preferences: PreferencesRepository = PreferencesRepository(application)
  val safExporter: SafLogExporter = SafLogExporter(application, database.logDao())
  val repository: LogRepository = LogRepository(database.logDao(), safExporter)
  val serviceStatus: ServiceStatusTracker = ServiceStatusTracker()
}

class LogsApplication : Application() {
  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
  }
}
