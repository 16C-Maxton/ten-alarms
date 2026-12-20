package com.example.alarms;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.AlarmClock;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Calendar;

public class MainActivity extends Activity {
    private static final long STEP = 400L;
    private final Handler h = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        int hrs = hoursFromIntent();
        if (hrs > 0) {
            showText("Setting alarms...");
            startFromHours(hrs);
        } else {
            buildMenu();
        }
    }

    private int hoursFromIntent() {
        Bundle e = getIntent().getExtras();
        if (e == null || !e.containsKey("hours")) return 0;
        try {
            return Integer.parseInt(String.valueOf(e.get("hours")));
        } catch (Exception x) {
            return 0;
        }
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private LinearLayout root() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        l.setPadding(dp(24), dp(32), dp(24), dp(32));
        return l;
    }

    private void showText(String s) {
        LinearLayout l = root();
        l.setGravity(Gravity.CENTER);
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(20);
        t.setGravity(Gravity.CENTER);
        l.addView(t);
        setContentView(l);
    }

    private TextView heading(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(20);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(16), 0, dp(8));
        return t;
    }

    private void addButton(LinearLayout l, String text, View.OnClickListener c) {
        Button bt = new Button(this);
        bt.setText(text);
        bt.setOnClickListener(c);
        l.addView(bt, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    private void buildMenu() {
        LinearLayout l = root();
        l.addView(heading("Start after:"));
        int[] hoursOpts = {6, 7, 8};
        for (final int hr : hoursOpts) {
            addButton(l, hr + " hours  (" + hr + "h to " + (hr + 1) + "h 30m)", new View.OnClickListener() {
                public void onClick(View v) {
                    showText("Setting alarms...");
                    startFromHours(hr);
                }
            });
        }
        l.addView(heading("Start at:"));
        int[] clockOpts = {4, 5, 6, 7, 8};
        for (final int hr : clockOpts) {
            addButton(l, hr + " AM  (" + hr + ":00 to " + (hr + 1) + ":30)", new View.OnClickListener() {
                public void onClick(View v) {
                    showText("Setting alarms...");
                    startFromClock(hr);
                }
            });
        }
        ScrollView sv = new ScrollView(this);
        sv.addView(l);
        setContentView(sv);
    }

    private void startFromHours(int hrs) {
        run(System.currentTimeMillis() + hrs * 3600000L);
    }

    private void startFromClock(int hour) {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        if (c.getTimeInMillis() <= System.currentTimeMillis()) {
            c.add(Calendar.DAY_OF_YEAR, 1);
        }
        run(c.getTimeInMillis());
    }

    private void run(final long base) {
        long t = 0;
        for (int i = 0; i < 10; i++) {
            final int n = i;
            h.postDelayed(new Runnable() {
                public void run() {
                    Calendar c = Calendar.getInstance();
                    c.setTimeInMillis(base + n * 600000L);
                    Intent in = new Intent(AlarmClock.ACTION_SET_ALARM)
                        .putExtra(AlarmClock.EXTRA_HOUR, c.get(Calendar.HOUR_OF_DAY))
                        .putExtra(AlarmClock.EXTRA_MINUTES, c.get(Calendar.MINUTE))
                        .putExtra(AlarmClock.EXTRA_MESSAGE, "TenAlarm " + (n + 1))
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, true);
                    try { startActivity(in); } catch (Exception e) {
                        Toast.makeText(MainActivity.this, "Could not set alarm", Toast.LENGTH_SHORT).show();
                    }
                }
            }, t);
            t += STEP;
        }
        h.postDelayed(new Runnable() {
            public void run() {
                Toast.makeText(MainActivity.this, "10 alarms set", Toast.LENGTH_SHORT).show();
                finish();
            }
        }, t + 500L);
    }
}
