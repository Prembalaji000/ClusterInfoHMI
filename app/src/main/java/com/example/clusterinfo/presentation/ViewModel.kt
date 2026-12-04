package com.example.clusterinfo.presentation

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.clusterinfo.data.CarServiceConnection
import com.example.clusterinfo.data.LiveVehicleRepository
import com.example.clusterinfo.data.toVehicleReading
import com.example.clusterinfo.domin.ClimateCommandState
import com.example.clusterinfo.domin.LiveVehicleData
import com.example.clusterinfo.domin.VehicleReading
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds

class ClusterViewModel(
    application: Application,
    private val connection: CarServiceConnection,
    private val repository: LiveVehicleRepository
): AndroidViewModel(application){

    private val viewModelState = MutableStateFlow(
        MyViewModelState(
            isLoading = false
        )
    )

    val uiState = viewModelState
        .map { it.uiState() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, viewModelState.value.uiState())

    private val refreshTrigger = MutableStateFlow(0L)

    @OptIn(ExperimentalCoroutinesApi::class)
    val vehicleState = combine(
        connection.propertyManager,
        refreshTrigger
    ) { manager, revision ->
        manager to revision
    }.flatMapLatest { (manager, _) ->
        withContext(Dispatchers.IO) {
            repository.printAvailableProperties(manager)
        }
        if (manager == null) {
            flowOf(
                LiveVehicleData.disconnected()
            )
        } else {
            repository.observeVehicle(manager)
                .onStart {
                    emit(
                        LiveVehicleData(connected = true)
                    )
                }
                .catch { error ->
                    if (error is CancellationException) {
                        throw error
                    }
                    Log.e(
                        "SmartDriveDebug",
                        "Vehicle observation failed",
                        error
                    )
                    val failure = error.toVehicleReading()
                    emit(
                        LiveVehicleData(
                            connected = connection.propertyManager.value === manager,
                            speedMs = failure,
                            rpm = failure,
                            gear = failure,
                            temperature = failure
                        )
                    )
                }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(
            stopTimeoutMillis = 5000,
            replayExpirationMillis = 0
        ),
        initialValue = LiveVehicleData()
    )

    private val _climateCommand =
        MutableStateFlow(ClimateCommandState())

    val climateCommand = _climateCommand.asStateFlow()

    private var commandJob: Job? = null

    init {
        connection.connect()
        observeConnection()
    }

    private fun observeConnection() {
        viewModelScope.launch {
            connection.propertyManager.collect { manager ->
                Log.d(
                    "SmartDriveDebug",
                    "CarPropertyManager: $manager"
                )
                if (manager == null) {
                    commandJob?.cancel()
                    _climateCommand.value = ClimateCommandState()
                }
            }
        }
    }

    fun retrySubscriptions() {
        refreshTrigger.update { it + 1 }
    }

    fun reconnect() {
        commandJob?.cancel()
        connection.disconnect()
        connection.connect()
    }

    fun changeTemperature(direction: Int) {
        if (direction != -1 && direction != 1) return
        if (commandJob?.isActive == true) return

        val manager = connection.propertyManager.value ?: return
        val state = vehicleState.value
        val config = state.climateConfig ?: return

        if (!state.connected || !config.canWrite) return

        val currentReading = state.temperature as? VehicleReading.Available<Float> ?: return
        val target = (currentReading.value + direction * config.step)
            .coerceIn(
                config.minTemperature,
                config.maxTemperature
            )

        if (abs(target - currentReading.value) < 0.001f) {
            return
        }

        commandJob = viewModelScope.launch {
            _climateCommand.value = ClimateCommandState(
                requestedTemperature = target,
                isPending = true
            )

            try {
                repository.setTemperature(
                    manager,
                    config,
                    target
                )

                val confirmed = withTimeoutOrNull(3000L.milliseconds) {
                    vehicleState.first { updated ->
                        val reading = updated.temperature as? VehicleReading.Available<Float>
                        connection.propertyManager.value === manager &&
                                updated.connected &&
                                updated.climateConfig?.areaId ==
                                config.areaId &&
                                reading != null &&
                                reading.timestampNanos >
                                currentReading.timestampNanos &&
                                abs(reading.value - target) < 0.01f
                    }
                }

                _climateCommand.value =   if (confirmed != null) {
                    ClimateCommandState()
                } else {
                    ClimateCommandState(
                        errorMessage =
                            "Temperature change not confirmed"
                    )
                }
            } catch (e: CancellationException) {
                _climateCommand.value = ClimateCommandState()
                throw e
            } catch (e: SecurityException) {
                _climateCommand.value =
                    ClimateCommandState(
                        errorMessage = "Climate control permission denied"
                    )
            } catch (e: Exception) {
                _climateCommand.value = ClimateCommandState(
                    errorMessage = e.message ?: "Temperature request failed"
                )
            }
        }
    }

    override fun onCleared() {
        commandJob?.cancel()
        connection.disconnect()
        super.onCleared()
    }

}

data class MyViewModelState(
    val isLoading: Boolean? = false
){
    fun uiState() = MyUiState(
        isLoading = isLoading
    )
}

data class MyUiState(
    val isLoading: Boolean?
)