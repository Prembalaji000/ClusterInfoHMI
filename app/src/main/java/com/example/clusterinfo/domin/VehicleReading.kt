package com.example.clusterinfo.domin


sealed interface VehicleReading<out T> {

    data object NotLoaded :
        VehicleReading<Nothing>

    data class Available<T>(

        val value: T,

        val timestampNanos: Long

    ) : VehicleReading<T>

    data object Unavailable :
        VehicleReading<Nothing>

    data object UnsupportedOrInaccessible :
        VehicleReading<Nothing>

    data object PermissionDenied :
        VehicleReading<Nothing>

    data class Error(

        val message: String

    ) : VehicleReading<Nothing>
}