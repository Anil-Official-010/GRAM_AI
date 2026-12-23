package com.gramai.app.model

data class Alert(
    val id: String = "",
    val villageId: String = "",
    val villageName: String = "",
    val message: String = "",
    val scamType: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val readBy: List<String> = emptyList()
)