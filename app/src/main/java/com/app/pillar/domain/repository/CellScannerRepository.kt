package com.app.pillar.domain.repository

import android.content.Context

interface CellScannerRepository {
    fun startScanning(context: Context, rotateMs: Long)
    fun stopScanning(context: Context)
}