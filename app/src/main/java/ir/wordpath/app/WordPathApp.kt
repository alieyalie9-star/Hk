package ir.wordpath.app

import android.app.Application
import ir.wordpath.app.service.ReminderWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class WordPathApp : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ReminderWorker.createChannel(this)
        appScope.launch {
            val settings = container.settingsRepository.settings.first()
            if (settings.remindersEnabled) {
                ReminderWorker.schedule(this@WordPathApp, settings.reminderHour, settings.reminderMinute)
            }
        }
    }
}
