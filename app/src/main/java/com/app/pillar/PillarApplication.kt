package com.app.pillar

import androidx.multidex.MultiDex
import androidx.multidex.MultiDexApplication
import com.app.pillar.di.appModule
import com.app.pillar.di.workerModule
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.component.KoinComponent
import org.koin.core.context.startKoin

class PillarApplication : MultiDexApplication(), KoinComponent {

    override fun onCreate() {
        super.onCreate()

        MultiDex.install(this)

        startKoin {
            androidContext(this@PillarApplication)
            workManagerFactory()
            modules(
                listOf(
                    appModule,
                    workerModule
                )
            )
        }
    }

}