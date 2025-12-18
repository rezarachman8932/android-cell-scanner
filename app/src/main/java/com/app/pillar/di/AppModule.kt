package com.app.pillar.di

import android.telephony.TelephonyManager
import com.app.pillar.data.api.APIService
import com.app.pillar.data.config.FtpConfig
import com.app.pillar.data.repository.CellScannerRepositoryImpl
import com.app.pillar.data.repository.ConfigRepositoryImpl
import com.app.pillar.data.repository.UserRepositoryImpl
import com.app.pillar.data.repository.SessionRepositoryImpl
import com.app.pillar.data.repository.TaskRepositoryImpl
import com.app.pillar.domain.repository.CellScannerRepository
import com.app.pillar.domain.repository.ConfigRepository
import com.app.pillar.domain.repository.UserRepository
import com.app.pillar.domain.repository.SessionRepository
import com.app.pillar.domain.repository.TaskRepository
import com.app.pillar.domain.service.TaskAPIService
import com.app.pillar.domain.service.UserAPIService
import com.app.pillar.domain.usecase.scan.StartScanningUseCase
import com.app.pillar.domain.usecase.scan.StopScanningUseCase
import com.app.pillar.domain.usecase.csv.GetFileSessionUseCase
import com.app.pillar.domain.usecase.login.UserUseCase
import com.app.pillar.domain.usecase.sim.GetSimModeUseCase
import com.app.pillar.domain.usecase.sim.SetSimModeUseCase
import com.app.pillar.domain.usecase.task.TaskUseCase
import com.app.pillar.scanner.CellScanner
import com.app.pillar.scanner.collector.BatteryInfoCollector
import com.app.pillar.scanner.collector.DeviceInfoCollector
import com.app.pillar.scanner.collector.NetworkInfoCollector
import com.app.pillar.scanner.foreground.LocationProvider
import com.app.pillar.scanner.foreground.UploadScheduler
import com.app.pillar.scanner.handler.SimScanHandler
import com.app.pillar.ui.view.login.LoginViewModel
import com.app.pillar.ui.view.scan.ScannerViewModel
import com.app.pillar.ui.view.session.SessionViewModel
import com.app.pillar.ui.view.setting.SettingViewModel
import com.app.pillar.ui.view.splash.SplashViewModel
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

    // SimScanHandler binding
    single { SimScanHandler(androidContext(), get()) }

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
    single<ConfigRepository> { ConfigRepositoryImpl(androidContext()) }
    single<SessionRepository> { SessionRepositoryImpl() }

    // User Management API
    single { APIService.create<UserAPIService>(get()) }
    single<UserRepository> { UserRepositoryImpl(get()) }

    // Task API
    single { APIService.create<TaskAPIService>(get()) }
    single<TaskRepository> { TaskRepositoryImpl(get()) }

    // Use Cases
    factory { StartScanningUseCase(get()) }
    factory { StopScanningUseCase(get()) }
    factory { GetSimModeUseCase(get()) }
    factory { SetSimModeUseCase(get()) }
    factory { GetFileSessionUseCase(get()) }
    factory { UserUseCase(get(), get()) }
    factory { TaskUseCase(get(), get()) }

    // ViewModel
    viewModel { ScannerViewModel(get(), get(), get(), get()) }
    viewModel { SettingViewModel(get(), get()) }
    viewModel { SessionViewModel(get()) }
    viewModel { LoginViewModel(get(), get()) }
    viewModel { SplashViewModel(get()) }
}