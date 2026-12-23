package com.gramai.app.model

data class User(
    val userId: String = "",
    val name: String = "",
    val mobile: String = "",
    val villageId: String = "",
    val villageName: String = "",
    val pincode: String = "",
    val place: String = "",
    val language: String = "en",
    val isActive: Boolean = true,
    val registeredAt: Long = System.currentTimeMillis()
)