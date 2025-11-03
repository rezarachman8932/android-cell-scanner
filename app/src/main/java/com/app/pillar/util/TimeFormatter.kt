package com.app.pillar.util

import android.annotation.SuppressLint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TimeFormatter {
    @SuppressLint("ConstantLocale")
    private val sdf = SimpleDateFormat("yyyyMMdd HH:mm:ss.SSS", Locale.getDefault())

    fun format(timestamp: Long): String = sdf.format(Date(timestamp))
}