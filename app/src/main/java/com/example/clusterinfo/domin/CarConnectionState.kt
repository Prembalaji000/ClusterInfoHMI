package com.example.clusterinfo.domin

sealed interface CarConnectionState {

    data object Disconnected :
        CarConnectionState

    data object Connecting :
        CarConnectionState

    data object Connected :
        CarConnectionState

    data object ServiceUnavailable :
        CarConnectionState

    data object UnsupportedDevice :
        CarConnectionState

    data class Error(
        val message: String
    ) : CarConnectionState
}