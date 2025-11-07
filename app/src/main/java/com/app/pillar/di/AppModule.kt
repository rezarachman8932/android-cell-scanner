package com.app.pillar.di

import android.telephony.TelephonyManager
import com.app.pillar.data.config.FtpConfig
import com.app.pillar.data.repository.CellScannerRepositoryImpl
import com.app.pillar.domain.repository.CellScannerRepository
import com.app.pillar.domain.usecase.StartScanningUseCase
import com.app.pillar.domain.usecase.StopScanningUseCase
import com.app.pillar.scanner.CellScanner
import com.app.pillar.scanner.collector.BatteryInfoCollector
import com.app.pillar.scanner.collector.DeviceInfoCollector
import com.app.pillar.scanner.collector.NetworkInfoCollector
import com.app.pillar.scanner.foreground.LocationProvider
import com.app.pillar.scanner.foreground.UploadScheduler
import com.app.pillar.ui.view.scan.ScannerViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    // Android System Services
    single {
        val context = androidContext()
        context.getSystemService(android.content.Context.TELEPHONY_SERVICE) as TelephonyManager
    }

    // Core Scanning + Context Providers
    single { CellScanner(androidContext()) }
    single { LocationProvider(androidContext()) }
    single { DeviceInfoCollector(androidContext()) }
    single { BatteryInfoCollector(androidContext()) }
    single { NetworkInfoCollector(androidContext()) }

    // Upload Manager
    single { UploadScheduler(androidContext()) }

    // FTP Config
    single {
        FtpConfig(
            host = "63.32.103.116",
            username = "ftp_user_1",
            password = "Kste4Q#Z0KgY41H0",
            timeout = 15_000
        )
    }

    // Repository
    single<CellScannerRepository> { CellScannerRepositoryImpl() }

    // Use Cases
    factory { StartScanningUseCase(get()) }
    factory { StopScanningUseCase(get()) }

    // ViewModel
    viewModel { ScannerViewModel(get(), get()) }
}