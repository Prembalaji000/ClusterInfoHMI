package com.example.clusterinfo.domin


sealed interface VehicleReading<out T> {

    data object NotLoaded :
        VehicleReading<Nothing>

    data object PermissionDenied :
        VehicleReading<Nothing>

    data object UnsupportedOrInaccessible :
        VehicleReading<Nothing>

    data object Unavailable :
        VehicleReading<Nothing>

    data object Disconnected :
        VehicleReading<Nothing>

    data class Available<T>(

        val value: T,

        val timestampNanos: Long

    ) : VehicleReading<T>

    data class Stale<T>(

        val lastValue: T,

        val timestampNanos: Long

    ) : VehicleReading<T>

    data class Error(

        val message: String,

        val failure: VehicleFailure? = null

    ) : VehicleReading<Nothing>
}