package com.example.clusterinfo.domin


data class LiveVehicleData(
    val connected: Boolean = false,

    val speedMs: VehicleReading<Float> = VehicleReading.NotLoaded,

    val rpm: VehicleReading<Float> = VehicleReading.NotLoaded,

    val gear: VehicleReading<Int> = VehicleReading.NotLoaded,

    val temperature: VehicleReading<Float> = VehicleReading.NotLoaded,

    val climateConfig: ClimateConfig? = null
)