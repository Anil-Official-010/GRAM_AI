package com.gramai.app.model

data class PoliceStation(
    var id: String = "",
    var name: String = "",
    var address: String = "",
    var phone: String = "",
    var email: String = "",
    var jurisdiction: String = "",
    var isDefault: Boolean = false
)