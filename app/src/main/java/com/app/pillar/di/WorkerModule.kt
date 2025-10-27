package com.app.pillar.di

import com.app.pillar.scanner.foreground.UploadWorker
import org.koin.androidx.workmanager.dsl.worker
import org.koin.dsl.module

val workerModule = module {
    worker { UploadWorker(get(), get()) }
}