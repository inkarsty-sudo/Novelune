package com.novelune

import android.app.Application
import com.novelune.data.worker.AutosaveExportWorker
import com.novelune.di.AppContainer

/**
 * Application entrypoint. Owns the [AppContainer] singleton and enqueues the
 * periodic WorkManager auto-export job on first start.
 */
class NoveluneApp : Application() {

    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        // WorkManager schedules the periodic auto-export on app start.
        AutosaveExportWorker.enqueue(this)
    }
}
