package com.app.pillar.data.repository

import android.content.Context
import android.content.Intent
import android.os.Build
import com.app.pillar.domain.repository.CellScannerRepository
import com.app.pillar.scanner.foreground.CellScannerService

class CellScannerRepositoryImpl : CellScannerRepository {

    override fun startScanning(context: Context, rotateMs: Long) {
        val intent = Intent(context, CellScannerService::class.java).apply {
            action = CellScannerService.ACTION_START
            putExtra(CellScannerService.EXTRA_ROTATE_MS, rotateMs)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    override fun stopScanning(context: Context) {
        val intent = Intent(context, CellScannerService::class.java).apply {
            action = CellScannerService.ACTION_STOP
        }

        context.startService(intent)
    }

}