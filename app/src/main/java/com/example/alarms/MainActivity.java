package com.example.alarms;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.AlarmClock;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Calendar;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final long STEP = 400L;
    private static final int[] COUNTS = {5, 10, 15};
    private static final int[] GAPS = {5, 10, 15};

    private final Handler h = new Handler(Looper.getMainLooper());
    private SharedPreferences sp;
    private EditText labelEt;
    private Spinner countSp;
    private Spinner gapSp;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = getSharedPreferences("cfg", MODE_PRIVATE);
        int hrs = hoursFromIntent();
        if (hrs > 0) {
            showText("Setting alarms...");
            launch("H", hrs, 0, sp.getInt("count", 10), sp.getInt("gap", 10),
                sp.getString("label", "Alarm"));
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

    private Spinner spinner(int[] vals, int current) {
        String[] items = new String[vals.length];
        int sel = 0;
        for (int i = 0; i < vals.length; i++) {
            items[i] = String.valueOf(vals[i]);
            if (vals[i] == current) sel = i;
        }
        Spinner s = new Spinner(this);
        ArrayAdapter<String> ad = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, items);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        s.setAdapter(ad);
        s.setSelection(sel);
        return s;
    }

    private void addRow(LinearLayout l, String text, View v) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(16);
        row.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(v, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        l.addView(row, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    private String describe(String mode, int a, int b, int count, int gap) {
        String when = mode.equals("H") ? a + " hours from tap"
            : String.format(Locale.US, "%02d:%02d", a, b);
        return count + " alarms, " + gap + " min apart, " + when;
    }

    private void buildMenu() {
        LinearLayout l = root();

        TextView title = new TextView(this);
        title.setText("Alarm setup");
        title.setTextSize(26);
        title.setGravity(Gravity.CENTER);
        l.addView(title);

        // Repeat last
        if (sp.contains("mode")) {
            final String m = sp.getString("mode", "H");
            final int a = sp.getInt("a", 7);
            final int bb = sp.getInt("b", 0);
            final int c = sp.getInt("count", 10);
            final int g = sp.getInt("gap", 10);
            final String lab = sp.getString("label", "Alarm");
            addButton(l, "Repeat last\n" + describe(m, a, bb, c, g), new View.OnClickListener() {
                public void onClick(View v) {
                    showText("Setting alarms...");
                    launch(m, a, bb, c, g, lab);
                }
            });
        }

        // Settings
        l.addView(heading("Settings"));
        labelEt = new EditText(this);
        labelEt.setHint("Label, e.g. Wake up");
        labelEt.setText(sp.getString("label", "Alarm"));
        labelEt.setInputType(InputType.TYPE_CLASS_TEXT);
        labelEt.setSingleLine(true);
        addRow(l, "Label", labelEt);
        countSp = spinner(COUNTS, sp.getInt("count", 10));
        addRow(l, "How many alarms", countSp);
        gapSp = spinner(GAPS, sp.getInt("gap", 10));
        addRow(l, "Gap (minutes)", gapSp);

        // Start after
        l.addView(heading("Start after:"));
        int[] hoursOpts = {6, 7, 8};
        for (final int hr : hoursOpts) {
            addButton(l, hr + " hours from now", new View.OnClickListener() {
                public void onClick(View v) {
                    fromUi("H", hr, 0);
                }
            });
        }

        // Start at
        l.addView(heading("Start at:"));
        int[] clockOpts = {4, 5, 6, 7, 8};
        for (final int hr : clockOpts) {
            addButton(l, hr + " AM", new View.OnClickListener() {
                public void onClick(View v) {
                    fromUi("C", hr, 0);
                }
            });
        }

        // Custom time
        l.addView(heading("Start at a custom time:"));
        final EditText et = new EditText(this);
        et.setHint("e.g. 6:30, 6:30 pm or 18:30");
        et.setInputType(InputType.TYPE_CLASS_TEXT);
        et.setSingleLine(true);
        et.setGravity(Gravity.CENTER);
        l.addView(et, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        addButton(l, "Set alarms from this time", new View.OnClickListener() {
            public void onClick(View v) {
                int[] hm = parseTime(et.getText().toString());
                if (hm == null) {
                    Toast.makeText(MainActivity.this, "Enter a valid time, e.g. 6:30 or 6:30 pm",
                        Toast.LENGTH_LONG).show();
                    return;
                }
                fromUi("C", hm[0], hm[1]);
            }
        });

        ScrollView sv = new ScrollView(this);
        sv.addView(l);
        setContentView(sv);
    }

    private void fromUi(String mode, int a, int b) {
        int count = COUNTS[countSp.getSelectedItemPosition()];
        int gap = GAPS[gapSp.getSelectedItemPosition()];
        String label = labelEt.getText().toString().trim();
        if (label.isEmpty()) label = "Alarm";
        showText("Setting alarms...");
        launch(mode, a, b, count, gap, label);
    }

    // Accepts 6:30, 6.30, 630, 6:30 pm, 6pm, 18:30. No am/pm = 24-hour clock.
    private int[] parseTime(String in) {
        String s = in.toLowerCase().trim();
        boolean pm = s.contains("pm") || s.contains("p.m");
        boolean am = s.contains("am") || s.contains("a.m");
        s = s.replaceAll("[^0-9:.]", "");
        if (s.isEmpty()) return null;
        int hour, min;
        try {
            String[] parts = s.split("[:.]");
            if (parts.length == 2) {
                hour = Integer.parseInt(parts[0]);
                min = Integer.parseInt(parts[1]);
            } else if (parts.length == 1) {
                String d = parts[0];
                if (d.length() <= 2) { hour = Integer.parseInt(d); min = 0; }
                else if (d.length() <= 4) {
                    hour = Integer.parseInt(d.substring(0, d.length() - 2));
                    min = Integer.parseInt(d.substring(d.length() - 2));
                } else return null;
            } else return null;
        } catch (Exception e) {
            return null;
        }
        if (am || pm) {
            if (hour < 1 || hour > 12) return null;
            if (pm && hour < 12) hour += 12;
            if (am && hour == 12) hour = 0;
        }
        if (hour < 0 || hour > 23 || min < 0 || min > 59) return null;
        return new int[]{hour, min};
    }

    private void launch(String mode, int a, int b, int count, int gap, String label) {
        sp.edit().putString("mode", mode).putInt("a", a).putInt("b", b)
            .putInt("count", count).putInt("gap", gap).putString("label", label).apply();
        long base;
        if (mode.equals("H")) {
            base = System.currentTimeMillis() + a * 3600000L;
        } else {
            Calendar c = Calendar.getInstance();
            c.set(Calendar.HOUR_OF_DAY, a);
            c.set(Calendar.MINUTE, b);
            c.set(Calendar.SECOND, 0);
            c.set(Calendar.MILLISECOND, 0);
            if (c.getTimeInMillis() <= System.currentTimeMillis()) {
                c.add(Calendar.DAY_OF_YEAR, 1);
            }
            base = c.getTimeInMillis();
        }
        run(base, count, gap, label);
    }

    private void run(final long base, final int count, final int gap, final String label) {
        long t = 0;
        for (int i = 0; i < count; i++) {
            final int n = i;
            h.postDelayed(new Runnable() {
                public void run() {
                    Calendar c = Calendar.getInstance();
                    c.setTimeInMillis(base + n * gap * 60000L);
                    Intent in = new Intent(AlarmClock.ACTION_SET_ALARM)
                        .putExtra(AlarmClock.EXTRA_HOUR, c.get(Calendar.HOUR_OF_DAY))
                        .putExtra(AlarmClock.EXTRA_MINUTES, c.get(Calendar.MINUTE))
                        .putExtra(AlarmClock.EXTRA_MESSAGE, label + " " + (n + 1))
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
                Toast.makeText(MainActivity.this, count + " alarms set", Toast.LENGTH_SHORT).show();
                finish();
            }
        }, t + 500L);
    }
}
