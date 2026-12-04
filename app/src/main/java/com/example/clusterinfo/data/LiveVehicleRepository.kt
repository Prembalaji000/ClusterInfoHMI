package com.example.clusterinfo.data

import android.car.VehiclePropertyIds
import android.car.hardware.CarPropertyConfig
import android.car.hardware.CarPropertyValue
import android.car.hardware.property.CarPropertyManager
import android.util.Log
import com.example.clusterinfo.domin.ClimateConfig
import com.example.clusterinfo.domin.LiveVehicleData
import com.example.clusterinfo.domin.VehicleReading
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext

class LiveVehicleRepository {

    fun printAvailableProperties(
        manager: CarPropertyManager?
    ) {
        val properties = manager?.propertyList

        Log.d(
            "SmartDriveDebugTesting",
            "Total accessible properties: ${properties?.size}"
        )

        properties?.forEach { config ->

            Log.d(
                "SmartDriveDebugTesting",
                """
            Name: ${VehiclePropertyIds.toString(config.propertyId)}
            ID: ${config.propertyId}
            Access: ${config.access}
            Change Mode: ${config.changeMode}
            Areas: ${config.areaIds.contentToString()}
            --------------------------
            """.trimIndent()
            )
        }
    }

    fun observeVehicle(
        manager: CarPropertyManager
    ): Flow<LiveVehicleData> = flow {
        val climateConfig = try {
            getClimateConfig(manager)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        val temperatureFlow =  if (climateConfig != null) {
            observeTemperature(
                manager,
                climateConfig.areaId
            )
        } else {
            flowOf(
                VehicleReading.UnsupportedOrInaccessible
            )
        }
        emitAll(
            combine(
                observeSpeed(manager),
                observeRpm(manager),
                observeGear(manager),
                temperatureFlow
            ) { speed, rpm, gear, temperature ->
                LiveVehicleData(
                    connected = true,
                    speedMs = speed,
                    rpm = rpm,
                    gear = gear,
                    temperature = temperature,
                    climateConfig = climateConfig
                )
            }
        )
    }

    fun observeTemperature(
        manager: CarPropertyManager,
        areaId: Int
    ): Flow<VehicleReading<Float>> {
        return observeProperty(
            manager = manager,
            propertyId = VehiclePropertyIds.HVAC_TEMPERATURE_SET,
            type = Float::class.javaObjectType,
            areaId = areaId
        )
    }

    suspend fun getClimateConfig(
        manager: CarPropertyManager
    ): ClimateConfig? = withContext(Dispatchers.IO) {
        val config = manager.getCarPropertyConfig(
            VehiclePropertyIds.HVAC_TEMPERATURE_SET
        ) ?: return@withContext null
        val areaId = config.areaIds.firstOrNull()
            ?: return@withContext null
        val min = config.getMinValue(areaId) as? Float
            ?: return@withContext null
        val max = config.getMaxValue(areaId) as? Float
            ?: return@withContext null
        val step = config.configArray
            .getOrNull(2)
            ?.div(10f)
            ?: return@withContext null
        if (
            !min.isFinite() ||
            !max.isFinite() ||
            min > max ||
            !step.isFinite() ||
            step <= 0f
        ) {
            return@withContext null
        }

        ClimateConfig(
            areaId = areaId,
            minTemperature = min,
            maxTemperature = max,
            step = step,
            canWrite = config.access == CarPropertyConfig.VEHICLE_PROPERTY_ACCESS_READ_WRITE
        )
    }

    fun observeRpm(
        manager: CarPropertyManager
    ): Flow<VehicleReading<Float>> {
        return observeProperty(
            manager = manager,
            propertyId = VehiclePropertyIds.ENGINE_RPM,
            type = Float::class.javaObjectType,
            requestedRate = 10f

        ).conflate()
            .monitorFreshness(
                staleAfterMillis = 1500L
            )
    }

    fun observeGear(
        manager: CarPropertyManager
    ): Flow<VehicleReading<Int>> {
        return observeProperty(
            manager = manager,
            propertyId = VehiclePropertyIds.GEAR_SELECTION,
            type = Int::class.javaObjectType
        )
    }

    fun observeSpeed(
        manager: CarPropertyManager
    ): Flow<VehicleReading<Float>> {
        return observeProperty(
            manager = manager,
            propertyId = VehiclePropertyIds.PERF_VEHICLE_SPEED,
            type = Float::class.javaObjectType,
            requestedRate = 10f
        ).conflate()
            .monitorFreshness(
                staleAfterMillis = 1500L,
                checkIntervalMillis = 250L
            )
    }

    @Suppress("DEPRECATION")
    fun <T : Any> observeProperty(
        manager: CarPropertyManager,
        propertyId: Int,
        type: Class<T>,
        areaId: Int = 0,
        requestedRate: Float = 0f
    ): Flow<VehicleReading<T>> = callbackFlow {
        val config = manager.getCarPropertyConfig(propertyId)
        Log.d(
            "SmartDriveDebug",
            "Property ID: $propertyId"
        )

        Log.d(
            "SmartDriveDebug",
            "Config: $config"
        )

        Log.d(
            "SmartDriveDebug",
            "Area IDs: ${config?.areaIds?.contentToString()}"
        )
        Log.d(
            "SmartDriveDebug",
            """
    Property: ${VehiclePropertyIds.toString(propertyId)}
    Property ID: $propertyId
    Config: $config
    Area IDs: ${config?.areaIds?.contentToString()}
    """.trimIndent()
        )
        if (config == null || areaId !in config.areaIds) {
            trySend(
                VehicleReading.UnsupportedOrInaccessible
            )
            close()
            return@callbackFlow
        }
        val rate = if (config.changeMode == CarPropertyConfig.VEHICLE_PROPERTY_CHANGE_MODE_CONTINUOUS) {
            requestedRate.coerceIn(
                config.minSampleRate,
                config.maxSampleRate
            )
        } else {
            CarPropertyManager.SENSOR_RATE_ONCHANGE
        }

        val callback = object : CarPropertyManager.CarPropertyEventCallback {
            override fun onChangeEvent(
                value: CarPropertyValue<*>
            ) {
                Log.d(
                    "SmartDriveDebug",
                    """
        Property ID: ${value.propertyId}
        Area ID: ${value.areaId}
        Value: ${value.value}
        Status: ${value.status}
        Timestamp: ${value.timestamp}
        """.trimIndent()
                )
                if (
                    value.propertyId != propertyId ||
                    value.areaId != areaId
                ) {
                    return
                }

                val reading: VehicleReading<T> =
                    when (value.status) {
                        CarPropertyValue.STATUS_AVAILABLE -> {
                            val rawValue = value.value
                            if (type.isInstance(rawValue)) {
                                VehicleReading.Available(
                                    value = type.cast(rawValue)!!,
                                    timestampNanos = value.timestamp
                                )
                            } else {
                                VehicleReading.Error(
                                    "Unexpected property type"
                                )
                            }
                        }
                        CarPropertyValue.STATUS_ERROR -> {
                            VehicleReading.Error(
                                "Vehicle property error"
                            )
                        }
                        else -> VehicleReading.Unavailable
                    }
                trySend(reading)
            }

            override fun onErrorEvent(
                propertyId: Int,
                areaId: Int
            ) {
                Log.e(
                    "LiveVehicle",
                    "Write error: $propertyId / $areaId"
                )
            }
        }
        val registered = manager.registerCallback(
            callback,
            propertyId,
            rate
        )
        Log.d(
            "SmartDriveDebug",
            "Property: $propertyId, Registered: $registered"
        )
        if (!registered) {
            trySend(
                VehicleReading.Error(
                    "Subscription registration failed"
                )
            )
            close()
            return@callbackFlow
        }
        awaitClose {
            try {
                manager.unregisterCallback(callback)
            } catch (e: Exception) {
                Log.w(
                    "LiveVehicle",
                    "Subscription cleanup failed",
                    e
                )
            }
        }

    }.flowOn(Dispatchers.IO)
        .catch { error ->
            if (error is CancellationException) {
                throw error
            }
            Log.e(
                "SmartDriveDebug",
                "Property subscription failed: $propertyId",
                error
            )
            emit(error.toVehicleReading())
        }
        .onStart {
            emit(VehicleReading.NotLoaded)
        }

    suspend fun setTemperature(
        manager: CarPropertyManager,
        config: ClimateConfig,
        temperature: Float
    ) = withContext(Dispatchers.IO) {
        require(config.canWrite) {
            "Temperature property is read-only"
        }
        require(
            temperature.isFinite() &&
                    temperature in
                    config.minTemperature..config.maxTemperature
        ) {
            "Temperature outside supported range"
        }
        val steps =  (temperature - config.minTemperature) /
                config.step
        require(
            kotlin.math.abs(
                steps - kotlin.math.round(steps)
            ) < 0.001f
        ) {
            "Unsupported temperature increment"
        }
        manager.setFloatProperty(
            VehiclePropertyIds.HVAC_TEMPERATURE_SET,
            config.areaId,
            temperature
        )
    }
}