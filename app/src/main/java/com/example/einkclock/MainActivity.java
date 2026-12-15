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
import android.os.Looper;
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
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final SimpleDateFormat hourFormat = new SimpleDateFormat("HH", Locale.getDefault());
    private final SimpleDateFormat minuteFormat = new SimpleDateFormat("mm", Locale.getDefault());
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy/MM/dd EEEE", Locale.TRADITIONAL_CHINESE);

    private String lastHour = "";
    private String lastMinute = "";
    private String lastDate = "";
    private int lastBatteryPct = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_main);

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
        updateClock(true);

        clockAndBatteryReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (Intent.ACTION_TIME_TICK.equals(action)
                        || Intent.ACTION_TIME_CHANGED.equals(action)
                        || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
                    updateClock(false);
                } else if (Intent.ACTION_BATTERY_CHANGED.equals(action)) {
                    int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                    int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
                    if (level >= 0 && scale > 0) {
                        int pct = (int) ((level / (float) scale) * 100);
                        if (pct != lastBatteryPct) {
                            lastBatteryPct = pct;
                            batteryText.setText("電量 " + pct + "%");
                        }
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
        updateClock(true);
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
        handler.removeCallbacksAndMessages(null);
        if (clockAndBatteryReceiver != null) {
            unregisterReceiver(clockAndBatteryReceiver);
        }
    }

    private void updateClock(boolean force) {
        Date now = new Date();
        String h = hourFormat.format(now);
        String m = minuteFormat.format(now);
        String d = dateFormat.format(now);

        if (force || !h.equals(lastHour)) {
            lastHour = h;
            hourText.setText(h);
        }
        if (force || !m.equals(lastMinute)) {
            lastMinute = m;
            minuteText.setText(m);
        }
        if (force || !d.equals(lastDate)) {
            lastDate = d;
            dateText.setText(d);
        }
    }

    private void triggerFullRefresh() {
        updateClock(true);
        if (refreshOverlay != null) {
            refreshOverlay.setVisibility(View.VISIBLE);
            handler.removeCallbacksAndMessages(null);
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    refreshOverlay.setVisibility(View.GONE);
                }
            }, 350);
        }
    }
}
