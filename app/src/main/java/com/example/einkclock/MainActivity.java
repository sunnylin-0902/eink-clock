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
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private LinearLayout timeContainer;
    private TextView hourText;
    private TextView colonText;
    private TextView minuteText;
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

        timeContainer = (LinearLayout) findViewById(R.id.timeContainer);
        hourText = (TextView) findViewById(R.id.hourText);
        colonText = (TextView) findViewById(R.id.colonText);
        minuteText = (TextView) findViewById(R.id.minuteText);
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
        ViewGroup.LayoutParams hParams = hourText.getLayoutParams();
        ViewGroup.LayoutParams mParams = minuteText.getLayoutParams();

        if (dateText != null) {
            dateText.setVisibility(View.VISIBLE);
        }

        if (orientation == Configuration.ORIENTATION_PORTRAIT) {
            // 縱向：上下擺，無兩點，字體更大
            if (timeContainer != null) {
                timeContainer.setOrientation(LinearLayout.VERTICAL);
            }
            if (colonText != null) {
                colonText.setVisibility(View.GONE);
            }
            if (hParams instanceof ViewGroup.MarginLayoutParams) {
                ((ViewGroup.MarginLayoutParams) hParams).setMargins(0, 0, 0, 0);
                hourText.setLayoutParams(hParams);
            }
            if (mParams instanceof ViewGroup.MarginLayoutParams) {
                ((ViewGroup.MarginLayoutParams) mParams).setMargins(0, 4, 0, 0);
                minuteText.setLayoutParams(mParams);
            }
            hourText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 230);
            minuteText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 230);
            dateText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 36);
            if (batteryText != null) {
                batteryText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
            }
        } else {
            // 橫向：左右擺，HH:mm 格式，字體放大
            if (timeContainer != null) {
                timeContainer.setOrientation(LinearLayout.HORIZONTAL);
            }
            if (colonText != null) {
                colonText.setVisibility(View.VISIBLE);
                colonText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 220);
            }
            if (hParams instanceof ViewGroup.MarginLayoutParams) {
                ((ViewGroup.MarginLayoutParams) hParams).setMargins(0, 0, 6, 0);
                hourText.setLayoutParams(hParams);
            }
            if (mParams instanceof ViewGroup.MarginLayoutParams) {
                ((ViewGroup.MarginLayoutParams) mParams).setMargins(6, 0, 0, 0);
                minuteText.setLayoutParams(mParams);
            }
            hourText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 220);
            minuteText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 220);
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
        SimpleDateFormat hourFormat = new SimpleDateFormat("HH", Locale.getDefault());
        SimpleDateFormat minuteFormat = new SimpleDateFormat("mm", Locale.getDefault());
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy/MM/dd EEEE", Locale.TRADITIONAL_CHINESE);

        hourText.setText(hourFormat.format(now));
        minuteText.setText(minuteFormat.format(now));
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
