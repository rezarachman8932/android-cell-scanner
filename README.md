# 📡 Pillar Cell Scanner

Pillar Cell Scanner is an Android application for scanning nearby cell towers, logging signal information, and uploading data to a remote server.  
It leverages **TelephonyManager**, **Location APIs**, **Foreground Service**, **WorkManager**, and **Koin Dependency Injection**.

---

## 🚀 Features

- 📶 **Cell Tower Scanning** — Uses `TelephonyManager` to continuously capture tower info.
- 🗺️ **Location Tracking** — Attaches GPS coordinates to each cell scan.
- 🧾 **CSV Data Logging** — Efficiently stores scan results in rotating CSV files.
- ☁️ **Background Uploads** — Uses `WorkManager` to upload CSV files to an FTP server.
- 🔔 **Foreground Notifications** — Displays ongoing scanning status with a "Stop" action.
- ⚙️ **Koin DI Integration** — Clean modular architecture for easy injection of dependencies.

---

## 🧱 Architecture Overview

```
com.app.pillar
├── di
│   ├── AppModule.kt
│   └── WorkerModule.kt
│
├── scanner
│   ├── CellScanner.kt
│   ├── CellScanResult.kt
│   ├── DeviceInfoCollector.kt
│   └── LocationProvider.kt
│
├── service
│   └── CellScannerService.kt
│
├── worker
│   └── UploadWorker.kt
│
├── manager
│   ├── CsvWriterManager.kt
│   └── UploadScheduler.kt
│
├── utils
│   └── NotificationHelper.kt
│
├── ui
│   ├── ScannerActivity.kt
│   └── ScannerViewModel.kt
│
└── PillarApp.kt
```

---

## 🧩 Dependency Injection

All core components are wired using **Koin**.

### Example: `AppModule.kt`
```kotlin
val appModule = module {
    single {
        val context = androidContext()
        context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
    }

    single { CellScanner(androidContext()) }
    single { LocationProvider(androidContext()) }
    single { DeviceInfoCollector(androidContext()) }
    single { UploadScheduler(androidContext()) }
    factory { (sessionId: String) -> CsvWriterManager(androidContext(), sessionId) }
}
```

---

## 🛰️ Service Overview

### 🔹 `CellScannerService`
Foreground service that:
- Starts/stops scanning sessions.
- Collects cell & location data.
- Writes data to CSV.
- Triggers upload jobs via `UploadScheduler`.

#### Example: Start Service
```kotlin
val intent = Intent(context, CellScannerService::class.java).apply {
    action = CellScannerService.ACTION_START
    putExtra(CellScannerService.EXTRA_ROTATE_MS, 5 * 60 * 1000L)
}
ContextCompat.startForegroundService(context, intent)
```

#### Stop Service
```kotlin
val stopIntent = Intent(context, CellScannerService::class.java).apply {
    action = CellScannerService.ACTION_STOP
}
context.startService(stopIntent)
```

---

## ⚙️ WorkManager (Upload)

Uploads completed CSV files via `UploadWorker`:

```kotlin
val work = OneTimeWorkRequestBuilder<UploadWorker>()
    .setInputData(workDataOf(
        "file_path" to filePath,
        "session_id" to sessionId
    ))
    .build()

WorkManager.getInstance(context).enqueue(work)
```

---

## 🧾 Permissions

Make sure the following permissions are declared in `AndroidManifest.xml` and requested at runtime:

```xml
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.READ_PHONE_STATE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.WAKE_LOCK" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```

---

## 🏗️ Setup Instructions

### 1️⃣ Clone the project
```bash
git clone https://github.com/yourusername/network_scanner.git
cd network_scanner
```

### 2️⃣ Open in Android Studio
Make sure you’re using **Android Studio Giraffe** or later.

### 3️⃣ Sync Gradle dependencies
Android Studio will automatically sync dependencies on open.

### 4️⃣ Configure FTP Credentials
Edit `UploadWorker.kt`:
```kotlin
val ftpHost = "ftp.example.com"
val ftpUser = "ftpuser"
val ftpPass = "ftppass"
```

### 5️⃣ Build & Run
Grant required permissions and press ▶️ to start.

---

## 🧠 Technical Notes

- CSV files rotate every X minutes (default: 5 min, adjustable via `EXTRA_ROTATE_MS`).
- Uploads are retried automatically by `WorkManager` with exponential backoff.
- Notifications persist while scanning to comply with Android background restrictions.
- Supports Android 8.0 (API 26) and above.

---

## 🧰 Tech Stack

| Component | Library |
|------------|----------|
| Dependency Injection | [Koin](https://insert-koin.io/) |
| Background Jobs | [WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager) |
| Coroutines | Kotlin Coroutines |
| CSV Writing | Custom CSV Manager |
| Notifications | Android NotificationCompat |
| Networking | Apache Commons Net (FTPClient) |

---

## 🧑‍💻 Author

**Reza Rachman**  
📧 rezarachman8932@gmail.com  
💼 [LinkedIn](https://www.linkedin.com/in/reza-rachman-12391537/)

---

## 🪪 License

Pillar Technology License © 2025 Reza Rachman
