package com.example.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class LiveStepTelemetry(
    val sensorAvailable: Boolean,
    val totalBootSteps: Int = 0
)

object WearableStepSensorManager {
    fun isStepCounterAvailable(context: Context): Boolean {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        return sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null
    }

    fun observeStepCounter(context: Context): Flow<LiveStepTelemetry> = callbackFlow {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val stepSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

        if (sensorManager == null || stepSensor == null) {
            trySend(LiveStepTelemetry(sensorAvailable = false, totalBootSteps = 0))
            awaitClose { }
            return@callbackFlow
        }

        trySend(LiveStepTelemetry(sensorAvailable = true, totalBootSteps = 0))

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val steps = event?.values?.firstOrNull()?.toInt() ?: return
                trySend(LiveStepTelemetry(sensorAvailable = true, totalBootSteps = steps))
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, stepSensor, SensorManager.SENSOR_DELAY_UI)
        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }
}
