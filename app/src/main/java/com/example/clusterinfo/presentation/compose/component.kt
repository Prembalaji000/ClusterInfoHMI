package com.example.clusterinfo.presentation.compose

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.clusterinfo.domin.VehicleFailure
import com.example.clusterinfo.domin.VehicleReading


@Composable
fun <T> VehicleStatusCard(
    title: String,
    reading: VehicleReading<T>,
    formatValue: (T) -> String,
    modifier: Modifier = Modifier,
    onPermissionClick: (() -> Unit)? = null,
    onRetry: (() -> Unit)? = null
) {
    val value = when (reading) {
        is VehicleReading.Available -> formatValue(reading.value)
        else -> "--"
    }

    val status = when (reading) {
        VehicleReading.NotLoaded -> "Waiting for vehicle data"
        VehicleReading.PermissionDenied -> "Permission required"
        VehicleReading.UnsupportedOrInaccessible -> "Unsupported or inaccessible"
        VehicleReading.Unavailable -> "Currently unavailable"
        VehicleReading.Disconnected -> "Vehicle service disconnected"
        is VehicleReading.Available -> "Available"
        is VehicleReading.Stale -> "Vehicle data is stale"
        is VehicleReading.Error -> reading.message
    }

    val statusColor = when (reading) {
        is VehicleReading.Available -> Color(0xFF279875)
        VehicleReading.NotLoaded -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.error
    }

    Card(
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = value,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = status,
                color = statusColor,
                style = MaterialTheme.typography.bodyMedium
            )

            if (reading == VehicleReading.NotLoaded) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (
                reading == VehicleReading.PermissionDenied &&
                onPermissionClick != null
            ) {
                Button(
                    onClick = onPermissionClick
                ) {
                    Text("Grant permission")
                }
            }

            if (onRetry != null && (reading is VehicleReading.Stale || reading == VehicleReading.Unavailable ||
                        (reading is VehicleReading.Error && reading.failure == VehicleFailure.TemporarilyUnavailable))
            ) {
                OutlinedButton(
                    onClick = onRetry
                ) {
                    Text("Retry")
                }
            }
        }
    }
}