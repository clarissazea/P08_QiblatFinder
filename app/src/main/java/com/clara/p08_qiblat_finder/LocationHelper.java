package com.clara.p08_qiblat_finder;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.Locale;

/**
 * Handles location permissions, GPS status, location fetching, and preset city fallbacks.
 */
public class LocationHelper {

    public static final int LOCATION_PERMISSION_REQUEST_CODE = 1001;

    // Default Fallback Coordinates: Jakarta, Indonesia
    public static final double DEFAULT_LATITUDE = -6.2088;
    public static final double DEFAULT_LONGITUDE = 106.8456;
    public static final String DEFAULT_CITY_NAME = "Jakarta, Indonesia (Default)";

    public interface LocationCallback {
        void onLocationRetrieved(Location location, String locationName, boolean isDefault);
        void onError(String errorMessage);
    }

    public static class CityPreset {
        public final String name;
        public final double latitude;
        public final double longitude;

        public CityPreset(String name, double latitude, double longitude) {
            this.name = name;
            this.latitude = latitude;
            this.longitude = longitude;
        }

        @NonNull
        @Override
        public String toString() {
            return name;
        }
    }

    public static final CityPreset[] PRESET_CITIES = new CityPreset[]{
            new CityPreset("Jakarta (-6.21, 106.85)", -6.2088, 106.8456),
            new CityPreset("Surabaya (-7.25, 112.75)", -7.2575, 112.7521),
            new CityPreset("Bandung (-6.91, 107.61)", -6.9175, 107.6191),
            new CityPreset("Medan (3.59, 98.67)", 3.5952, 98.6722),
            new CityPreset("Banda Aceh (5.55, 95.32)", 5.5483, 95.3238),
            new CityPreset("Makassar (-5.15, 119.43)", -5.1477, 119.4327),
            new CityPreset("Kuala Lumpur (3.14, 101.69)", 3.1390, 101.6869),
            new CityPreset("Tokyo (35.68, 139.65)", 35.6762, 139.6503),
            new CityPreset("London (51.51, -0.13)", 51.5074, -0.1278),
            new CityPreset("New York (40.71, -74.01)", 40.7128, -74.0060)
    };

    public static boolean hasLocationPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
               ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    public static void requestLocationPermission(Activity activity) {
        ActivityCompat.requestPermissions(activity,
                new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                LOCATION_PERMISSION_REQUEST_CODE);
    }

    public static boolean isGpsEnabled(Context context) {
        LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return false;
        return lm.isProviderEnabled(LocationManager.GPS_PROVIDER) || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
    }

    public static Location createLocation(double lat, double lng) {
        Location location = new Location("manual");
        location.setLatitude(lat);
        location.setLongitude(lng);
        location.setTime(System.currentTimeMillis());
        return location;
    }

    @SuppressLint("MissingPermission")
    public static void getCurrentLocation(Context context, LocationCallback callback) {
        if (!hasLocationPermission(context)) {
            Location defaultLoc = createLocation(DEFAULT_LATITUDE, DEFAULT_LONGITUDE);
            callback.onLocationRetrieved(defaultLoc, DEFAULT_CITY_NAME, true);
            return;
        }

        LocationManager locationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (locationManager == null) {
            Location defaultLoc = createLocation(DEFAULT_LATITUDE, DEFAULT_LONGITUDE);
            callback.onLocationRetrieved(defaultLoc, DEFAULT_CITY_NAME, true);
            return;
        }

        try {
            Location lastKnownGps = null;
            Location lastKnownNet = null;

            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lastKnownGps = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lastKnownNet = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            }

            Location bestLocation = lastKnownGps;
            if (bestLocation == null || (lastKnownNet != null && lastKnownNet.getTime() > bestLocation.getTime())) {
                bestLocation = lastKnownNet;
            }

            if (bestLocation != null) {
                String locName = String.format(Locale.getDefault(), "Lat: %.4f, Lng: %.4f", bestLocation.getLatitude(), bestLocation.getLongitude());
                callback.onLocationRetrieved(bestLocation, locName, false);
            } else {
                LocationListener locationListener = new LocationListener() {
                    @Override
                    public void onLocationChanged(@NonNull Location location) {
                        try {
                            locationManager.removeUpdates(this);
                        } catch (Exception ignored) {}
                        String locName = String.format(Locale.getDefault(), "Lat: %.4f, Lng: %.4f", location.getLatitude(), location.getLongitude());
                        callback.onLocationRetrieved(location, locName, false);
                    }

                    @Override
                    public void onProviderEnabled(@NonNull String provider) {}
                    @Override
                    public void onProviderDisabled(@NonNull String provider) {}
                };

                if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0, locationListener, Looper.getMainLooper());
                } else if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0, 0, locationListener, Looper.getMainLooper());
                } else {
                    Location defaultLoc = createLocation(DEFAULT_LATITUDE, DEFAULT_LONGITUDE);
                    callback.onLocationRetrieved(defaultLoc, DEFAULT_CITY_NAME + " (GPS Nonaktif)", true);
                    return;
                }

                // Fallback timeout after 3 seconds
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    try {
                        locationManager.removeUpdates(locationListener);
                    } catch (Exception ignored) {}
                    Location defaultLoc = createLocation(DEFAULT_LATITUDE, DEFAULT_LONGITUDE);
                    callback.onLocationRetrieved(defaultLoc, DEFAULT_CITY_NAME + " (Default)", true);
                }, 3000);
            }
        } catch (SecurityException e) {
            Location defaultLoc = createLocation(DEFAULT_LATITUDE, DEFAULT_LONGITUDE);
            callback.onLocationRetrieved(defaultLoc, DEFAULT_CITY_NAME, true);
        } catch (Exception e) {
            callback.onError("Gagal mengambil lokasi: " + e.getMessage());
        }
    }
}
