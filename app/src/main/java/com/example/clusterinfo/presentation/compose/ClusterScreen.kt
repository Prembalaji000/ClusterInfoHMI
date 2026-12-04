package com.example.clusterinfo.presentation.compose

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin
import android.car.VehicleGear
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import com.example.clusterinfo.domin.ClimateCommandState
import com.example.clusterinfo.domin.LiveVehicleData
import com.example.clusterinfo.domin.VehicleReading
import kotlin.math.abs

@Composable
fun LiveDashboardScreen(
    state: LiveVehicleData,
    climateCommand: ClimateCommandState,
    onTemperatureChange: (Int) -> Unit,
    onReconnect: () -> Unit,
    onRetry: () -> Unit = {}
) {
    val speed = if (state.connected) {
        state.speedMs.availableValue()?.let {
            abs(it) * 3.6f
        }
    } else null
    val rpm = if (state.connected) {
        state.rpm.availableValue()
    } else null
    val gear = if (state.connected) {
        state.gear.availableValue()
    } else null
    val temperature = if (state.connected) {
        state.temperature.availableValue()
    } else null
    val config = state.climateConfig
    val canChangeTemperature = state.connected &&
                config?.canWrite == true &&
                temperature != null &&
                !climateCommand.isPending

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "SMART DRIVE",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (state.connected) {
                    "Connected"
                } else {
                    "Offline"
                },
                color = if (state.connected) {
                    Color(0xFF69D8B0)
                } else {
                    MaterialTheme.colorScheme.error
                }
            )
        }

        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth()
        ) {
            if (maxWidth >= 600.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedVehicleGauge(
                        value = speed,
                        maxValue = 240f,
                        unit = "km/h",
                        modifier = Modifier.weight(1f)
                    )
                    GearDisplay(gear)
                    AnimatedVehicleGauge(
                        value = rpm,
                        maxValue = 8000f,
                        unit = "RPM",
                        modifier = Modifier.weight(1f),
                        gaugeColor = Color(0xFF69D8B0)
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedVehicleGauge(
                        value = speed,
                        maxValue = 240f,
                        unit = "km/h",
                        modifier = Modifier.widthIn(
                            max = 320.dp
                        )
                    )
                    GearDisplay(gear)
                    AnimatedVehicleGauge(
                        value = rpm,
                        maxValue = 8000f,
                        unit = "RPM",
                        modifier = Modifier.widthIn(
                            max = 320.dp
                        ),
                        gaugeColor = Color(0xFF69D8B0)
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Climate control",
                    style = MaterialTheme.typography.titleLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FilledTonalButton(
                        modifier = Modifier.size(76.dp),
                        enabled = canChangeTemperature &&
                                    temperature != null &&
                                    config != null &&
                                    temperature >
                                    config.minTemperature,
                        onClick = {
                            onTemperatureChange(-1)
                        }
                    ) {
                        Text("−", fontSize = 24.sp)
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = temperature?.let {
                                "%.1f°C".format(it)
                            } ?: "--",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Confirmed setpoint")
                    }

                    FilledTonalButton(
                        modifier = Modifier.size(76.dp),
                        enabled = canChangeTemperature &&
                                    temperature != null &&
                                    config != null &&
                                    temperature <
                                    config.maxTemperature,
                        onClick = {
                            onTemperatureChange(1)
                        }
                    ) {
                        Text("+", fontSize = 24.sp)
                    }
                }

                if (climateCommand.isPending) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Requested: " + "${climateCommand.requestedTemperature}°C"
                    )
                }

                climateCommand.errorMessage?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (config == null) {
                    Text(
                        "Climate control unsupported or inaccessible"
                    )
                }
            }
        }

        if (!state.connected) {
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = onReconnect
            ) {
                Text("Reconnect vehicle service")
            }
        }

        VehicleStatusCard(
            title = "Engine RPM",
            reading = state.rpm,
            formatValue = { rpm ->
                "%.0f RPM".format(rpm)
            },
            modifier = Modifier.fillMaxWidth(),
            onRetry = onRetry
        )

        VehicleStatusCard(
            title = "Climate temperature",
            reading = state.temperature,
            formatValue = { temperature ->
                "%.1f°C".format(temperature)
            },
            modifier = Modifier.fillMaxWidth(),
            onRetry = onRetry
        )
    }
}

@Composable
private fun GearDisplay(gear: Int?) {
    val label = when (gear) {
        VehicleGear.GEAR_PARK -> "P"
        VehicleGear.GEAR_REVERSE -> "R"
        VehicleGear.GEAR_NEUTRAL -> "N"
        VehicleGear.GEAR_DRIVE -> "D"
        else -> "--"
    }

    Column(
        modifier = Modifier.padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontSize = 42.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text("GEAR")
    }
}

private fun <T> VehicleReading<T>.availableValue(): T? {
    return when (this) {
        is VehicleReading.Available -> value
        else -> null
    }
}

@Composable
fun AnimatedVehicleGauge(
    value: Float?,
    maxValue: Float,
    unit: String,
    modifier: Modifier = Modifier,
    gaugeColor: Color = Color(0xFF63C5FF)
) {
    require(maxValue > 0f)

    val validValue = value?.takeIf {
        it.isFinite() && it >= 0f
    }
    val animatedValue by animateFloatAsState(
        targetValue = validValue
            ?.coerceIn(0f, maxValue)
            ?: 0f,
        animationSpec = tween(100),
        label = "VehicleGauge"
    )

    Box(
        modifier = modifier.aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            val radius = size.minDimension * 0.40f
            val centerPoint = center
            val startAngle = 140f
            val sweepAngle = 260f
            val strokeWidth = 10.dp.toPx()
            val arcSize = Size(
                radius * 2,
                radius * 2
            )
            val topLeft = Offset(
                centerPoint.x - radius,
                centerPoint.y - radius
            )

            drawArc(
                color = Color(0xFF344454),
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round
                )
            )

            if (validValue != null) {
                val progress = animatedValue / maxValue

                drawArc(
                    color = gaugeColor,
                    startAngle = startAngle,
                    sweepAngle = sweepAngle * progress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(
                        width = strokeWidth,
                        cap = StrokeCap.Round
                    )
                )

                val needleAngle = startAngle + progress * sweepAngle
                val radians = Math.toRadians(
                    needleAngle.toDouble()
                )
                val needleEnd = Offset(
                    x = centerPoint.x +
                            cos(radians).toFloat() *
                            radius * 0.75f,
                    y = centerPoint.y +
                            sin(radians).toFloat() *
                            radius * 0.75f
                )

                drawLine(
                    color = gaugeColor,
                    start = centerPoint,
                    end = needleEnd,
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )

                drawCircle(
                    color = gaugeColor,
                    radius = 5.dp.toPx(),
                    center = centerPoint
                )
            }
        }

        Column(
            modifier = Modifier.offset(y = 45.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = validValue?.let {
                    "%.0f".format(it)
                } ?: "--",
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = unit,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}