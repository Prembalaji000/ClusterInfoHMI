package com.example.clusterinfo.domin


data class ClimateConfig(

    val areaId: Int,

    val minTemperature: Float,

    val maxTemperature: Float,

    val step: Float,

    val canWrite: Boolean
)