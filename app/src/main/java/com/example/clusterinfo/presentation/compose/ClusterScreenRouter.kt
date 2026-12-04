package com.example.clusterinfo.presentation.compose

import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.clusterinfo.presentation.ClusterViewModel
import org.koin.androidx.compose.koinViewModel

@Composable
fun ClusterScreenRouter(
    viewModel: ClusterViewModel = koinViewModel()
){
    val vehicleState by viewModel.vehicleState
        .collectAsStateWithLifecycle()

    val climateCommand by viewModel.climateCommand
        .collectAsStateWithLifecycle()

    val context = LocalContext.current

    val speedPermission = "android.car.permission.CAR_SPEED"

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                viewModel.retrySubscriptions()
            }
        }

    LaunchedEffect(Unit) {
        val isGranted = ContextCompat.checkSelfPermission(
                context,
                speedPermission
            ) == PackageManager.PERMISSION_GRANTED

        if (!isGranted) {
            permissionLauncher.launch(speedPermission)
        } else {
            viewModel.retrySubscriptions()
        }
    }

    LiveDashboardScreen(
        state = vehicleState,
        climateCommand = climateCommand,
        onTemperatureChange = viewModel::changeTemperature,
        onReconnect = viewModel::reconnect,
        onRetry = viewModel::retrySubscriptions
    )
}