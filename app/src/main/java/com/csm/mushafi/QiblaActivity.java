package com.csm.mushafi;

import android.content.Intent;
import android.hardware.GeomagneticField;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.widget.Button;
import android.widget.TextView;

import com.csm.mushafi.prayer.PrayerPrefs;
import com.csm.mushafi.qibla.QiblaMath;
import com.csm.mushafi.quran.ArabicDigits;
import com.csm.mushafi.view.QiblaView;

/** اتجاه القبلة: بوصلة حيّة من حساس الدوران، وتصحيح الانحراف المغناطيسي. */
public class QiblaActivity extends BaseActivity implements SensorEventListener {
    private SensorManager sm;
    private Sensor rot;
    private QiblaView view;
    private TextView info;
    private double qibla = -1;
    private float declination;
    private float smoothed = Float.NaN;
    private boolean wasAligned;
    private final float[] r = new float[9];
    private final float[] o = new float[3];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_qibla);
        view = findViewById(R.id.qibla_view);
        info = findViewById(R.id.qibla_info);
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        Button pick = findViewById(R.id.qibla_pick_city);
        pick.setOnClickListener(v -> startActivity(new Intent(this, PrayerActivity.class)));
        PrayerPrefs p = new PrayerPrefs(this);
        sm = getSystemService(SensorManager.class);
        rot = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        if (p.hasLocation()) {
            qibla = QiblaMath.bearing(p.lat(), p.lon());
            declination = new GeomagneticField((float) p.lat(), (float) p.lon(), 0, System.currentTimeMillis())
                    .getDeclination();
            pick.setVisibility(android.view.View.GONE);
            view.set(0, (float) qibla, false);
            info.setText(getString(R.string.qibla_bearing_format, ArabicDigits.format((int) Math.round(qibla))));
        } else {
            info.setText(R.string.qibla_need_city);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (qibla >= 0 && rot != null) {
            sm.registerListener(this, rot, SensorManager.SENSOR_DELAY_GAME);
        } else if (qibla >= 0) {
            info.setText(getString(R.string.qibla_no_sensor, ArabicDigits.format((int) Math.round(qibla))));
        }
    }

    @Override
    protected void onPause() {
        sm.unregisterListener(this);
        super.onPause();
    }

    @Override
    public void onSensorChanged(SensorEvent e) {
        SensorManager.getRotationMatrixFromVector(r, e.values);
        SensorManager.getOrientation(r, o);
        float az = (float) Math.toDegrees(o[0]) + declination;
        az = (az + 360) % 360;
        if (Float.isNaN(smoothed)) {
            smoothed = az;
        } else {
            float d = (float) QiblaMath.delta(smoothed, az);
            smoothed = (smoothed + d * 0.15f + 360) % 360;
        }
        double diff = QiblaMath.delta(smoothed, (float) qibla);
        boolean aligned = Math.abs(diff) <= 3;
        view.set(smoothed, (float) qibla, aligned);
        if (aligned && !wasAligned && new ReadingPrefs(this).haptics()) {
            Vibrator v = getSystemService(Vibrator.class);
            if (v != null && v.hasVibrator()) {
                v.vibrate(VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE));
            }
        }
        wasAligned = aligned;
        info.setText(aligned ? getString(R.string.qibla_aligned)
                : getString(R.string.qibla_turn_format, ArabicDigits.format((int) Math.round(Math.abs(diff))),
                diff > 0 ? getString(R.string.qibla_right) : getString(R.string.qibla_left)));
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }
}
