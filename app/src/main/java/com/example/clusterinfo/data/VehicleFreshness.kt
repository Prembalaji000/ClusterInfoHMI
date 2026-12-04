package com.example.clusterinfo.data

import android.os.SystemClock
import com.example.clusterinfo.domin.VehicleReading
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.*

fun tickerFlow(
    intervalMillis: Long
): Flow<Unit> = flow {
    require(intervalMillis > 0)
    while (currentCoroutineContext().isActive) {
        emit(Unit)
        delay(intervalMillis)
    }
}

fun <T> Flow<VehicleReading<T>>.monitorFreshness(
    staleAfterMillis: Long = 1500L,
    checkIntervalMillis: Long = 250L,
    clockNanos: () -> Long = { SystemClock.elapsedRealtimeNanos() }
): Flow<VehicleReading<T>> {

    require(staleAfterMillis > 0)
    require(checkIntervalMillis > 0)

    return combine(
        this,
        tickerFlow(checkIntervalMillis)
    ) { reading, _ ->
        when (reading) {
            is VehicleReading.Available -> {
                val ageNanos = clockNanos() - reading.timestampNanos
                val ageMillis = ageNanos / 1_000_000L

                when {
                    ageNanos < 0L -> {
                        VehicleReading.Error(
                            "Invalid vehicle timestamp"
                        )
                    }

                    ageMillis >= staleAfterMillis -> {
                        VehicleReading.Stale(
                            lastValue = reading.value,
                            timestampNanos = reading.timestampNanos
                        )
                    }
                    else -> reading
                }
            }
            else -> reading
        }
    }.distinctUntilChanged()
}