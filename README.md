# 📡 Pillar Cell Scanner

Pillar Cell Scanner is an Android application for scanning nearby cell towers, collecting signal and device metadata, and uploading scan results to a remote backend.
It is built with a **clean, layered architecture** using **Kotlin**, **Koin**, **Foreground Services**, and **WorkManager**.

---

## 🚀 Features

- 📶 **Cell Tower Scanning** — Collects LTE/NR/GSM/WCDMA cell info via `TelephonyManager`
- 🗺️ **Location Awareness** — Attaches GPS data to scan results
- 🧠 **Foreground Scanning Engine** — Long-running scans handled safely via foreground services
- 📦 **Batching & Persistence** — Scan results are buffered and persisted before upload
- ☁️ **Background Upload** — Reliable uploads using `WorkManager`
- 🔔 **Foreground Notifications** — Required persistent notification with control actions
- 🧩 **Clean Architecture + DI** — Clear separation of domain, data, and UI layers using Koin

---

## 🧱 Project Structure

```
com.app.pillar
├── broadcast
│   └── (System & app broadcast receivers)
│
├── data
│   ├── api
│   │   └── (Remote API / FTP / HTTP definitions)
│   ├── config
│   │   └── (Runtime & environment configuration)
│   ├── confirmation
│   │   └── (Upload / scan confirmation logic)
│   ├── repository
│   │   └── (Data-layer repository implementations)
│   └── scan_search
│       └── (Search & filtering for scan results)
│
├── di
│   ├── AppModule.kt
│   └── WorkerModule.kt
│
├── domain
│   ├── model
│   │   └── (Pure domain models)
│   ├── repository
│   │   └── (Repository interfaces)
│   ├── service
│   │   └── (Business services)
│   └── usecase
│       └── (Application use cases)
│
├── ext
│   └── (Kotlin extension functions)
│
├── helper
│   └── (Utility helpers & formatters)
│
├── scanner
│   ├── collector
│   │   └── (Cell, device & location collectors)
│   ├── foreground
│   │   └── (Foreground service orchestration)
│   ├── handler
│   │   └── (Scan event handlers & processors)
│   └── CellScanner.kt
│
├── ui
│   ├── dialog
│   ├── theme
│   └── view
│
├── util
│   └── (General utilities & constants)
│
├── PillarApplication.kt
│
└── AndroidManifest.xml
```

---

## 🧩 Architecture Overview

This project follows **Clean Architecture** principles:

- **UI Layer** → `ui/`
- **Domain Layer** → `domain/`
- **Data Layer** → `data/`
- **Framework / Platform** → `scanner/`, `broadcast/`, `di/`

Each layer depends only on the layer below it.

---

## 🧠 Dependency Injection (Koin)

All core dependencies are provided via Koin modules.

### Example: `AppModule.kt`
```kotlin
val appModule = module {

    single {
        androidContext().getSystemService(
            Context.TELEPHONY_SERVICE
        ) as TelephonyManager
    }

    single { CellScanner(get(), get(), get()) }

    single<ScanRepository> { ScanRepositoryImpl(get()) }

    factory { StartScanUseCase(get()) }
}
```

### Worker Injection
Workers are injected via `WorkerModule.kt` using `KoinWorkerFactory`.

---

## 🛰️ Foreground Scanning

The scanning process is managed by a foreground service that:

- Starts and stops scan sessions
- Collects cell, device, and location data
- Emits scan events to handlers
- Persists results for upload

This ensures compliance with Android background execution limits.

---

## ⚙️ Background Uploads (WorkManager)

Uploads are handled reliably using `WorkManager`:

- Automatic retries with backoff
- Survives app restarts
- Network-aware constraints

```kotlin
val workRequest = OneTimeWorkRequestBuilder<UploadWorker>()
    .setInputData(workDataOf("session_id" to sessionId))
    .build()

WorkManager.getInstance(context).enqueue(workRequest)
```

---

## 🧾 Required Permissions

```xml
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.READ_PHONE_STATE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.WAKE_LOCK" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```

Runtime permission handling is required for **Location** and **Phone State**.

---

## 🏗️ Setup Instructions

### 1️⃣ Clone Repository
```bash
git clone https://github.com/yourusername/pillar-cell-scanner.git
cd pillar-cell-scanner
```

### 2️⃣ Open in Android Studio
Use **Android Studio Giraffe or newer**.

### 3️⃣ Configure Upload Endpoint
Update configuration under:
```
data/config/
```

### 4️⃣ Build & Run
Grant permissions and start scanning.

---

## 🧰 Tech Stack

| Area | Technology |
|------|-----------|
| Language | Kotlin |
| DI | Koin |
| Background Jobs | WorkManager |
| Concurrency | Kotlin Coroutines |
| Architecture | Clean Architecture |
| Services | Foreground Service |
| Networking | FTP / HTTP (configurable) |

---

## 🧑‍💻 Author

**Reza Rachman**  
📧 rezarachman8932@gmail.com  
💼 LinkedIn: https://www.linkedin.com/in/reza-rachman-12391537/

---

## 🪪 License

Pillar Technology License © 2026 Reza Rachman
