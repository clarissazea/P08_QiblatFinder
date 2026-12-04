package com.clara.p08_qiblat_finder;

import android.location.Location;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Locale;

public class QiblaActivity extends AppCompatActivity implements CompassManager.CompassListener {

    private CustomCompassView compassView;

    private LinearLayout cardInstruction;
    private ImageView ivInstructionIcon;
    private TextView tvInstructionText;

    private TextView tvReadoutQibla;
    private TextView tvReadoutHeading;
    private TextView tvReadoutDiff;

    private LinearLayout panelSimulationMode;
    private TextView tvSimulationDegreeValue;
    private SeekBar sbSimulationDegree;
    private Button btnSim0;
    private Button btnSimQibla;
    private Button btnSim180;
    private Button btnSim270;

    private ImageButton btnBack;
    private ImageButton btnRefresh;
    private Button btnRefreshLocationAction;
    private Button btnBackHomeAction;

    private CompassManager compassManager;

    private double userLat = LocationHelper.DEFAULT_LATITUDE;
    private double userLng = LocationHelper.DEFAULT_LONGITUDE;
    private String locationName = LocationHelper.DEFAULT_CITY_NAME;
    private float qiblaAzimuth = 295.2f;

    private float currentHeading = 0f;
    private boolean isSimulationActive = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_qibla);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.qiblaScroll), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        extractIntentData();
        initViews();
        setupCompassManager();
        setupSimulationControls();
        setupButtons();

        updateUI(currentHeading);
    }

    private void extractIntentData() {
        if (getIntent() != null) {
            userLat = getIntent().getDoubleExtra("user_lat", LocationHelper.DEFAULT_LATITUDE);
            userLng = getIntent().getDoubleExtra("user_lng", LocationHelper.DEFAULT_LONGITUDE);
            locationName = getIntent().getStringExtra("location_name");
            if (locationName == null) locationName = LocationHelper.DEFAULT_CITY_NAME;
            qiblaAzimuth = getIntent().getFloatExtra("qibla_azimuth", 0f);
        }

        if (qiblaAzimuth == 0f) {
            qiblaAzimuth = QiblaCalculator.calculateQiblaAzimuth(userLat, userLng);
        }
    }

    private void initViews() {
        compassView = findViewById(R.id.compassView);

        cardInstruction = findViewById(R.id.cardInstruction);
        ivInstructionIcon = findViewById(R.id.ivInstructionIcon);
        tvInstructionText = findViewById(R.id.tvInstructionText);

        tvReadoutQibla = findViewById(R.id.tvReadoutQibla);
        tvReadoutHeading = findViewById(R.id.tvReadoutHeading);
        tvReadoutDiff = findViewById(R.id.tvReadoutDiff);

        panelSimulationMode = findViewById(R.id.panelSimulationMode);
        tvSimulationDegreeValue = findViewById(R.id.tvSimulationDegreeValue);
        sbSimulationDegree = findViewById(R.id.sbSimulationDegree);
        btnSim0 = findViewById(R.id.btnSim0);
        btnSimQibla = findViewById(R.id.btnSimQibla);
        btnSim180 = findViewById(R.id.btnSim180);
        btnSim270 = findViewById(R.id.btnSim270);

        btnBack = findViewById(R.id.btnBack);
        btnRefresh = findViewById(R.id.btnRefresh);
        btnRefreshLocationAction = findViewById(R.id.btnRefreshLocationAction);
        btnBackHomeAction = findViewById(R.id.btnBackHomeAction);

        compassView.setQiblaAzimuth(qiblaAzimuth);
    }

    private void setupCompassManager() {
        compassManager = new CompassManager(this);
        compassManager.setCompassListener(this);

        boolean sensorAvailable = compassManager.isCompassSensorAvailable();
        if (!sensorAvailable) {
            isSimulationActive = true;
            panelSimulationMode.setVisibility(View.VISIBLE);
            compassView.setSimulationMode(true);
            currentHeading = sbSimulationDegree.getProgress();
        } else {
            isSimulationActive = false;
            panelSimulationMode.setVisibility(View.GONE);
            compassView.setSimulationMode(false);
        }
    }

    private void setupSimulationControls() {
        btnSimQibla.setText(String.format(Locale.getDefault(), "Kiblat (%.0f°)", qiblaAzimuth));

        sbSimulationDegree.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (isSimulationActive) {
                    currentHeading = progress;
                    tvSimulationDegreeValue.setText(String.format(Locale.getDefault(), "Sudut Simulasi HP: %d°", progress));
                    updateUI(currentHeading);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        btnSim0.setOnClickListener(v -> setSimulationDegree(0));
        btnSimQibla.setOnClickListener(v -> setSimulationDegree(Math.round(qiblaAzimuth)));
        btnSim180.setOnClickListener(v -> setSimulationDegree(180));
        btnSim270.setOnClickListener(v -> setSimulationDegree(270));
    }

    private void setSimulationDegree(int degree) {
        sbSimulationDegree.setProgress(degree);
        currentHeading = degree;
        tvSimulationDegreeValue.setText(String.format(Locale.getDefault(), "Sudut Simulasi HP: %d°", degree));
        updateUI(currentHeading);
    }

    private void setupButtons() {
        btnBack.setOnClickListener(v -> finish());
        btnBackHomeAction.setOnClickListener(v -> finish());

        View.OnClickListener refreshListener = v -> {
            Toast.makeText(this, "Memperbarui lokasi & azimuth...", Toast.LENGTH_SHORT).show();
            LocationHelper.getCurrentLocation(this, new LocationHelper.LocationCallback() {
                @Override
                public void onLocationRetrieved(Location location, String locName, boolean isDefault) {
                    userLat = location.getLatitude();
                    userLng = location.getLongitude();
                    locationName = locName;
                    qiblaAzimuth = QiblaCalculator.calculateQiblaAzimuth(userLat, userLng);

                    compassView.setQiblaAzimuth(qiblaAzimuth);
                    btnSimQibla.setText(String.format(Locale.getDefault(), "Kiblat (%.0f°)", qiblaAzimuth));
                    updateUI(currentHeading);
                    Toast.makeText(QiblaActivity.this, "Lokasi diperbarui: " + locName, Toast.LENGTH_SHORT).show();
                }

                @Override
                public void onError(String errorMessage) {
                    Toast.makeText(QiblaActivity.this, errorMessage, Toast.LENGTH_SHORT).show();
                }
            });
        };

        btnRefresh.setOnClickListener(refreshListener);
        btnRefreshLocationAction.setOnClickListener(refreshListener);
    }

    @Override
    public void onHeadingChanged(float headingDegrees) {
        if (!isSimulationActive) {
            runOnUiThread(() -> {
                currentHeading = headingDegrees;
                updateUI(currentHeading);
            });
        }
    }

    @Override
    public void onAccuracyChanged(int accuracy) {}

    private void updateUI(float heading) {
        compassView.setHeading(heading);

        float angleDiff = QiblaCalculator.calculateAngleDifference(heading, qiblaAzimuth);
        boolean aligned = QiblaCalculator.isAligned(angleDiff, 5.0f);

        tvReadoutQibla.setText(String.format(Locale.getDefault(), "%.1f°", qiblaAzimuth));
        tvReadoutHeading.setText(String.format(Locale.getDefault(), "%.1f°", heading));
        tvReadoutDiff.setText(String.format(Locale.getDefault(), "%.1f°", Math.abs(angleDiff)));

        if (aligned) {
            tvInstructionText.setText(R.string.qibla_aligned);
            tvInstructionText.setTextColor(getColor(R.color.neon_green));
            ivInstructionIcon.setImageResource(R.drawable.ic_check_circle);
            cardInstruction.setBackgroundResource(R.drawable.bg_glass_card_aligned);
        } else if (angleDiff > 0) {
            tvInstructionText.setText(getString(R.string.qibla_turn_right, Math.abs(angleDiff)));
            tvInstructionText.setTextColor(getColor(R.color.accent_amber));
            ivInstructionIcon.setImageResource(R.drawable.ic_arrow_right);
            cardInstruction.setBackgroundResource(R.drawable.bg_glass_card);
        } else {
            tvInstructionText.setText(getString(R.string.qibla_turn_left, Math.abs(angleDiff)));
            tvInstructionText.setTextColor(getColor(R.color.accent_amber));
            ivInstructionIcon.setImageResource(R.drawable.ic_arrow_left);
            cardInstruction.setBackgroundResource(R.drawable.bg_glass_card);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isSimulationActive && compassManager != null) {
            compassManager.start();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (compassManager != null) {
            compassManager.stop();
        }
    }
}
