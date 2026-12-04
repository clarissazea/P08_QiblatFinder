package com.clara.p08_qiblat_finder;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private TextView tvLocationName;
    private TextView tvLocationCoords;
    private Spinner spinnerCityPreset;

    private TextView tvQiblaAzimuthValue;
    private TextView tvDistanceKaaba;

    private TextView tvSensorStatusDesc;
    private TextView tvSensorBadge;
    private ImageView ivSensorIcon;

    private Button btnFindQibla;

    private CompassManager compassManager;

    private double currentLat = LocationHelper.DEFAULT_LATITUDE;
    private double currentLng = LocationHelper.DEFAULT_LONGITUDE;
    private String currentLocationName = LocationHelper.DEFAULT_CITY_NAME;
    private float currentQiblaAzimuth = 295.2f;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.mainScroll), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initViews();
        checkSensorStatus();
        setupCitySpinner();

        // Check and fetch location
        if (!LocationHelper.hasLocationPermission(this)) {
            LocationHelper.requestLocationPermission(this);
        } else {
            fetchUserLocation();
        }

        btnFindQibla.setOnClickListener(v -> openQiblaCompassActivity());
    }

    private void initViews() {
        tvLocationName = findViewById(R.id.tvLocationName);
        tvLocationCoords = findViewById(R.id.tvLocationCoords);
        spinnerCityPreset = findViewById(R.id.spinnerCityPreset);

        tvQiblaAzimuthValue = findViewById(R.id.tvQiblaAzimuthValue);
        tvDistanceKaaba = findViewById(R.id.tvDistanceKaaba);

        tvSensorStatusDesc = findViewById(R.id.tvSensorStatusDesc);
        tvSensorBadge = findViewById(R.id.tvSensorBadge);
        ivSensorIcon = findViewById(R.id.ivSensorIcon);

        btnFindQibla = findViewById(R.id.btnFindQibla);

        compassManager = new CompassManager(this);
    }

    private void checkSensorStatus() {
        boolean available = compassManager.isCompassSensorAvailable();
        if (available) {
            tvSensorStatusDesc.setText(R.string.sensor_available_desc);
            tvSensorBadge.setText(R.string.sensor_badge_available);
            tvSensorBadge.setBackgroundResource(R.drawable.bg_status_badge_green);
            tvSensorBadge.setTextColor(getColor(R.color.neon_green));
            ivSensorIcon.setImageResource(R.drawable.ic_check_circle);
        } else {
            tvSensorStatusDesc.setText(R.string.sensor_unavailable_desc);
            tvSensorBadge.setText(R.string.sensor_badge_simulation);
            tvSensorBadge.setBackgroundResource(R.drawable.bg_status_badge_yellow);
            tvSensorBadge.setTextColor(getColor(R.color.accent_amber));
            ivSensorIcon.setImageResource(R.drawable.ic_warning);
        }
    }

    private void setupCitySpinner() {
        List<String> cityList = new ArrayList<>();
        cityList.add("📍 Gunakan GPS Realtime");
        for (LocationHelper.CityPreset city : LocationHelper.PRESET_CITIES) {
            cityList.add(city.name);
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, cityList);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCityPreset.setAdapter(adapter);

        spinnerCityPreset.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position == 0) {
                    fetchUserLocation();
                } else {
                    LocationHelper.CityPreset city = LocationHelper.PRESET_CITIES[position - 1];
                    updateLocation(city.latitude, city.longitude, city.name);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void fetchUserLocation() {
        LocationHelper.getCurrentLocation(this, new LocationHelper.LocationCallback() {
            @Override
            public void onLocationRetrieved(Location location, String locationName, boolean isDefault) {
                updateLocation(location.getLatitude(), location.getLongitude(), locationName);
            }

            @Override
            public void onError(String errorMessage) {
                Toast.makeText(MainActivity.this, errorMessage, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateLocation(double lat, double lng, String name) {
        this.currentLat = lat;
        this.currentLng = lng;
        this.currentLocationName = name;

        tvLocationName.setText(name);
        tvLocationCoords.setText(String.format(Locale.getDefault(), "Lat: %.4f, Lng: %.4f", lat, lng));

        // Calculate Qibla Azimuth & Distance
        currentQiblaAzimuth = QiblaCalculator.calculateQiblaAzimuth(lat, lng);
        double distanceKm = QiblaCalculator.calculateDistanceToKaabaKm(lat, lng);

        tvQiblaAzimuthValue.setText(String.format(Locale.getDefault(), "%.1f°", currentQiblaAzimuth));
        tvDistanceKaaba.setText(String.format(Locale.getDefault(), "Jarak ke Ka'bah: %,.0f km", distanceKm));
    }

    private void openQiblaCompassActivity() {
        Intent intent = new Intent(this, QiblaActivity.class);
        intent.putExtra("user_lat", currentLat);
        intent.putExtra("user_lng", currentLng);
        intent.putExtra("location_name", currentLocationName);
        intent.putExtra("qibla_azimuth", currentQiblaAzimuth);
        startActivity(intent);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LocationHelper.LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                fetchUserLocation();
            } else {
                Toast.makeText(this, "Izin lokasi ditolak, menggunakan lokasi default Jakarta", Toast.LENGTH_LONG).show();
            }
        }
    }
}
