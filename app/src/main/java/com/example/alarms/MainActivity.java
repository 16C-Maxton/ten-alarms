package com.example.alarms;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.AlarmClock;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Calendar;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int BG = 0xFF121212;
    private static final int CHIP = 0xFF2A2A2A;
    private static final int GREEN = 0xFF1ED760;
    private static final int GRAY = 0xFFB3B3B3;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int BLACK = 0xFF000000;
    private static final int CARD = 0xFF1F1F1F;
    private static final int[] TILE = {0xFF509BF5, 0xFFE8115B, 0xFF8D67AB, 0xFFF59B23,
        0xFF148A08, 0xFF1E3264, 0xFFBA5D07, 0xFF477D95};
    private static final int[] COUNTS = {5, 10, 15};
    private static final int[] GAPS = {5, 10, 15};
    private static final long STEP = 400L;
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private final Handler h = new Handler(Looper.getMainLooper());
    private SharedPreferences sp;
    private int tab = 0;      // 0 home, 1 custom, 2 setup
    private int filter = 0;   // 0 all, 1 after, 2 at
    private int count = 10;
    private int gap = 10;
    private String label = "Alarm";
    private EditText customEt;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = getSharedPreferences("cfg", MODE_PRIVATE);
        count = sp.getInt("count", 10);
        gap = sp.getInt("gap", 10);
        label = sp.getString("label", "Alarm");
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        int hrs = hoursFromIntent();
        if (hrs > 0) {
            showText("Setting alarms...");
            launch("H", hrs, 0, count, gap, label);
        } else {
            render();
        }
    }

    // ---------- helpers ----------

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

    private GradientDrawable shape(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(null, Typeface.BOLD);
        return t;
    }

    private TextView heading(String s) {
        TextView t = text(s, 24, WHITE, true);
        t.setPadding(0, dp(24), 0, dp(12));
        return t;
    }

    private TextView chip(String s, boolean sel, View.OnClickListener c) {
        TextView t = text(s, 15, sel ? BLACK : WHITE, false);
        t.setGravity(Gravity.CENTER);
        t.setBackground(shape(sel ? GREEN : CHIP, 20));
        t.setPadding(dp(18), dp(9), dp(18), dp(9));
        t.setOnClickListener(c);
        return t;
    }

    private LinearLayout.LayoutParams rightMargin(int w, int hgt) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, hgt);
        lp.setMargins(0, 0, dp(8), 0);
        return lp;
    }

    private EditText field(String hint, String value) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(0xFF7F7F7F);
        e.setTextColor(WHITE);
        e.setText(value);
        e.setTextSize(16);
        e.setSingleLine(true);
        e.setInputType(InputType.TYPE_CLASS_TEXT);
        e.setBackground(shape(CHIP, 8));
        e.setPadding(dp(16), dp(14), dp(16), dp(14));
        return e;
    }

    private String fmtHM(int totalMin) {
        int hh = totalMin / 60;
        int mm = totalMin % 60;
        return mm == 0 ? hh + "h" : hh + "h " + mm + "m";
    }

    private String fmtClock(int totalMin) {
        int t = ((totalMin % 1440) + 1440) % 1440;
        int hh = t / 60;
        int mm = t % 60;
        String ap = hh < 12 ? "AM" : "PM";
        int h12 = hh % 12 == 0 ? 12 : hh % 12;
        return String.format(Locale.US, "%d:%02d %s", h12, mm, ap);
    }

    private String cleanLabel(String s) {
        String c = s.replace("|", " ").replace("\n", " ").trim();
        return c.isEmpty() ? "Alarm" : c;
    }

    private String[] hist() {
        String raw = sp.getString("hist", "");
        if (raw.isEmpty()) return new String[0];
        return raw.split("\n");
    }

    private void addHistory(String entry) {
        StringBuilder nb = new StringBuilder(entry);
        int kept = 1;
        for (String x : hist()) {
            if (x.equals(entry) || x.isEmpty()) continue;
            if (kept >= 8) break;
            nb.append("\n").append(x);
            kept++;
        }
        sp.edit().putString("hist", nb.toString()).apply();
    }

    // ---------- screens ----------

    private void showText(String s) {
        LinearLayout l = new LinearLayout(this);
        l.setBackgroundColor(BG);
        l.setGravity(Gravity.CENTER);
        l.addView(text(s, 20, WHITE, true));
        setContentView(l);
    }

    private void render() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(BG);

        ScrollView sv = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(12), dp(16), dp(24));
        body.addView(topBar());
        if (tab == 0) buildHome(body);
        else if (tab == 1) buildCustom(body);
        else buildSetup(body);
        sv.addView(body);
        page.addView(sv, new LinearLayout.LayoutParams(MATCH, 0, 1f));

        View mini = miniPlayer();
        if (mini != null) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, WRAP);
            lp.setMargins(dp(8), dp(4), dp(8), dp(4));
            page.addView(mini, lp);
        }
        page.addView(navBar(), new LinearLayout.LayoutParams(MATCH, WRAP));
        setContentView(page);
    }

    private View topBar() {
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        ImageView av = new ImageView(this);
        av.setImageResource(R.drawable.ic_time);
        av.setColorFilter(WHITE);
        av.setBackground(shape(0xFFE8559A, 20));
        av.setPadding(dp(9), dp(9), dp(9), dp(9));
        row.addView(av, rightMargin(dp(40), dp(40)));

        if (tab == 0) {
            String[] names = {"All", "After", "At time"};
            for (int i = 0; i < names.length; i++) {
                final int idx = i;
                row.addView(chip(names[i], filter == i, v -> { filter = idx; render(); }),
                    rightMargin(WRAP, WRAP));
            }
        } else {
            TextView t = text(tab == 1 ? "Custom time" : "Your setup", 22, WHITE, true);
            t.setPadding(dp(8), 0, 0, 0);
            row.addView(t);
        }
        hs.addView(row);
        return hs;
    }

    private void buildHome(LinearLayout body) {
        int[] afterOpts = {6, 7, 8};
        int[] atOpts = {4, 5, 6, 7, 8};
        int colorIdx = 0;

        if (filter != 2) {
            body.addView(heading("Start after"));
            for (int hr : afterOpts) {
                int total = hr * 60;
                int end = total + (count - 1) * gap;
                body.addView(row(hr + "h", TILE[colorIdx % TILE.length],
                    hr + " hours from now",
                    fmtHM(total) + " to " + fmtHM(end) + " \u00B7 " + count + " alarms",
                    v -> fromUi("H", hr, 0)));
                colorIdx++;
            }
        }

        String[] hs = hist();
        if (filter == 0 && hs.length > 0) {
            body.addView(heading("Recents"));
            HorizontalScrollView sc = new HorizontalScrollView(this);
            sc.setHorizontalScrollBarEnabled(false);
            LinearLayout rowL = new LinearLayout(this);
            rowL.setOrientation(LinearLayout.HORIZONTAL);
            int ci = 3;
            for (String e : hs) {
                String[] p = e.split("\\|", 6);
                if (p.length < 6) continue;
                final String mode = p[0];
                final int a, bb, c, g;
                try {
                    a = Integer.parseInt(p[1]);
                    bb = Integer.parseInt(p[2]);
                    c = Integer.parseInt(p[3]);
                    g = Integer.parseInt(p[4]);
                } catch (Exception ex) {
                    continue;
                }
                final String lab = p[5];
                rowL.addView(recentCard(mode, a, bb, c, g, lab, TILE[ci % TILE.length]),
                    rightMargin(dp(130), WRAP));
                ci++;
            }
            sc.addView(rowL);
            body.addView(sc);
        }

        if (filter != 1) {
            body.addView(heading("Start at"));
            for (int hr : atOpts) {
                int total = hr * 60;
                int end = total + (count - 1) * gap;
                body.addView(row(hr + " AM", TILE[colorIdx % TILE.length],
                    fmtClock(total),
                    "to " + fmtClock(end) + " \u00B7 " + count + " alarms, " + gap + " min apart",
                    v -> fromUi("C", hr, 0)));
                colorIdx++;
            }
        }
    }

    private View row(String tileText, int color, String title, String sub, View.OnClickListener c) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(6), 0, dp(6));
        r.setOnClickListener(c);

        TextView tile = text(tileText, 18, WHITE, true);
        tile.setGravity(Gravity.CENTER);
        tile.setBackground(shape(color, 6));
        r.addView(tile, new LinearLayout.LayoutParams(dp(64), dp(64)));

        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(dp(16), 0, dp(8), 0);
        TextView t1 = text(title, 18, WHITE, false);
        t1.setSingleLine(true);
        t1.setEllipsize(TextUtils.TruncateAt.END);
        TextView t2 = text(sub, 14, GRAY, false);
        t2.setSingleLine(true);
        t2.setEllipsize(TextUtils.TruncateAt.END);
        tx.addView(t1);
        tx.addView(t2);
        r.addView(tx, new LinearLayout.LayoutParams(0, WRAP, 1f));
        return r;
    }

    private View recentCard(final String mode, final int a, final int b, final int c,
                            final int g, final String lab, int color) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setOnClickListener(v -> {
            showText("Setting alarms...");
            launch(mode, a, b, c, g, lab);
        });
        String tileText = mode.equals("H") ? a + "h" : fmtClock(a * 60 + b);
        TextView tile = text(tileText, 22, WHITE, true);
        tile.setGravity(Gravity.CENTER);
        tile.setBackground(shape(color, 8));
        card.addView(tile, new LinearLayout.LayoutParams(dp(130), dp(130)));
        String title = mode.equals("H") ? a + " hours from now" : fmtClock(a * 60 + b);
        TextView t1 = text(title, 14, WHITE, true);
        t1.setSingleLine(true);
        t1.setEllipsize(TextUtils.TruncateAt.END);
        t1.setPadding(0, dp(8), 0, 0);
        TextView t2 = text(c + " \u00D7 " + g + " min \u00B7 " + lab, 13, GRAY, false);
        t2.setSingleLine(true);
        t2.setEllipsize(TextUtils.TruncateAt.END);
        card.addView(t1);
        card.addView(t2);
        return card;
    }

    private void buildCustom(LinearLayout body) {
        body.addView(heading("Start at any time"));
        customEt = field("e.g. 6:30, 6:30 pm or 18:30", "");
        body.addView(customEt, new LinearLayout.LayoutParams(MATCH, WRAP));

        TextView btn = text("Set alarms", 18, BLACK, true);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(shape(GREEN, 28));
        btn.setPadding(0, dp(16), 0, dp(16));
        btn.setOnClickListener(v -> {
            int[] hm = parseTime(customEt.getText().toString());
            if (hm == null) {
                Toast.makeText(MainActivity.this, "Enter a valid time, e.g. 6:30 or 6:30 pm",
                    Toast.LENGTH_LONG).show();
                return;
            }
            fromUi("C", hm[0], hm[1]);
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, WRAP);
        lp.setMargins(0, dp(20), 0, dp(12));
        body.addView(btn, lp);

        body.addView(text("Uses your setup: " + count + " alarms, " + gap + " min apart.",
            14, GRAY, false));
    }

    private void buildSetup(LinearLayout body) {
        body.addView(heading("Label"));
        EditText labelEt = field("Label, e.g. Wake up", label);
        labelEt.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int a) { }
            public void onTextChanged(CharSequence s, int st, int b, int c) { }
            public void afterTextChanged(Editable s) {
                label = s.toString();
                sp.edit().putString("label", label).apply();
            }
        });
        body.addView(labelEt, new LinearLayout.LayoutParams(MATCH, WRAP));
        body.addView(text("Alarms are named like \"" + cleanLabel(label) + " 1\", \""
            + cleanLabel(label) + " 2\" and so on.", 13, GRAY, false));

        body.addView(heading("How many alarms"));
        LinearLayout r1 = new LinearLayout(this);
        r1.setOrientation(LinearLayout.HORIZONTAL);
        for (int v : COUNTS) {
            r1.addView(chip(String.valueOf(v), count == v, x -> {
                count = v;
                sp.edit().putInt("count", v).apply();
                render();
            }), rightMargin(WRAP, WRAP));
        }
        body.addView(r1);

        body.addView(heading("Gap between alarms (minutes)"));
        LinearLayout r2 = new LinearLayout(this);
        r2.setOrientation(LinearLayout.HORIZONTAL);
        for (int v : GAPS) {
            r2.addView(chip(String.valueOf(v), gap == v, x -> {
                gap = v;
                sp.edit().putInt("gap", v).apply();
                render();
            }), rightMargin(WRAP, WRAP));
        }
        body.addView(r2);

        LinearLayout card = new LinearLayout(this);
        card.setBackground(shape(CARD, 8));
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.addView(text("The first alarm rings at your start time and the last one "
            + ((count - 1) * gap) + " minutes later.", 14, GRAY, false));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, WRAP);
        lp.setMargins(0, dp(24), 0, 0);
        body.addView(card, lp);
    }

    private View miniPlayer() {
        String[] hs = hist();
        if (hs.length == 0) return null;
        String[] p = hs[0].split("\\|", 6);
        if (p.length < 6) return null;
        final String mode = p[0];
        final int a, bb, c, g;
        try {
            a = Integer.parseInt(p[1]);
            bb = Integer.parseInt(p[2]);
            c = Integer.parseInt(p[3]);
            g = Integer.parseInt(p[4]);
        } catch (Exception ex) {
            return null;
        }
        final String lab = p[5];

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(shape(0xFF6B2737, 8));
        bar.setPadding(dp(8), dp(8), dp(12), dp(8));
        bar.setOnClickListener(v -> {
            showText("Setting alarms...");
            launch(mode, a, bb, c, g, lab);
        });

        TextView tile = text(mode.equals("H") ? a + "h" : "" + a, 14, WHITE, true);
        tile.setGravity(Gravity.CENTER);
        tile.setBackground(shape(TILE[1], 4));
        bar.addView(tile, new LinearLayout.LayoutParams(dp(44), dp(44)));

        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(dp(12), 0, dp(8), 0);
        TextView t1 = text("Repeat last", 15, WHITE, true);
        String when = mode.equals("H") ? a + " hours from now" : fmtClock(a * 60 + bb);
        TextView t2 = text(when + " \u00B7 " + c + " \u00D7 " + g + " min", 13, 0xFFE0C0C6, false);
        t2.setSingleLine(true);
        t2.setEllipsize(TextUtils.TruncateAt.END);
        tx.addView(t1);
        tx.addView(t2);
        bar.addView(tx, new LinearLayout.LayoutParams(0, WRAP, 1f));

        ImageView play = new ImageView(this);
        play.setImageResource(R.drawable.ic_play);
        play.setColorFilter(WHITE);
        bar.addView(play, new LinearLayout.LayoutParams(dp(36), dp(36)));
        return bar;
    }

    private View navBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackgroundColor(BG);
        bar.setPadding(0, dp(8), 0, dp(8));
        String[] names = {"Home", "Custom", "Setup"};
        int[] icons = {R.drawable.ic_home, R.drawable.ic_time, R.drawable.ic_tune};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            ImageView iv = new ImageView(this);
            iv.setImageResource(icons[i]);
            iv.setColorFilter(tab == i ? WHITE : GRAY);
            item.addView(iv, new LinearLayout.LayoutParams(dp(26), dp(26)));
            TextView tv = text(names[i], 11, tab == i ? WHITE : GRAY, false);
            tv.setGravity(Gravity.CENTER);
            item.addView(tv);
            item.setOnClickListener(v -> { tab = idx; render(); });
            bar.addView(item, new LinearLayout.LayoutParams(0, WRAP, 1f));
        }
        return bar;
    }

    // ---------- alarms ----------

    private void fromUi(String mode, int a, int b) {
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

    private void raiseAlarmVolume() {
        try {
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            int max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM);
            if (am.getStreamVolume(AudioManager.STREAM_ALARM) < max) {
                am.setStreamVolume(AudioManager.STREAM_ALARM, max, 0);
            }
        } catch (Exception e) {
            // ignore: alarms are still set
        }
    }

    private void launch(String mode, int a, int b, int cnt, int gp, String rawLabel) {
        raiseAlarmVolume();
        String lab = cleanLabel(rawLabel);
        addHistory(mode + "|" + a + "|" + b + "|" + cnt + "|" + gp + "|" + lab);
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
        run(base, cnt, gp, lab);
    }

    private void run(final long base, final int cnt, final int gp, final String lab) {
        long t = 0;
        for (int i = 0; i < cnt; i++) {
            final int n = i;
            h.postDelayed(new Runnable() {
                public void run() {
                    Calendar c = Calendar.getInstance();
                    c.setTimeInMillis(base + n * gp * 60000L);
                    Intent in = new Intent(AlarmClock.ACTION_SET_ALARM)
                        .putExtra(AlarmClock.EXTRA_HOUR, c.get(Calendar.HOUR_OF_DAY))
                        .putExtra(AlarmClock.EXTRA_MINUTES, c.get(Calendar.MINUTE))
                        .putExtra(AlarmClock.EXTRA_MESSAGE, lab + " " + (n + 1))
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
                Toast.makeText(MainActivity.this, cnt + " alarms set", Toast.LENGTH_SHORT).show();
                finish();
            }
        }, t + 500L);
    }
}
