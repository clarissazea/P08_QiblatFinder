package com.clara.p08_qiblat_finder;

import java.util.Locale;

/**
 * Helper class for Qibla direction and spherical distance calculations to Mecca (Kaaba).
 */
public class QiblaCalculator {

    // Exact Coordinates of Kaaba, Mecca
    public static final double KAABA_LATITUDE = 21.422487;
    public static final double KAABA_LONGITUDE = 39.826206;

    /**
     * Calculates the Qibla initial bearing (azimuth in degrees 0° - 360°)
     * from user coordinates to Kaaba using Great-Circle spherical trigonometry.
     *
     * @param userLat User latitude in degrees
     * @param userLng User longitude in degrees
     * @return Qibla azimuth in degrees (0.0 to 360.0)
     */
    public static float calculateQiblaAzimuth(double userLat, double userLng) {
        double userLatRad = Math.toRadians(userLat);
        double kaabaLatRad = Math.toRadians(KAABA_LATITUDE);
        double deltaLngRad = Math.toRadians(KAABA_LONGITUDE - userLng);

        double y = Math.sin(deltaLngRad) * Math.cos(kaabaLatRad);
        double x = Math.cos(userLatRad) * Math.sin(kaabaLatRad)
                 - Math.sin(userLatRad) * Math.cos(kaabaLatRad) * Math.cos(deltaLngRad);

        double qiblaRad = Math.atan2(y, x);
        double qiblaDeg = Math.toDegrees(qiblaRad);

        // Normalize angle to 0 - 360 degrees
        return (float) ((qiblaDeg + 360.0) % 360.0);
    }

    /**
     * Calculates shortest angular difference (-180° to +180°)
     * between device heading and target Qibla azimuth.
     * Positive value (+): Turn right
     * Negative value (-): Turn left
     */
    public static float calculateAngleDifference(float deviceHeading, float qiblaAzimuth) {
        float diff = qiblaAzimuth - deviceHeading;
        float normalized = (diff + 540.0f) % 360.0f - 180.0f;
        return normalized;
    }

    /**
     * Checks if device is aligned with Qibla direction within tolerance (default ±5.0°).
     */
    public static boolean isAligned(float angleDifference, float toleranceDegrees) {
        return Math.abs(angleDifference) <= toleranceDegrees;
    }

    /**
     * Calculates distance from user location to Kaaba in kilometers using Haversine formula.
     */
    public static double calculateDistanceToKaabaKm(double userLat, double userLng) {
        double earthRadiusKm = 6371.0;
        double dLat = Math.toRadians(KAABA_LATITUDE - userLat);
        double dLng = Math.toRadians(KAABA_LONGITUDE - userLng);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                 + Math.cos(Math.toRadians(userLat)) * Math.cos(Math.toRadians(KAABA_LATITUDE))
                 * Math.sin(dLng / 2) * Math.sin(dLng / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadiusKm * c;
    }

    /**
     * Gets user-friendly direction instruction text based on angle difference.
     */
    public static String getInstructionText(float angleDiff, float toleranceDegrees) {
        if (isAligned(angleDiff, toleranceDegrees)) {
            return "Arah kiblat sudah tepat!";
        } else if (angleDiff > 0) {
            return String.format(Locale.getDefault(), "Putar ke kanan %.1f°", Math.abs(angleDiff));
        } else {
            return String.format(Locale.getDefault(), "Putar ke kiri %.1f°", Math.abs(angleDiff));
        }
    }
}
