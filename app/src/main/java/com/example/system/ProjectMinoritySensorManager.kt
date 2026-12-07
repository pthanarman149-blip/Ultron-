package com.example.system

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

/**
 * Project Minority — Phone-Compatible Touchless Gesture Trigger Engine.
 * Uses Android SensorManager (Proximity Wave + Kinetic Shake) with battery-safe lifecycle binding.
 */
class ProjectMinoritySensorManager(
    context: Context,
    private val onProximityWaveTrigger: () -> Unit,
    private val onShakeTrigger: () -> Unit
) : SensorEventListener {

    private val sensorManager = context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val proximitySensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)
    private val accelerometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    val hasProximitySensor: Boolean get() = proximitySensor != null
    val hasAccelerometer: Boolean get() = accelerometer != null

    private var proximityEnabled = false
    private var shakeEnabled = false

    private var wasNear = false
    private var nearTimestampMs = 0L
    private var lastTriggerMs = 0L

    private var lastShakeEventMs = 0L
    private var shakeHits = 0

    fun configure(proximity: Boolean, shake: Boolean) {
        if (proximityEnabled == proximity && shakeEnabled == shake) return
        proximityEnabled = proximity
        shakeEnabled = shake
        unregisterAll()

        if (proximityEnabled && proximitySensor != null) {
            sensorManager?.registerListener(this, proximitySensor, SensorManager.SENSOR_DELAY_UI)
        }
        if (shakeEnabled && accelerometer != null) {
            sensorManager?.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun unregisterAll() {
        sensorManager?.unregisterListener(this)
        wasNear = false
        shakeHits = 0
    }

    override fun onSensorChanged(event: SensorEvent) {
        val now = System.currentTimeMillis()
        when (event.sensor.type) {
            Sensor.TYPE_PROXIMITY -> {
                if (!proximityEnabled) return
                val maxRange = proximitySensor?.maximumRange ?: 5f
                val isNear = event.values.firstOrNull()?.let { it < maxRange && it < 3.0f } ?: false
                if (isNear && !wasNear) {
                    wasNear = true
                    nearTimestampMs = now
                } else if (!isNear && wasNear) {
                    wasNear = false
                    val holdMs = now - nearTimestampMs
                    if (holdMs in 60L..1200L && now - lastTriggerMs > 2200L) {
                        lastTriggerMs = now
                        onProximityWaveTrigger()
                    }
                }
            }

            Sensor.TYPE_ACCELEROMETER -> {
                if (!shakeEnabled) return
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val gForce = sqrt((x * x + y * y + z * z).toDouble()) / SensorManager.GRAVITY_EARTH
                if (gForce > 2.35) {
                    if (now - lastShakeEventMs > 1200L) {
                        shakeHits = 0
                    }
                    lastShakeEventMs = now
                    shakeHits++
                    if (shakeHits >= 2 && now - lastTriggerMs > 2500L) {
                        shakeHits = 0
                        lastTriggerMs = now
                        onShakeTrigger()
                    }
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
