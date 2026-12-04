package com.example.clusterinfo.domin

sealed interface VehicleFailure {

    data object PermissionDenied : VehicleFailure

    data object VehicleAccessDenied : VehicleFailure

    data object UnsupportedOrInaccessible : VehicleFailure

    data object TemporarilyUnavailable : VehicleFailure

    data object PropertyUnavailable : VehicleFailure

    data object Disconnected : VehicleFailure

    data class InvalidRequest(
        val message: String
    ) : VehicleFailure

    data class InternalError(
        val message: String
    ) : VehicleFailure

    data class Unknown(
        val message: String
    ) : VehicleFailure
}