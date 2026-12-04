package com.clara.p08_qiblat_finder;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

/**
 * Handles hardware accelerometer and magnetometer sensor listeners for compass orientation.
 */
public class CompassManager implements SensorEventListener {

    public interface CompassListener {
        void onHeadingChanged(float headingDegrees);
        void onAccuracyChanged(int accuracy);
    }

    private final SensorManager sensorManager;
    private final Sensor accelerometer;
    private final Sensor magnetometer;

    private final float[] gravity = new float[3];
    private final float[] geomagnetic = new float[3];
    private boolean hasGravity = false;
    private boolean hasGeomagnetic = false;

    private float currentHeading = 0f;
    private CompassListener listener;
    private boolean isListening = false;

    // Low-pass filter smoothing coefficient (0.15f for balanced responsiveness and noise reduction)
    private static final float ALPHA = 0.15f;

    public CompassManager(Context context) {
        sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        } else {
            accelerometer = null;
            magnetometer = null;
        }
    }

    /**
     * Checks whether physical compass sensors (Accelerometer + Magnetometer) are present.
     */
    public boolean isCompassSensorAvailable() {
        return sensorManager != null && accelerometer != null && magnetometer != null;
    }

    public void setCompassListener(CompassListener listener) {
        this.listener = listener;
    }

    public void start() {
        if (!isListening && isCompassSensorAvailable()) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME);
            sensorManager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_GAME);
            isListening = true;
        }
    }

    public void stop() {
        if (isListening && sensorManager != null) {
            sensorManager.unregisterListener(this);
            isListening = false;
            hasGravity = false;
            hasGeomagnetic = false;
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            lowPassFilter(event.values, gravity);
            hasGravity = true;
        } else if (event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            lowPassFilter(event.values, geomagnetic);
            hasGeomagnetic = true;
        }

        if (hasGravity && hasGeomagnetic) {
            float[] R = new float[9];
            float[] I = new float[9];

            boolean success = SensorManager.getRotationMatrix(R, I, gravity, geomagnetic);
            if (success) {
                float[] orientation = new float[3];
                SensorManager.getOrientation(R, orientation);

                // orientation[0] is azimuth in radians (-PI to +PI)
                float azimuthRad = orientation[0];
                float azimuthDeg = (float) Math.toDegrees(azimuthRad);

                // Normalize to 0° - 360°
                float newHeading = (azimuthDeg + 360.0f) % 360.0f;

                // Smooth continuous angle transition without 0/360 boundary flip
                currentHeading = smoothAngle(currentHeading, newHeading, 0.25f);

                if (listener != null) {
                    listener.onHeadingChanged(currentHeading);
                }
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        if (listener != null && sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            listener.onAccuracyChanged(accuracy);
        }
    }

    /**
     * Applies Exponential Moving Average low pass filter to raw sensor readings.
     */
    private void lowPassFilter(float[] input, float[] output) {
        for (int i = 0; i < input.length; i++) {
            output[i] = output[i] + ALPHA * (input[i] - output[i]);
        }
    }

    /**
     * Smoothly interpolates angle handling 0° / 360° boundary wraparound smoothly.
     */
    public static float smoothAngle(float current, float target, float factor) {
        float delta = (target - current + 540.0f) % 360.0f - 180.0f;
        float result = current + delta * factor;
        return (result + 360.0f) % 360.0f;
    }
}
