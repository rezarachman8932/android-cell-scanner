package com.app.pillar.ext

fun Any?.fmt(): String {
    return when (this) {
        null -> "-"
        // ----- INT -----
        is Int -> if (this == Int.MAX_VALUE || this < 0) "-" else this.toString()
        // ----- LONG -----
        is Long -> {
            // Android modem sometimes returns Int.MAX_VALUE (2147483647) even for Long fields.
            if (this == Long.MAX_VALUE || this == Int.MAX_VALUE.toLong() || this < 0) "-"
            else this.toString()
        }
        // ----- FLOAT -----
        is Float -> if (this.isNaN() || this == Float.MAX_VALUE) "-" else this.toString()
        // ----- DOUBLE -----
        is Double -> if (this.isNaN() || this == Double.MAX_VALUE) "-" else this.toString()
        // ----- STRING -----
        is String -> {
            val clean = this.trim()
            when {
                clean.isEmpty() -> "-"
                clean == Int.MAX_VALUE.toString() -> "-"
                clean == Float.MAX_VALUE.toString() -> "-"
                clean == Double.MAX_VALUE.toString() -> "-"
                clean == Long.MAX_VALUE.toString() -> "-"
                clean.equals("null", ignoreCase = true) -> "-"
                else -> clean.replace(",", " ")
            }
        }
        // ----- BOOLEAN -----
        is Boolean -> this.toString()
        // ----- FALLBACK -----
        else -> this.toString().ifBlank { "-" }
    }
}