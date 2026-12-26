package com.example

import android.app.Application
import com.example.core.CloudApiClient
import com.example.core.VoiceEngine
import com.example.data.LilithDatabase
import com.example.data.LilithPreferences
import com.example.data.LilithRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LilithApplication : Application() {
    lateinit var database: LilithDatabase
        private set
    lateinit var repository: LilithRepository
        private set
    lateinit var voiceEngine: VoiceEngine
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        database = LilithDatabase.getInstance(this)
        val prefs = LilithPreferences(this)
        val client = CloudApiClient()
        repository = LilithRepository(this, database.lilithDao(), prefs, client)
        voiceEngine = VoiceEngine(this)

        appScope.launch {
            repository.ensureSeeded()
        }

        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val trace = throwable.stackTraceToString().take(1800)
            runCatching {
                kotlinx.coroutines.runBlocking {
                    repository.logGotcha(
                        source = "JVM:${thread.name}",
                        summary = "${throwable::class.java.simpleName}: ${throwable.message.orEmpty()}",
                        backtrace = trace,
                        activeContext = "AUTO_CRASH_CAPTURE"
                    )
                }
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }
}
