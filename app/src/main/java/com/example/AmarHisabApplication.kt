package com.example

import android.app.Application
import com.example.data.local.AmarHisabDatabase
import com.example.data.repository.AmarHisabRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AmarHisabApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AmarHisabDatabase by lazy {
        AmarHisabDatabase.getInstance(this)
    }

    val repository: AmarHisabRepository by lazy {
        AmarHisabRepository(database)
    }

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            repository.ensureSeeded()
        }
    }
}
