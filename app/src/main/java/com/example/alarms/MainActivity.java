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
            start(hrs);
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
        l.setGravity(Gravity.CENTER);
        l.setPadding(dp(24), dp(24), dp(24), dp(24));
        return l;
    }

    private void showText(String s) {
        LinearLayout l = root();
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(20);
        t.setGravity(Gravity.CENTER);
        l.addView(t);
        setContentView(l);
    }

    private void buildMenu() {
        LinearLayout l = root();
        TextView t = new TextView(this);
        t.setText("Set 10 alarms starting after:");
        t.setTextSize(20);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, 0, 0, dp(16));
        l.addView(t);
        int[] opts = {6, 7, 8};
        for (final int hr : opts) {
            Button bt = new Button(this);
            bt.setText(hr + " hours  (" + hr + "h to " + hr + "h 30m)");
            bt.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    showText("Setting alarms...");
                    start(hr);
                }
            });
            l.addView(bt, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
        setContentView(l);
    }

    private void start(final int hrs) {
        final long base = System.currentTimeMillis();
        long t = 0;
        for (int i = 0; i < 10; i++) {
            final int n = i;
            h.postDelayed(new Runnable() {
                public void run() {
                    Calendar c = Calendar.getInstance();
                    c.setTimeInMillis(base + (hrs * 60L + n * 10L) * 60000L);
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
