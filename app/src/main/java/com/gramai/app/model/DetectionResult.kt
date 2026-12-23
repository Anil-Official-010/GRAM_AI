package com.gramai.app.model

data class DetectionResult(
    val isScam: Boolean,
    val confidence: Double,
    val scamType: String,
    val matchedKeywords: List<String> = emptyList(),
    val recommendation: String = ""
)