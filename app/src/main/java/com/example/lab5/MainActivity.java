package com.example.lab5;

import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Locale;

public class MainActivity extends AppCompatActivity implements SensorEventListener {

    private static final float FILTER_ALPHA = 0.16f;
    private static final float NEAR_LEVEL_LIMIT = 1.5f;
    private static final float WARNING_LIMIT = 8.0f;

    private SensorManager sensorManager;
    private Sensor accelerometer;

    private BubbleLevelView levelView;
    private TextView tvStatus;
    private TextView tvPitch;
    private TextView tvRoll;
    private TextView tvAnalytics;
    private TextView tvRawValues;

    private final float[] filteredValues = new float[3];
    private boolean hasFilteredValues = false;

    private float calibrationPitch = 0f;
    private float calibrationRoll = 0f;
    private float currentPitch = 0f;
    private float currentRoll = 0f;
    private float currentAngle = 0f;
    private float maxAngle = 0f;
    private long lastTimestampNs = 0L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        levelView = findViewById(R.id.levelView);
        tvStatus = findViewById(R.id.tvStatus);
        tvPitch = findViewById(R.id.tvPitch);
        tvRoll = findViewById(R.id.tvRoll);
        tvAnalytics = findViewById(R.id.tvAnalytics);
        tvRawValues = findViewById(R.id.tvRawValues);
        Button btnCalibrate = findViewById(R.id.btnCalibrate);
        Button btnResetMax = findViewById(R.id.btnResetMax);

        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        }

        if (accelerometer == null) {
            tvStatus.setText(R.string.sensor_unavailable);
            tvStatus.setTextColor(Color.parseColor("#B71C1C"));
            tvStatus.setBackgroundColor(Color.parseColor("#FFEBEE"));
        }

        btnCalibrate.setOnClickListener(v -> {
            calibrationPitch = currentPitch + calibrationPitch;
            calibrationRoll = currentRoll + calibrationRoll;
            maxAngle = 0f;
            Toast.makeText(this, "Поточне положення прийнято за 0°", Toast.LENGTH_SHORT).show();
        });

        btnResetMax.setOnClickListener(v -> {
            maxAngle = currentAngle;
            updateAnalytics();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sensorManager != null && accelerometer != null) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) {
            return;
        }

        applyLowPassFilter(event.values);

        float x = filteredValues[0];
        float y = filteredValues[1];
        float z = filteredValues[2];

        float rawPitch = (float) Math.toDegrees(Math.atan2(y, Math.sqrt(x * x + z * z)));
        float rawRoll = (float) Math.toDegrees(Math.atan2(x, Math.sqrt(y * y + z * z)));

        currentPitch = rawPitch - calibrationPitch;
        currentRoll = rawRoll - calibrationRoll;
        currentAngle = (float) Math.hypot(currentPitch, currentRoll);
        maxAngle = Math.max(maxAngle, currentAngle);
        lastTimestampNs = event.timestamp;

        updateUi(x, y, z);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        if (sensor != null && sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            levelView.setAccuracy(accuracy);
        }
    }

    private void applyLowPassFilter(float[] values) {
        if (!hasFilteredValues) {
            filteredValues[0] = values[0];
            filteredValues[1] = values[1];
            filteredValues[2] = values[2];
            hasFilteredValues = true;
            return;
        }

        filteredValues[0] += FILTER_ALPHA * (values[0] - filteredValues[0]);
        filteredValues[1] += FILTER_ALPHA * (values[1] - filteredValues[1]);
        filteredValues[2] += FILTER_ALPHA * (values[2] - filteredValues[2]);
    }

    private void updateUi(float x, float y, float z) {
        String status = getStatusText();
        int statusTextColor = getStatusTextColor();
        int statusBackgroundColor = getStatusBackgroundColor();

        tvStatus.setText(status);
        tvStatus.setTextColor(statusTextColor);
        tvStatus.setBackgroundColor(statusBackgroundColor);

        tvPitch.setText(String.format(Locale.US, "Нахил X\n%.1f°", currentPitch));
        tvRoll.setText(String.format(Locale.US, "Нахил Y\n%.1f°", currentRoll));
        tvRawValues.setText(String.format(
                Locale.US,
                "Дані акселерометра після фільтрації:\nX: %.2f м/с²\nY: %.2f м/с²\nZ: %.2f м/с²",
                x,
                y,
                z
        ));

        updateAnalytics();
        levelView.setLevel(currentPitch, currentRoll, currentAngle, statusTextColor);
    }

    private void updateAnalytics() {
        String quality = currentAngle <= NEAR_LEVEL_LIMIT
                ? "поверхня майже рівна"
                : currentAngle <= WARNING_LIMIT ? "потрібне невелике вирівнювання" : "значний нахил";

        tvAnalytics.setText(String.format(
                Locale.US,
                "Обробка даних:\nСумарний кут нахилу: %.1f°\nМаксимальний кут за сеанс: %.1f°\nСтан: %s\nФільтр: low-pass, alpha = %.2f\nЧас останнього вимірювання: %.3f c",
                currentAngle,
                maxAngle,
                quality,
                FILTER_ALPHA,
                lastTimestampNs / 1_000_000_000.0
        ));
    }

    private String getStatusText() {
        if (currentAngle <= NEAR_LEVEL_LIMIT) {
            return "Рівно: " + String.format(Locale.US, "%.1f°", currentAngle);
        }
        if (currentAngle <= WARNING_LIMIT) {
            return "Невеликий нахил: " + String.format(Locale.US, "%.1f°", currentAngle);
        }
        return "Сильний нахил: " + String.format(Locale.US, "%.1f°", currentAngle);
    }

    private int getStatusTextColor() {
        if (currentAngle <= NEAR_LEVEL_LIMIT) {
            return Color.parseColor("#1B5E20");
        }
        if (currentAngle <= WARNING_LIMIT) {
            return Color.parseColor("#8A5A00");
        }
        return Color.parseColor("#B71C1C");
    }

    private int getStatusBackgroundColor() {
        if (currentAngle <= NEAR_LEVEL_LIMIT) {
            return Color.parseColor("#E8F5E9");
        }
        if (currentAngle <= WARNING_LIMIT) {
            return Color.parseColor("#FFF8E1");
        }
        return Color.parseColor("#FFEBEE");
    }
}
