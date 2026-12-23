package com.gramai.app.model

data class Village(
    val id: String = "",
    val name: String = "",
    val pincode: String = "",
    val location: String = "",
    val memberCount: Int = 0,
    val adminId: String = "",
    val createdAt: Long = System.currentTimeMillis()
)