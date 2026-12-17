package com.ownly.app

import android.app.Application
import android.content.Context
import com.ownly.app.data.local.OwnlyDatabase
import com.ownly.app.data.local.SecureTokenStore
import com.ownly.app.data.remote.NetworkModule
import com.ownly.app.data.repository.OwnlyRepository
import com.ownly.app.worker.NotificationHelper
import com.ownly.app.worker.ReminderWorker
import com.ownly.app.worker.SyncWorker

class AppContainer(context: Context) {
    val tokenStore = SecureTokenStore(context)
    val apiService = NetworkModule.createApiService(tokenStore)
    val database = OwnlyDatabase.build(context)
    val repository = OwnlyRepository(context, apiService, database, tokenStore)
}

class OwnlyApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.ensureChannels(this)
        SyncWorker.schedulePeriodic(this)
        ReminderWorker.schedulePeriodic(this)
    }
}
