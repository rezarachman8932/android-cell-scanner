package com.app.pillar.domain.model.scan

data class NeighborInfo(
    // LTE neighbors: up to 12 entries
    val lte: List<LteNeighbor> = emptyList(),

    // NR neighbors: up to 12
    val nr: List<NrNeighbor> = emptyList(),

    // GSM neighbors: up to 6
    val gsm: List<GsmNeighbor> = emptyList()
)