package com.app.pillar.util

object ScanAttributes {

    fun generateOperatorsName(): MutableList<String> {
        val operators = mutableListOf("Indosat", "Telkomsel", "XL Axiata", "Smartfren")
        return operators
    }

    fun generateRAT(): MutableList<String> {
        val rat = mutableListOf("GSM", "UMTS", "LTE", "NR")
        return rat
    }

}