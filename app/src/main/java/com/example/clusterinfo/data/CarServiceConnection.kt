package com.example.clusterinfo.data

import android.car.Car
import android.car.hardware.property.CarPropertyManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.MainThread
import com.example.clusterinfo.domin.CarConnectionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class CarServiceConnection(
    context: Context
) {
    private val appContext = context.applicationContext
    private var car: Car? = null
    private var generation = 0
    private val _connectionState = MutableStateFlow<CarConnectionState>(
        CarConnectionState.Disconnected
    )
    val connectionState = _connectionState.asStateFlow()
    private val _propertyManager = MutableStateFlow<CarPropertyManager?>(null)
    val propertyManager = _propertyManager.asStateFlow()

    @MainThread
    fun connect() {
        if (car != null) return
        val isAutomotive = appContext.packageManager.hasSystemFeature(
            PackageManager.FEATURE_AUTOMOTIVE
        )

        if (!isAutomotive) {
            _connectionState.value = CarConnectionState.UnsupportedDevice
            return
        }

        _connectionState.value = CarConnectionState.Connecting
        val currentGeneration = ++generation

        try {
            car = Car.createCar(
                appContext,
                null,
                Car.CAR_WAIT_TIMEOUT_DO_NOT_WAIT,
                Car.CarServiceLifecycleListener { connectedCar, ready ->
                    if (currentGeneration == generation) {
                        if (ready) {
                            initializeManagers(
                                connectedCar
                            )
                        } else {
                            _propertyManager.value = null
                            _connectionState.value = CarConnectionState.ServiceUnavailable
                        }
                    }
                }
            )

            if (car == null) {
                _propertyManager.value = null
                _connectionState.value =  CarConnectionState.Error(
                    "Unable to create Car connection"
                )
            }
        } catch (e: Exception) {
            _propertyManager.value = null
            _connectionState.value =  CarConnectionState.Error(
                e.message ?: "Connection failed"
            )
        }
    }

    private fun initializeManagers(
        connectedCar: Car
    ) {
        try {
            val manager = connectedCar.getCarManager(
                Car.PROPERTY_SERVICE
            ) as? CarPropertyManager

            if (manager == null) {
                _propertyManager.value = null
                _connectionState.value =  CarConnectionState.Error(
                    "Property manager unavailable"
                )
                return
            }

            _propertyManager.value = manager
            _connectionState.value = CarConnectionState.Connected
        } catch (e: Exception) {
            _propertyManager.value = null
            _connectionState.value =   CarConnectionState.Error(
                e.message ?: "Manager initialization failed"
            )
        }
    }

    @MainThread
    fun disconnect() {
        generation++
        _propertyManager.value = null
        val previousCar = car
        car = null
        try {
            previousCar?.disconnect()
        } finally {
            _connectionState.value = CarConnectionState.Disconnected
        }
    }
}