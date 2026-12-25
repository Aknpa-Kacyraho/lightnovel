package com.kacyraho.lightnovel

import android.app.Application
import java.time.Instant
import kotlinx.coroutines.launch

class LightnovelApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.appScope.launch {
            container.database.libraryDao()
                .resetInterruptedTranslations(
                    updatedAt = Instant.now().toString(),
                    lastError = "上次翻译被中断，可以重试",
                )
        }
    }
}
