package com.example.clusterinfo.data

import android.car.hardware.property.CarInternalErrorException
import android.car.hardware.property.PropertyAccessDeniedSecurityException
import android.car.hardware.property.PropertyNotAvailableAndRetryException
import android.car.hardware.property.PropertyNotAvailableException
import com.example.clusterinfo.domin.VehicleFailure
import com.example.clusterinfo.domin.VehicleReading
import kotlinx.coroutines.CancellationException

fun Throwable.toVehicleReading(): VehicleReading<Nothing> {

    return when (this) {
        is CancellationException -> throw this

        is PropertyAccessDeniedSecurityException -> {
            VehicleReading.Error(
                message = "Vehicle denied property access",
                failure = VehicleFailure.VehicleAccessDenied
            )
        }

        is SecurityException -> {
            VehicleReading.PermissionDenied
        }

        is PropertyNotAvailableAndRetryException -> {
            VehicleReading.Error(
                message = "Vehicle temporarily unavailable",
                failure = VehicleFailure.TemporarilyUnavailable
            )
        }

        is PropertyNotAvailableException -> {
            VehicleReading.Unavailable
        }

        is IllegalArgumentException -> {
            VehicleReading.Error(
                message = "Invalid vehicle property request",
                failure = VehicleFailure.InvalidRequest(
                    message ?: "Invalid request"
                )
            )
        }

        is CarInternalErrorException -> {
            VehicleReading.Error(
                message = "Internal vehicle error",
                failure = VehicleFailure.InternalError(
                    message ?: "Internal error"
                )
            )
        }

        else -> {
            VehicleReading.Error(
                message = "Vehicle communication failed",
                failure = VehicleFailure.Unknown(
                    message ?: "Unknown error"
                )
            )
        }
    }
}