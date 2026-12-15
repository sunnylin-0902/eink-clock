package com.example.einkclock;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.PowerManager;
import android.util.TypedValue;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private TextView timeText;
    private TextView dateText;
    private TextView batteryText;
    private View refreshOverlay;
    private BroadcastReceiver clockAndBatteryReceiver;
    private PowerManager.WakeLock wakeLock;
    private Handler handler = new Handler();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_main);

        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        if (pm != null) {
            wakeLock = pm.newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ON_AFTER_RELEASE, "EInkClock:KeepAwake");
        }

        timeText = (TextView) findViewById(R.id.timeText);
        dateText = (TextView) findViewById(R.id.dateText);
        batteryText = (TextView) findViewById(R.id.batteryText);
        refreshOverlay = findViewById(R.id.refreshOverlay);

        TextView closeBtn = (TextView) findViewById(R.id.closeBtn);
        closeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        TextView rotateBtn = (TextView) findViewById(R.id.rotateBtn);
        rotateBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int currentOrientation = getResources().getConfiguration().orientation;
                if (currentOrientation == Configuration.ORIENTATION_PORTRAIT) {
                    setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
                } else {
                    setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
                }
            }
        });

        TextView refreshBtn = (TextView) findViewById(R.id.refreshBtn);
        refreshBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                triggerFullRefresh();
            }
        });

        applyOrientationLayout();
        updateClock();

        clockAndBatteryReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (Intent.ACTION_TIME_TICK.equals(action)
                        || Intent.ACTION_TIME_CHANGED.equals(action)
                        || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
                    updateClock();
                } else if (Intent.ACTION_BATTERY_CHANGED.equals(action)) {
                    int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                    int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
                    if (level >= 0 && scale > 0) {
                        int pct = (int) ((level / (float) scale) * 100);
                        batteryText.setText("電量 " + pct + "%");
                    }
                }
            }
        };
    }

    private void applyOrientationLayout() {
        int orientation = getResources().getConfiguration().orientation;
        if (orientation == Configuration.ORIENTATION_PORTRAIT) {
            timeText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 150);
            dateText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 36);
            if (batteryText != null) {
                batteryText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
            }
        } else {
            timeText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 200);
            dateText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 40);
            if (batteryText != null) {
                batteryText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (wakeLock != null && !wakeLock.isHeld()) {
            wakeLock.acquire();
        }
        updateClock();
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_TIME_TICK);
        filter.addAction(Intent.ACTION_TIME_CHANGED);
        filter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        filter.addAction(Intent.ACTION_BATTERY_CHANGED);
        registerReceiver(clockAndBatteryReceiver, filter);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
        }
        if (clockAndBatteryReceiver != null) {
            unregisterReceiver(clockAndBatteryReceiver);
        }
    }

    private void updateClock() {
        Date now = new Date();
        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy/MM/dd EEEE", Locale.TRADITIONAL_CHINESE);

        timeText.setText(timeFormat.format(now));
        dateText.setText(dateFormat.format(now));
    }

    private void triggerFullRefresh() {
        updateClock();
        if (refreshOverlay != null) {
            refreshOverlay.setVisibility(View.VISIBLE);
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    refreshOverlay.setVisibility(View.GONE);
                }
            }, 350);
        }
    }
}
