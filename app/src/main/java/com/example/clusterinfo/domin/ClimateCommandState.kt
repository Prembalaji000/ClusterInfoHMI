package com.example.clusterinfo.domin

data class ClimateCommandState(
    val requestedTemperature: Float? = null,
    val isPending: Boolean = false,
    val errorMessage: String? = null
)