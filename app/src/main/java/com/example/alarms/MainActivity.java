package com.example.alarms;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.AlarmClock;
import android.widget.Toast;
import java.util.Calendar;

public class MainActivity extends Activity {
    private static final long STEP = 400L;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        final Handler h = new Handler(Looper.getMainLooper());
        long t = 0;

        // 1) Delete old alarms made by this app (labels "Alarm N" from v1 and "TenAlarm N")
        String[] prefixes = {"TenAlarm ", "Alarm "};
        for (final String p : prefixes) {
            for (int i = 1; i <= 10; i++) {
                final String label = p + i;
                h.postDelayed(new Runnable() {
                    public void run() {
                        Intent d = new Intent(AlarmClock.ACTION_DELETE_ALARM)
                            .putExtra(AlarmClock.EXTRA_ALARM_SEARCH_MODE, AlarmClock.ALARM_SEARCH_MODE_LABEL)
                            .putExtra(AlarmClock.EXTRA_MESSAGE, label)
                            .putExtra(AlarmClock.EXTRA_SKIP_UI, true);
                        try { startActivity(d); } catch (Exception e) { }
                    }
                }, t);
                t += STEP;
            }
        }

        // 2) Set 10 new alarms: 7h, 7h10m, ... 8h30m from now
        for (int i = 0; i < 10; i++) {
            final int n = i;
            h.postDelayed(new Runnable() {
                public void run() {
                    Calendar c = Calendar.getInstance();
                    c.add(Calendar.MINUTE, 420 + n * 10);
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
