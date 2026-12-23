package com.gramai.app.model

data class ScamReport(
    val id: String = "",
    val villageId: String = "",
    val userId: String = "",
    val message: String = "",
    val sender: String? = null,
    val scamType: String = "",
    val confidence: Double = 0.0,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "pending"  // pending, investigated, resolved
)