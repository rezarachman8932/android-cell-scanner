package com.app.pillar.util

object ScanAttributes {

    fun generateOperatorsName(): MutableList<String> {
        val operators = mutableListOf("Indosat", "AXIS", "Smartfren", "Telkomsel", "XL", "Tri")
        return operators
    }

    fun generateRAT(): MutableList<String> {
        val rat = mutableListOf("GSM", "UMTS", "LTE", "NR")
        return rat
    }

    fun generateCellInformation(): MutableList<String> {
        val rat = mutableListOf("Cell ID", "eNodeB + Sector ID")
        return rat
    }

}