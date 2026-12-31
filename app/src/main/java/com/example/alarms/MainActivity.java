package com.example.alarms;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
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
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int BG = 0xFF0B0B0F;
    private static final int BG_TOP = 0xFF12281C;
    private static final int SURFACE = 0xFF17171E;
    private static final int SURFACE2 = 0xFF22222B;
    private static final int BORDER = 0xFF2C2C37;
    private static final int GREEN = 0xFF1ED760;
    private static final int GREEN2 = 0xFF12A150;
    private static final int GRAY = 0xFF9A9AA8;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int BLACK = 0xFF000000;
    private static final int[][] TILE = {
        {0xFF5B8DEF, 0xFF2D5BD6}, {0xFFF0476F, 0xFFB5174A}, {0xFF9A6CF0, 0xFF5F3BBF},
        {0xFFFFA24C, 0xFFE0711A}, {0xFF2EC27E, 0xFF0E8A56}, {0xFF2BB3C0, 0xFF17707C}};
    private static final int[] COUNTS = {5, 10, 15};
    private static final int[] GAPS = {5, 10, 15};
    private static final String DEF_AFTER = "360,420,480";
    private static final String DEF_AT = "240,300,360,420,480";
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

    private static class Entry {
        String mode;
        int a, b, c, g;
        String lab;
    }

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        sp = getSharedPreferences("cfg", MODE_PRIVATE);
        count = sp.getInt("count", 10);
        gap = sp.getInt("gap", 10);
        label = sp.getString("label", "Alarm");
        getWindow().setStatusBarColor(BG_TOP);
        getWindow().setNavigationBarColor(BG);
        syncShortcuts();
        int mins = minutesFromIntent();
        if (mins > 0) {
            showText("Setting alarms...");
            launch("M", mins, 0, count, gap, label);
        } else {
            render();
        }
    }

    // ---------- intent / shortcuts ----------

    private int minutesFromIntent() {
        Bundle e = getIntent().getExtras();
        if (e == null) return 0;
        try {
            if (e.containsKey("minutes")) return Integer.parseInt(String.valueOf(e.get("minutes")));
            if (e.containsKey("hours")) return Integer.parseInt(String.valueOf(e.get("hours"))) * 60;
        } catch (Exception x) {
            return 0;
        }
        return 0;
    }

    private void syncShortcuts() {
        try {
            ShortcutManager sm = getSystemService(ShortcutManager.class);
            if (sm == null) return;
            List<ShortcutInfo> list = new ArrayList<ShortcutInfo>();
            List<Integer> afters = afterList();
            for (int i = 0; i < afters.size() && i < 4; i++) {
                int m = afters.get(i);
                Intent in = new Intent(this, MainActivity.class);
                in.setAction(Intent.ACTION_VIEW);
                in.putExtra("minutes", m);
                list.add(new ShortcutInfo.Builder(this, "after" + i)
                    .setShortLabel(fmtHM(m))
                    .setLongLabel("Start after " + fmtHM(m))
                    .setIcon(Icon.createWithResource(this, R.mipmap.ic_launcher))
                    .setIntent(in)
                    .build());
            }
            sm.setDynamicShortcuts(list);
        } catch (Exception e) {
            // shortcuts are optional
        }
    }

    // ---------- preset storage ----------

    private List<Integer> loadList(String key, String def) {
        String s = sp.getString(key, def);
        List<Integer> l = new ArrayList<Integer>();
        if (s != null && !s.isEmpty()) {
            for (String x : s.split(",")) {
                try {
                    l.add(Integer.parseInt(x.trim()));
                } catch (Exception e) {
                    // skip
                }
            }
        }
        return l;
    }

    private void storeList(String key, List<Integer> l) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < l.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(l.get(i));
        }
        sp.edit().putString(key, sb.toString()).apply();
    }

    private List<Integer> afterList() {
        return loadList("afterP", DEF_AFTER);
    }

    private List<Integer> atList() {
        return loadList("atP", DEF_AT);
    }

    private void saveValue(boolean after, int index, int val) {
        String key = after ? "afterP" : "atP";
        List<Integer> l = loadList(key, after ? DEF_AFTER : DEF_AT);
        if (index >= 0 && index < l.size()) l.remove(index);
        if (!l.contains(val)) l.add(val);
        Collections.sort(l);
        storeList(key, l);
        syncShortcuts();
        Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
        render();
    }

    private void deleteValue(boolean after, int index) {
        String key = after ? "afterP" : "atP";
        List<Integer> l = loadList(key, after ? DEF_AFTER : DEF_AT);
        if (index >= 0 && index < l.size()) l.remove(index);
        storeList(key, l);
        syncShortcuts();
        Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show();
        render();
    }

    private void presetDialog(final boolean after, final int index) {
        final boolean add = index < 0;
        String initial = "";
        if (!add) {
            List<Integer> l = after ? afterList() : atList();
            if (index < l.size()) {
                int v = l.get(index);
                if (after) {
                    initial = v % 60 == 0 ? String.valueOf(v / 60)
                        : (v / 60) + ":" + String.format(Locale.US, "%02d", v % 60);
                } else {
                    initial = fmtClock(v);
                }
            }
        }
        final EditText et = field(after ? "Hours, e.g. 7 or 7:30" : "Time, e.g. 6:30 or 6:30 pm", initial);
        FrameLayout box = new FrameLayout(this);
        box.setPadding(dp(20), dp(8), dp(20), 0);
        box.addView(et, new FrameLayout.LayoutParams(MATCH, WRAP));

        AlertDialog.Builder b = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert);
        b.setTitle(add ? (after ? "Add a start-after time" : "Add a start-at time")
            : (after ? "Edit start-after time" : "Edit start-at time"));
        b.setView(box);
        b.setPositiveButton("Save", (d, w) -> {
            String in = et.getText().toString();
            Integer val;
            if (after) {
                val = parseAfter(in);
            } else {
                int[] hm = parseTime(in);
                val = hm == null ? null : Integer.valueOf(hm[0] * 60 + hm[1]);
            }
            if (val == null) {
                Toast.makeText(MainActivity.this, after ? "Enter hours like 7 or 7:30"
                    : "Enter a time like 6:30 or 6:30 pm", Toast.LENGTH_LONG).show();
                return;
            }
            saveValue(after, index, val.intValue());
        });
        b.setNegativeButton("Cancel", null);
        if (!add) {
            b.setNeutralButton("Delete", (d, w) -> deleteValue(after, index));
        }
        b.show();
    }

    private Integer parseAfter(String in) {
        String s = in.toLowerCase().replaceAll("[^0-9:.]", "");
        if (s.isEmpty()) return null;
        try {
            double mins;
            if (s.contains(":")) {
                String[] p = s.split(":");
                if (p.length != 2) return null;
                int mm = Integer.parseInt(p[1]);
                if (mm < 0 || mm > 59) return null;
                mins = Integer.parseInt(p[0]) * 60 + mm;
            } else {
                mins = Double.parseDouble(s) * 60;
            }
            int m = (int) Math.round(mins);
            if (m < 1 || m > 1439) return null;
            return Integer.valueOf(m);
        } catch (Exception e) {
            return null;
        }
    }

    // ---------- helpers ----------

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable shape(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private GradientDrawable outline(int fill, int stroke, int radiusDp) {
        GradientDrawable g = shape(fill, radiusDp);
        g.setStroke(dp(1), stroke);
        return g;
    }

    private GradientDrawable grad(int c1, int c2, int radiusDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c1, c2});
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private TextView medium(String s, int size, int color) {
        TextView t = text(s, size, color, false);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    private TextView caption(String s) {
        TextView t = text(s.toUpperCase(Locale.US), 12, GRAY, true);
        t.setLetterSpacing(0.1f);
        t.setPadding(0, 0, 0, dp(10));
        return t;
    }

    private TextView chip(String s, boolean sel, View.OnClickListener c) {
        TextView t = medium(s, 15, sel ? BLACK : WHITE);
        t.setGravity(Gravity.CENTER);
        t.setBackground(sel ? shape(GREEN, 20) : outline(SURFACE2, BORDER, 20));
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
        e.setHintTextColor(0xFF70707E);
        e.setTextColor(WHITE);
        e.setText(value);
        e.setTextSize(16);
        e.setSingleLine(true);
        e.setInputType(InputType.TYPE_CLASS_TEXT);
        e.setBackground(outline(SURFACE2, BORDER, 12));
        e.setPadding(dp(16), dp(14), dp(16), dp(14));
        return e;
    }

    private TextView primaryButton(String s, View.OnClickListener c) {
        TextView btn = text(s, 17, BLACK, true);
        btn.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{GREEN, GREEN2});
        g.setCornerRadius(dp(28));
        btn.setBackground(g);
        btn.setPadding(0, dp(16), 0, dp(16));
        btn.setOnClickListener(c);
        return btn;
    }

    private TextView secondaryButton(String s, View.OnClickListener c) {
        TextView btn = medium(s, 16, WHITE);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(outline(0x00000000, BORDER, 28));
        btn.setPadding(0, dp(15), 0, dp(15));
        btn.setOnClickListener(c);
        return btn;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(outline(SURFACE, BORDER, 16));
        c.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, WRAP);
        lp.setMargins(0, 0, 0, dp(12));
        c.setLayoutParams(lp);
        return c;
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

    private String titleAfter(int m) {
        String s = m % 60 == 0 ? (m / 60 == 1 ? "1 hour" : (m / 60) + " hours") : fmtHM(m);
        return s + " from now";
    }

    private String greeting() {
        int hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return hr < 12 ? "Good morning" : hr < 17 ? "Good afternoon" : "Good evening";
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

    private Entry parseEntry(String e) {
        String[] p = e.split("\\|", 6);
        if (p.length < 6) return null;
        try {
            Entry en = new Entry();
            en.mode = p[0];
            en.a = Integer.parseInt(p[1]);
            en.b = Integer.parseInt(p[2]);
            en.c = Integer.parseInt(p[3]);
            en.g = Integer.parseInt(p[4]);
            en.lab = p[5];
            if (en.mode.equals("H")) {
                en.mode = "M";
                en.a = en.a * 60;
            }
            return en;
        } catch (Exception ex) {
            return null;
        }
    }

    // ---------- screens ----------

    private void showText(String s) {
        LinearLayout l = new LinearLayout(this);
        l.setBackgroundColor(BG);
        l.setGravity(Gravity.CENTER);
        l.addView(medium(s, 20, WHITE));
        setContentView(l);
    }

    private void render() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{BG_TOP, BG, BG}));

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18), dp(16), dp(18), dp(24));
        body.addView(header());
        if (tab == 0) buildHome(body);
        else if (tab == 1) buildCustom(body);
        else buildSetup(body);
        sv.addView(body);
        page.addView(sv, new LinearLayout.LayoutParams(MATCH, 0, 1f));

        View mini = miniPlayer();
        if (mini != null) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, WRAP);
            lp.setMargins(dp(12), dp(6), dp(12), dp(8));
            page.addView(mini, lp);
        }
        View divider = new View(this);
        divider.setBackgroundColor(0xFF1E1E26);
        page.addView(divider, new LinearLayout.LayoutParams(MATCH, dp(1)));
        page.addView(navBar(), new LinearLayout.LayoutParams(MATCH, WRAP));
        setContentView(page);
    }

    private View header() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        ImageView av = new ImageView(this);
        av.setImageResource(R.drawable.ic_logo);
        av.setBackground(shape(WHITE, 26));
        av.setPadding(dp(6), dp(6), dp(6), dp(6));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(dp(52), dp(52));
        alp.setMargins(0, 0, dp(14), 0);
        row.addView(av, alp);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        String main = tab == 0 ? greeting() : (tab == 1 ? "Custom time" : "Your setup");
        col.addView(text(main, 26, WHITE, true));
        col.addView(text("Alarm setup", 13, GRAY, false));
        row.addView(col);
        wrap.addView(row);

        if (tab == 0) {
            HorizontalScrollView hs = new HorizontalScrollView(this);
            hs.setHorizontalScrollBarEnabled(false);
            LinearLayout chips = new LinearLayout(this);
            chips.setOrientation(LinearLayout.HORIZONTAL);
            String[] names = {"All", "After", "At time"};
            for (int i = 0; i < names.length; i++) {
                final int idx = i;
                chips.addView(chip(names[i], filter == i, v -> { filter = idx; render(); }),
                    rightMargin(WRAP, WRAP));
            }
            hs.addView(chips);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, WRAP);
            lp.setMargins(0, dp(18), 0, 0);
            wrap.addView(hs, lp);
        }
        return wrap;
    }

    private View sectionHeader(String title, final boolean after) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(26), 0, dp(12));
        TextView t = text(title, 22, WHITE, true);
        r.addView(t, new LinearLayout.LayoutParams(0, WRAP, 1f));
        TextView add = medium("+ Add", 14, GREEN);
        add.setBackground(outline(0x00000000, GREEN2, 18));
        add.setPadding(dp(14), dp(7), dp(14), dp(7));
        add.setOnClickListener(v -> presetDialog(after, -1));
        r.addView(add);
        return r;
    }

    private View emptyNote() {
        TextView t = text("Nothing saved yet. Tap + Add to save a time.", 14, GRAY, false);
        t.setPadding(0, 0, 0, dp(8));
        return t;
    }

    private void buildHome(LinearLayout body) {
        List<Integer> afters = afterList();
        List<Integer> ats = atList();
        int ci = 0;

        if (filter != 2) {
            body.addView(sectionHeader("Start after", true));
            if (afters.isEmpty()) body.addView(emptyNote());
            for (int i = 0; i < afters.size(); i++) {
                final int idx = i;
                final int m = afters.get(i);
                int end = m + (count - 1) * gap;
                body.addView(row(fmtHM(m).replace(" ", "\n"), ci++, titleAfter(m),
                    fmtHM(m) + " to " + fmtHM(end) + " \u00B7 " + count + " alarms",
                    v -> fromUi("M", m, 0), v -> presetDialog(true, idx)));
            }
        }

        String[] hs = hist();
        if (filter == 0 && hs.length > 0) {
            body.addView(sectionHeaderPlain("Recents"));
            HorizontalScrollView sc = new HorizontalScrollView(this);
            sc.setHorizontalScrollBarEnabled(false);
            LinearLayout rowL = new LinearLayout(this);
            rowL.setOrientation(LinearLayout.HORIZONTAL);
            int rc = 3;
            for (String e : hs) {
                Entry en = parseEntry(e);
                if (en == null) continue;
                rowL.addView(recentCard(en, rc), rightMargin(dp(136), WRAP));
                rc++;
            }
            sc.addView(rowL);
            body.addView(sc);
        }

        if (filter != 1) {
            body.addView(sectionHeader("Start at", false));
            if (ats.isEmpty()) body.addView(emptyNote());
            for (int i = 0; i < ats.size(); i++) {
                final int idx = i;
                final int t = ats.get(i);
                int end = t + (count - 1) * gap;
                body.addView(row(fmtClock(t).replace(" ", "\n"), ci++, fmtClock(t),
                    "to " + fmtClock(end) + " \u00B7 " + count + " alarms, " + gap + " min apart",
                    v -> fromUi("C", t / 60, t % 60), v -> presetDialog(false, idx)));
            }
        }
    }

    private View sectionHeaderPlain(String title) {
        TextView t = text(title, 22, WHITE, true);
        t.setPadding(0, dp(26), 0, dp(12));
        return t;
    }

    private View row(String tileText, int colorIdx, String title, String sub,
                     View.OnClickListener click, View.OnClickListener menu) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setBackground(outline(SURFACE, BORDER, 16));
        r.setPadding(dp(12), dp(12), dp(4), dp(12));
        r.setOnClickListener(click);

        int[] cp = TILE[colorIdx % TILE.length];
        TextView tile = text(tileText, 14, WHITE, true);
        tile.setGravity(Gravity.CENTER);
        tile.setBackground(grad(cp[0], cp[1], 14));
        r.addView(tile, new LinearLayout.LayoutParams(dp(60), dp(60)));

        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(dp(14), 0, dp(6), 0);
        TextView t1 = medium(title, 17, WHITE);
        t1.setSingleLine(true);
        t1.setEllipsize(TextUtils.TruncateAt.END);
        TextView t2 = text(sub, 13, GRAY, false);
        t2.setSingleLine(true);
        t2.setEllipsize(TextUtils.TruncateAt.END);
        tx.addView(t1);
        tx.addView(t2);
        r.addView(tx, new LinearLayout.LayoutParams(0, WRAP, 1f));

        TextView more = text("\u22EE", 24, GRAY, false);
        more.setPadding(dp(14), dp(10), dp(14), dp(10));
        more.setOnClickListener(menu);
        r.addView(more);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, WRAP);
        lp.setMargins(0, 0, 0, dp(10));
        r.setLayoutParams(lp);
        return r;
    }

    private View recentCard(final Entry en, int colorIdx) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setOnClickListener(v -> {
            showText("Setting alarms...");
            launch(en.mode, en.a, en.b, en.c, en.g, en.lab);
        });
        int[] cp = TILE[colorIdx % TILE.length];
        String tileText = en.mode.equals("M") ? fmtHM(en.a) : fmtClock(en.a * 60 + en.b);
        TextView tile = text(tileText.replace(" ", "\n"), 20, WHITE, true);
        tile.setGravity(Gravity.CENTER);
        tile.setBackground(grad(cp[0], cp[1], 18));
        card.addView(tile, new LinearLayout.LayoutParams(dp(136), dp(136)));
        String title = en.mode.equals("M") ? titleAfter(en.a) : fmtClock(en.a * 60 + en.b);
        TextView t1 = medium(title, 14, WHITE);
        t1.setSingleLine(true);
        t1.setEllipsize(TextUtils.TruncateAt.END);
        t1.setPadding(0, dp(10), 0, 0);
        TextView t2 = text(en.c + " \u00D7 " + en.g + " min \u00B7 " + en.lab, 13, GRAY, false);
        t2.setSingleLine(true);
        t2.setEllipsize(TextUtils.TruncateAt.END);
        card.addView(t1);
        card.addView(t2);
        return card;
    }

    private void buildCustom(LinearLayout body) {
        body.addView(sectionHeaderPlain("Start at any time"));
        customEt = field("e.g. 6:30, 6:30 pm or 18:30", "");
        body.addView(customEt, new LinearLayout.LayoutParams(MATCH, WRAP));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, WRAP);
        lp.setMargins(0, dp(20), 0, dp(10));
        body.addView(primaryButton("Set alarms", v -> {
            int[] hm = parseTime(customEt.getText().toString());
            if (hm == null) {
                Toast.makeText(MainActivity.this, "Enter a valid time, e.g. 6:30 or 6:30 pm",
                    Toast.LENGTH_LONG).show();
                return;
            }
            fromUi("C", hm[0], hm[1]);
        }), lp);

        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(MATCH, WRAP);
        lp2.setMargins(0, 0, 0, dp(16));
        body.addView(secondaryButton("Save to \"Start at\"", v -> {
            int[] hm = parseTime(customEt.getText().toString());
            if (hm == null) {
                Toast.makeText(MainActivity.this, "Enter a valid time, e.g. 6:30 or 6:30 pm",
                    Toast.LENGTH_LONG).show();
                return;
            }
            List<Integer> l = atList();
            int val = hm[0] * 60 + hm[1];
            if (!l.contains(val)) l.add(val);
            Collections.sort(l);
            storeList("atP", l);
            Toast.makeText(MainActivity.this, "Saved to Start at", Toast.LENGTH_SHORT).show();
        }), lp2);

        body.addView(text("Uses your setup: " + count + " alarms, " + gap + " min apart.",
            14, GRAY, false));
    }

    private void buildSetup(LinearLayout body) {
        LinearLayout c1 = card();
        c1.addView(caption("Label"));
        EditText labelEt = field("Label, e.g. Wake up", label);
        labelEt.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int a) { }
            public void onTextChanged(CharSequence s, int st, int b, int c) { }
            public void afterTextChanged(Editable s) {
                label = s.toString();
                sp.edit().putString("label", label).apply();
            }
        });
        c1.addView(labelEt, new LinearLayout.LayoutParams(MATCH, WRAP));
        TextView note = text("Alarms are named \"" + cleanLabel(label) + " 1\", \""
            + cleanLabel(label) + " 2\" and so on.", 13, GRAY, false);
        note.setPadding(0, dp(10), 0, 0);
        c1.addView(note);
        body.addView(c1);

        LinearLayout c2 = card();
        c2.addView(caption("How many alarms"));
        LinearLayout r1 = new LinearLayout(this);
        r1.setOrientation(LinearLayout.HORIZONTAL);
        for (int v : COUNTS) {
            r1.addView(chip(String.valueOf(v), count == v, x -> {
                count = v;
                sp.edit().putInt("count", v).apply();
                render();
            }), rightMargin(WRAP, WRAP));
        }
        c2.addView(r1);
        body.addView(c2);

        LinearLayout c3 = card();
        c3.addView(caption("Gap between alarms (minutes)"));
        LinearLayout r2 = new LinearLayout(this);
        r2.setOrientation(LinearLayout.HORIZONTAL);
        for (int v : GAPS) {
            r2.addView(chip(String.valueOf(v), gap == v, x -> {
                gap = v;
                sp.edit().putInt("gap", v).apply();
                render();
            }), rightMargin(WRAP, WRAP));
        }
        c3.addView(r2);
        TextView note2 = text("The first alarm rings at your start time and the last one "
            + ((count - 1) * gap) + " minutes later.", 13, GRAY, false);
        note2.setPadding(0, dp(12), 0, 0);
        c3.addView(note2);
        body.addView(c3);
    }

    private View miniPlayer() {
        String[] hs = hist();
        if (hs.length == 0) return null;
        final Entry en = parseEntry(hs[0]);
        if (en == null) return null;

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{0xFF7A2A3D, 0xFF3A1822});
        g.setCornerRadius(dp(18));
        bar.setBackground(g);
        bar.setPadding(dp(10), dp(10), dp(14), dp(10));
        bar.setOnClickListener(v -> {
            showText("Setting alarms...");
            launch(en.mode, en.a, en.b, en.c, en.g, en.lab);
        });

        int[] cp = TILE[1];
        String tt = en.mode.equals("M") ? fmtHM(en.a) : fmtClock(en.a * 60 + en.b).split(" ")[0];
        TextView tile = text(tt.replace(" ", "\n"), 12, WHITE, true);
        tile.setGravity(Gravity.CENTER);
        tile.setBackground(grad(cp[0], cp[1], 10));
        bar.addView(tile, new LinearLayout.LayoutParams(dp(46), dp(46)));

        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(dp(12), 0, dp(8), 0);
        TextView t1 = text("Repeat last", 15, WHITE, true);
        String when = en.mode.equals("M") ? titleAfter(en.a) : fmtClock(en.a * 60 + en.b);
        TextView t2 = text(when + " \u00B7 " + en.c + " \u00D7 " + en.g + " min", 13, 0xFFE0C0C6, false);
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
        bar.setPadding(0, dp(10), 0, dp(10));
        String[] names = {"Home", "Custom", "Setup"};
        int[] icons = {R.drawable.ic_home, R.drawable.ic_time, R.drawable.ic_tune};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            int col = tab == i ? GREEN : GRAY;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            ImageView iv = new ImageView(this);
            iv.setImageResource(icons[i]);
            iv.setColorFilter(col);
            item.addView(iv, new LinearLayout.LayoutParams(dp(26), dp(26)));
            TextView tv = medium(names[i], 11, col);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(0, dp(3), 0, 0);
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
        if (mode.equals("H")) {
            mode = "M";
            a = a * 60;
        }
        String lab = cleanLabel(rawLabel);
        addHistory(mode + "|" + a + "|" + b + "|" + cnt + "|" + gp + "|" + lab);
        long base;
        if (mode.equals("M")) {
            base = System.currentTimeMillis() + a * 60000L;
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
                finishAndRemoveTask();
            }
        }, t + 500L);
    }
}
