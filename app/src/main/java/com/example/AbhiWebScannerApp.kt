package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.repository.ScannerRepository
import com.example.data.repository.StatusMediaRepository
import com.example.data.security.CryptoStorage
import com.example.util.NetworkMonitor

class AppContainer(application: Application) {
    val cryptoStorage = CryptoStorage(application)
    val database = AppDatabase.getInstance(application)
    val networkMonitor = NetworkMonitor(application)
    val scannerRepository = ScannerRepository(application, database, cryptoStorage)
    val statusMediaRepository = StatusMediaRepository(application, database)
}

class AbhiWebScannerApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
