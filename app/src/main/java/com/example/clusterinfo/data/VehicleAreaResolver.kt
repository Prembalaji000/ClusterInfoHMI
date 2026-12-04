package com.example.clusterinfo.data

import android.car.hardware.property.CarPropertyManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class VehicleAreaConfig(
    val areaId: Int,
    val minValue: Any?,
    val maxValue: Any?
)

class VehicleAreaResolver {
    suspend fun getSupportedAreas(
        manager: CarPropertyManager,
        propertyId: Int
    ): List<VehicleAreaConfig> =
        withContext(Dispatchers.IO) {
            val config = manager.getCarPropertyConfig(propertyId) ?: return@withContext emptyList()
            config.areaIds.map { areaId ->
                VehicleAreaConfig(
                    areaId = areaId,
                    minValue = config.getMinValue(areaId),
                    maxValue = config.getMaxValue(areaId)
                )
            }
        }

    fun findAreaForSeat(
        areas: List<VehicleAreaConfig>,
        seatId: Int
    ): VehicleAreaConfig? {
        return areas.firstOrNull { area ->
            (area.areaId and seatId) == seatId
        }
    }
}