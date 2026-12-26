package com.nokia.launcher;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HomeActivity extends Activity {
    private static class AppEntry {
        String label;
        String pkg;
        String cls;
        Drawable icon;
    }

    private static final String PREFS = "nokia_launcher_prefs";
    private static final String[] THEME_NAMES = {
        "Banana Yellow", "Matrix Green", "Lineage Cyan", "Coral Red", "Monochrome", "Light Mode"
    };
    private static final int[] BG_COLORS = {
        0xFF0E0E10, 0xFF071109, 0xFF0A1116, 0xFF130B0B, 0xFF000000, 0xFFF2F2F2
    };
    private static final int[] BAR_COLORS = {
        0xFF1C1C20, 0xFF0E2213, 0xFF13222B, 0xFF241414, 0xFF161616, 0xFFE0E0E0
    };
    private static final int[] ACCENT_COLORS = {
        0xFFFFD600, 0xFF00E676, 0xFF16B5D8, 0xFFFF5252, 0xFFFFFFFF, 0xFFC49000
    };
    private static final int[] TEXT_COLORS = {
        0xFFFFFFFF, 0xFFD8FFE2, 0xFFE8F7FA, 0xFFFFECEC, 0xFFFFFFFF, 0xFF111111
    };
    private static final int[] SIM_COLORS = {
        0xFFB8E986, 0xFF69F0AE, 0xFF80DEEA, 0xFFFFAB91, 0xFFCCCCCC, 0xFF2E7D32
    };
    private static final int[] SUB_COLORS = {
        0xFFAAAAAA, 0xFF6FA87C, 0xFF7FA6B5, 0xFFB58888, 0xFF999999, 0xFF555555
    };

    private static final String[] CLOCK_SIZES = { "Small", "Medium", "Large" };
    private static final float[] CLOCK_SP = { 32f, 40f, 50f };

    private static final String[] TEXT_SIZES = { "Compact", "Normal", "Large" };
    private static final float[] INFO_SP = { 10f, 11.5f, 13.5f };
    private static final float[] LIST_SP = { 12f, 14f, 16f };
    private static final int[] ICON_PX = { 22, 28, 34 };

    private static final int MODE_HOME = 0;
    private static final int MODE_MENU = 1;
    private static final int MODE_SETTINGS = 2;
    private static final int MODE_PICK_APP = 3;

    private SharedPreferences prefs;
    private LinearLayout root;
    private LinearLayout homeView;
    private LinearLayout menuView;
    private LinearLayout settingsView;
    private TextView menuTitle;
    private TextView settingsTitle;
    private TextView clockView;
    private TextView dateView;
    private TextView battView;
    private TextView simView;
    private TextView hintsView;
    private ListView appList;
    private ListView settingsList;

    private final List<AppEntry> apps = new ArrayList<AppEntry>();
    private BaseAdapter appAdapter;
    private BaseAdapter settingsAdapter;

    private int mode = MODE_HOME;
    private String pickingDir = null; // "left", "right", "up", "down"

    private final Handler handler = new Handler();
    private final Runnable statusTick = new Runnable() {
        @Override public void run() {
            updateClock();
            updateSimStatus();
            handler.postDelayed(this, 5000);
        }
    };

    private final BroadcastReceiver battRecv = new BroadcastReceiver() {
        @Override public void onReceive(Context ctx, Intent i) {
            int lvl = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            int pct = (scale > 0 && lvl >= 0) ? (lvl * 100 / scale) : 0;
            boolean chg = (st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL);
            battView.setText("BAT " + pct + "%" + (chg ? " +" : ""));
        }
    };

    private int themeIdx() { return Math.max(0, Math.min(THEME_NAMES.length - 1, prefs.getInt("theme", 0))); }
    private int clockIdx() { return Math.max(0, Math.min(CLOCK_SIZES.length - 1, prefs.getInt("clock_size", 1))); }
    private int textIdx()  { return Math.max(0, Math.min(TEXT_SIZES.length - 1, prefs.getInt("text_size", 1))); }
    private boolean showHints() { return prefs.getBoolean("show_hints", true); }

    private static String getProp(String key) {
        try {
            Class<?> sp = Class.forName("android.os.SystemProperties");
            Method m = sp.getMethod("get", String.class, String.class);
            String v = (String) m.invoke(null, key, "");
            return v != null ? v.trim() : "";
        } catch (Exception e) {
            return "";
        }
    }

    private static String part(String[] arr, int idx) {
        return (arr != null && idx < arr.length) ? arr[idx].trim() : "";
    }

    private static String shortNet(String raw) {
        if (raw == null || raw.length() == 0 || "Unknown".equalsIgnoreCase(raw)) return "";
        String u = raw.toUpperCase(Locale.US);
        if (u.contains("LTE")) return "4G";
        if (u.contains("HSPA") || u.contains("UMTS")) return "3G";
        if (u.contains("EDGE") || u.contains("GPRS") || u.contains("GSM")) return "2G";
        return raw;
    }

    private void updateSimStatus() {
        String[] states = getProp("gsm.sim.state").split(",", -1);
        String[] ops    = getProp("gsm.operator.alpha").split(",", -1);
        String[] nets   = getProp("gsm.network.type").split(",", -1);
        boolean volte   = "true".equalsIgnoreCase(getProp("net.lte.volte_call_capable"));

        int slots = Math.max(states.length, ops.length);
        if (slots < 1) slots = 1;
        if (slots > 2) slots = 2;

        StringBuilder sb = new StringBuilder();
        int activeCount = 0;
        for (int i = 0; i < slots; i++) {
            String st = part(states, i);
            String op = part(ops, i);
            String net = shortNet(part(nets, i));
            boolean present = !"ABSENT".equalsIgnoreCase(st) && !"UNKNOWN".equalsIgnoreCase(st) && st.length() > 0;
            if (!present && op.length() == 0) continue;

            activeCount++;
            if (sb.length() > 0) sb.append("\n");
            sb.append("SIM").append(i + 1).append(": ");
            if ("PIN_REQUIRED".equalsIgnoreCase(st)) sb.append("PIN locked");
            else if ("PUK_REQUIRED".equalsIgnoreCase(st)) sb.append("PUK locked");
            else if (op.length() > 0) {
                sb.append(op);
                if (net.length() > 0) sb.append(" ").append(net);
                if (i == 0 && volte) sb.append(" VoLTE");
            } else if ("READY".equalsIgnoreCase(st)) sb.append("Searching...");
            else sb.append(st);
        }
        int ti = themeIdx();
        if (activeCount == 0) {
            simView.setText("No SIM");
            simView.setTextColor(SUB_COLORS[ti]);
        } else {
            simView.setText(sb.toString());
            simView.setTextColor(SIM_COLORS[ti]);
        }
    }

    private String getShortcutLabel(String dir, String fallback) {
        String lbl = prefs.getString("sc_" + dir + "_label", null);
        return (lbl != null && lbl.length() > 0) ? lbl : fallback;
    }

    private void launchShortcut(String dir) {
        String pkg = prefs.getString("sc_" + dir + "_pkg", null);
        String cls = prefs.getString("sc_" + dir + "_cls", null);
        if (pkg != null && cls != null && pkg.length() > 0) {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.addCategory(Intent.CATEGORY_LAUNCHER);
            i.setComponent(new ComponentName(pkg, cls));
            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            try { startActivity(i); return; } catch (Exception ignored) {}
        }
        // Defaults if not customized yet
        try {
            if ("left".equals(dir)) {
                Intent i = getPackageManager().getLaunchIntentForPackage("com.android.messaging");
                if (i != null) startActivity(i);
            } else if ("right".equals(dir)) {
                startActivity(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA));
            } else if ("up".equals(dir)) {
                startActivity(new Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI));
            } else if ("down".equals(dir)) {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            }
        } catch (Exception ignored) {}
    }

    private String shortName(String s) {
        return s.length() > 7 ? s.substring(0, 7) : s;
    }

    private void applyThemeAndSizes() {
        int ti = themeIdx();
        int ci = clockIdx();
        int si = textIdx();

        root.setBackgroundColor(BG_COLORS[ti]);
        battView.setTextColor(ACCENT_COLORS[ti]);
        battView.setTextSize(INFO_SP[si] + 0.5f);
        simView.setTextSize(INFO_SP[si]);
        clockView.setTextColor(TEXT_COLORS[ti]);
        clockView.setTextSize(CLOCK_SP[ci]);
        dateView.setTextColor(ACCENT_COLORS[ti]);
        dateView.setTextSize(INFO_SP[si] + 1.5f);

        hintsView.setTextColor(SUB_COLORS[ti]);
        hintsView.setTextSize(Math.max(9.5f, INFO_SP[si] - 0.5f));
        hintsView.setVisibility(showHints() ? View.VISIBLE : View.GONE);
        String l = shortName(getShortcutLabel("left", "SMS"));
        String r = shortName(getShortcutLabel("right", "Cam"));
        String u = shortName(getShortcutLabel("up", "Contacts"));
        String d = shortName(getShortcutLabel("down", "Settings"));
        hintsView.setText("OK:Apps  0-9:Dial  #:Style\nL:" + l + " R:" + r + " U:" + u + " D:" + d);

        menuTitle.setTextColor(ACCENT_COLORS[ti]);
        menuTitle.setBackgroundColor(BAR_COLORS[ti]);
        settingsTitle.setTextColor(ACCENT_COLORS[ti]);
        settingsTitle.setBackgroundColor(BAR_COLORS[ti]);

        updateSimStatus();
        if (appAdapter != null) appAdapter.notifyDataSetChanged();
        if (settingsAdapter != null) settingsAdapter.notifyDataSetChanged();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        // --- HOME VIEW ---
        homeView = new LinearLayout(this);
        homeView.setOrientation(LinearLayout.VERTICAL);
        homeView.setGravity(Gravity.CENTER_HORIZONTAL);
        homeView.setPadding(10, 8, 10, 8);

        battView = new TextView(this);
        battView.setTypeface(null, Typeface.BOLD);
        battView.setGravity(Gravity.RIGHT);
        homeView.addView(battView, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        simView = new TextView(this);
        simView.setGravity(Gravity.LEFT);
        simView.setLineSpacing(1f, 1.1f);
        simView.setPadding(0, 2, 0, 2);
        homeView.addView(simView, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout centerBox = new LinearLayout(this);
        centerBox.setOrientation(LinearLayout.VERTICAL);
        centerBox.setGravity(Gravity.CENTER);

        clockView = new TextView(this);
        clockView.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        clockView.setGravity(Gravity.CENTER);
        centerBox.addView(clockView);

        dateView = new TextView(this);
        dateView.setGravity(Gravity.CENTER);
        centerBox.addView(dateView);

        homeView.addView(centerBox, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f));

        hintsView = new TextView(this);
        hintsView.setGravity(Gravity.CENTER);
        hintsView.setLineSpacing(2f, 1.1f);
        homeView.addView(hintsView);

        // --- APP MENU VIEW (also used as shortcut app picker) ---
        menuView = new LinearLayout(this);
        menuView.setOrientation(LinearLayout.VERTICAL);
        menuView.setVisibility(View.GONE);

        menuTitle = new TextView(this);
        menuTitle.setText("APPS");
        menuTitle.setTextSize(13);
        menuTitle.setTypeface(null, Typeface.BOLD);
        menuTitle.setPadding(10, 6, 10, 6);
        menuView.addView(menuTitle);

        appList = new ListView(this);
        appList.setDividerHeight(1);
        appList.setItemsCanFocus(false);
        appList.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> p, View v, int pos, long id) {
                if (pos < 0 || pos >= apps.size()) return;
                AppEntry e = apps.get(pos);
                if (mode == MODE_PICK_APP && pickingDir != null) {
                    prefs.edit()
                        .putString("sc_" + pickingDir + "_pkg", e.pkg)
                        .putString("sc_" + pickingDir + "_cls", e.cls)
                        .putString("sc_" + pickingDir + "_label", e.label)
                        .apply();
                    pickingDir = null;
                    applyThemeAndSizes();
                    showSettings();
                    return;
                }
                Intent launch = new Intent(Intent.ACTION_MAIN);
                launch.addCategory(Intent.CATEGORY_LAUNCHER);
                launch.setComponent(new ComponentName(e.pkg, e.cls));
                launch.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                try { startActivity(launch); } catch (Exception ignored) {}
            }
        });
        menuView.addView(appList, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f));

        // --- LAUNCHER SETTINGS VIEW ---
        settingsView = new LinearLayout(this);
        settingsView.setOrientation(LinearLayout.VERTICAL);
        settingsView.setVisibility(View.GONE);

        settingsTitle = new TextView(this);
        settingsTitle.setText("LAUNCHER SETTINGS");
        settingsTitle.setTextSize(13);
        settingsTitle.setTypeface(null, Typeface.BOLD);
        settingsTitle.setPadding(10, 6, 10, 6);
        settingsView.addView(settingsTitle);

        settingsList = new ListView(this);
        settingsList.setDividerHeight(1);
        settingsList.setItemsCanFocus(false);
        settingsAdapter = new BaseAdapter() {
            @Override public int getCount() { return 8; }
            @Override public Object getItem(int i) { return i; }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View convert, ViewGroup parent) {
                LinearLayout row = (convert != null) ? (LinearLayout) convert : new LinearLayout(HomeActivity.this);
                TextView t1, t2;
                if (convert == null) {
                    row.setOrientation(LinearLayout.VERTICAL);
                    row.setPadding(10, 7, 10, 7);
                    t1 = new TextView(HomeActivity.this);
                    t1.setTypeface(null, Typeface.BOLD);
                    t2 = new TextView(HomeActivity.this);
                    row.addView(t1);
                    row.addView(t2);
                } else {
                    t1 = (TextView) row.getChildAt(0);
                    t2 = (TextView) row.getChildAt(1);
                }
                int ti = themeIdx();
                int si = textIdx();
                t1.setTextColor(TEXT_COLORS[ti]);
                t1.setTextSize(LIST_SP[si]);
                t2.setTextColor(ACCENT_COLORS[ti]);
                t2.setTextSize(INFO_SP[si]);
                switch (i) {
                    case 0: t1.setText("Color Theme"); t2.setText(THEME_NAMES[themeIdx()]); break;
                    case 1: t1.setText("Clock Size"); t2.setText(CLOCK_SIZES[clockIdx()]); break;
                    case 2: t1.setText("Text & Icon Size"); t2.setText(TEXT_SIZES[textIdx()]); break;
                    case 3: t1.setText("Show Shortcut Hints"); t2.setText(showHints() ? "On" : "Off"); break;
                    case 4: t1.setText("D-Pad Left Shortcut"); t2.setText(getShortcutLabel("left", "Messaging")); break;
                    case 5: t1.setText("D-Pad Right Shortcut"); t2.setText(getShortcutLabel("right", "Camera")); break;
                    case 6: t1.setText("D-Pad Up Shortcut"); t2.setText(getShortcutLabel("up", "Contacts")); break;
                    case 7: t1.setText("D-Pad Down Shortcut"); t2.setText(getShortcutLabel("down", "Settings")); break;
                }
                return row;
            }
        };
        settingsList.setAdapter(settingsAdapter);
        settingsList.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> p, View v, int pos, long id) {
                switch (pos) {
                    case 0:
                        prefs.edit().putInt("theme", (themeIdx() + 1) % THEME_NAMES.length).apply();
                        applyThemeAndSizes();
                        break;
                    case 1:
                        prefs.edit().putInt("clock_size", (clockIdx() + 1) % CLOCK_SIZES.length).apply();
                        applyThemeAndSizes();
                        break;
                    case 2:
                        prefs.edit().putInt("text_size", (textIdx() + 1) % TEXT_SIZES.length).apply();
                        applyThemeAndSizes();
                        break;
                    case 3:
                        prefs.edit().putBoolean("show_hints", !showHints()).apply();
                        applyThemeAndSizes();
                        break;
                    case 4: showAppPicker("left", "PICK LEFT APP"); break;
                    case 5: showAppPicker("right", "PICK RIGHT APP"); break;
                    case 6: showAppPicker("up", "PICK UP APP"); break;
                    case 7: showAppPicker("down", "PICK DOWN APP"); break;
                }
            }
        });
        settingsView.addView(settingsList, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f));

        root.addView(homeView, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
        root.addView(menuView, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
        root.addView(settingsView, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));

        setContentView(root);
        loadApps();
        applyThemeAndSizes();
        updateClock();
    }

    @Override
    protected void onResume() {
        super.onResume();
        registerReceiver(battRecv, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        loadApps();
        applyThemeAndSizes();
        updateClock();
        handler.postDelayed(statusTick, 5000);
        showHome();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(statusTick);
        try { unregisterReceiver(battRecv); } catch (Exception ignored) {}
    }

    private void updateClock() {
        Date now = new Date();
        clockView.setText(new SimpleDateFormat("HH:mm", Locale.getDefault()).format(now));
        dateView.setText(new SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(now));
    }

    private void showHome() {
        mode = MODE_HOME;
        pickingDir = null;
        menuView.setVisibility(View.GONE);
        settingsView.setVisibility(View.GONE);
        homeView.setVisibility(View.VISIBLE);
    }

    private void showMenu() {
        mode = MODE_MENU;
        pickingDir = null;
        menuTitle.setText("APPS  (# = Settings)");
        homeView.setVisibility(View.GONE);
        settingsView.setVisibility(View.GONE);
        menuView.setVisibility(View.VISIBLE);
        appList.requestFocus();
        if (apps.size() > 0 && appList.getSelectedItemPosition() < 0) appList.setSelection(0);
    }

    private void showSettings() {
        mode = MODE_SETTINGS;
        pickingDir = null;
        homeView.setVisibility(View.GONE);
        menuView.setVisibility(View.GONE);
        settingsView.setVisibility(View.VISIBLE);
        settingsList.requestFocus();
        if (settingsList.getSelectedItemPosition() < 0) settingsList.setSelection(0);
    }

    private void showAppPicker(String dir, String title) {
        mode = MODE_PICK_APP;
        pickingDir = dir;
        menuTitle.setText(title);
        homeView.setVisibility(View.GONE);
        settingsView.setVisibility(View.GONE);
        menuView.setVisibility(View.VISIBLE);
        appList.requestFocus();
        appList.setSelection(0);
    }

    private void loadApps() {
        apps.clear();
        PackageManager pm = getPackageManager();
        Intent q = new Intent(Intent.ACTION_MAIN, null);
        q.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> list = pm.queryIntentActivities(q, 0);
        for (ResolveInfo ri : list) {
            if ("com.nokia.launcher".equals(ri.activityInfo.packageName)) continue;
            AppEntry e = new AppEntry();
            e.label = ri.loadLabel(pm).toString();
            e.pkg = ri.activityInfo.packageName;
            e.cls = ri.activityInfo.name;
            e.icon = ri.loadIcon(pm);
            apps.add(e);
        }
        Collections.sort(apps, new Comparator<AppEntry>() {
            @Override public int compare(AppEntry a, AppEntry b) {
                return a.label.compareToIgnoreCase(b.label);
            }
        });
        if (appAdapter == null) {
            appAdapter = new BaseAdapter() {
                @Override public int getCount() { return apps.size(); }
                @Override public Object getItem(int i) { return apps.get(i); }
                @Override public long getItemId(int i) { return i; }
                @Override public View getView(int i, View convert, ViewGroup parent) {
                    LinearLayout row;
                    ImageView iv;
                    TextView tv;
                    int ti = themeIdx();
                    int si = textIdx();
                    int px = ICON_PX[si];
                    if (convert == null) {
                        row = new LinearLayout(HomeActivity.this);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.setGravity(Gravity.CENTER_VERTICAL);
                        row.setPadding(8, 6, 8, 6);
                        iv = new ImageView(HomeActivity.this);
                        row.addView(iv, new LinearLayout.LayoutParams(px, px));
                        tv = new TextView(HomeActivity.this);
                        tv.setPadding(10, 0, 0, 0);
                        row.addView(tv);
                    } else {
                        row = (LinearLayout) convert;
                        iv = (ImageView) row.getChildAt(0);
                        tv = (TextView) row.getChildAt(1);
                        ViewGroup.LayoutParams lp = iv.getLayoutParams();
                        lp.width = px;
                        lp.height = px;
                        iv.setLayoutParams(lp);
                    }
                    AppEntry e = apps.get(i);
                    iv.setImageDrawable(e.icon);
                    tv.setText(e.label);
                    tv.setTextColor(TEXT_COLORS[ti]);
                    tv.setTextSize(LIST_SP[si]);
                    return row;
                }
            };
            appList.setAdapter(appAdapter);
        } else {
            appAdapter.notifyDataSetChanged();
        }
    }

    private void openDialWith(String digit) {
        Intent i = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(digit)));
        i.setClassName("com.nokia.dialer", "com.nokia.dialer.DialerActivity");
        try { startActivity(i); } catch (Exception e) {
            try { startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(digit)))); } catch (Exception ignored) {}
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (mode == MODE_PICK_APP) {
            if (keyCode == KeyEvent.KEYCODE_BACK) { showSettings(); return true; }
            return super.onKeyDown(keyCode, event);
        }
        if (mode == MODE_SETTINGS) {
            if (keyCode == KeyEvent.KEYCODE_BACK) { showHome(); return true; }
            return super.onKeyDown(keyCode, event);
        }
        if (mode == MODE_MENU) {
            if (keyCode == KeyEvent.KEYCODE_BACK) { showHome(); return true; }
            if (keyCode == KeyEvent.KEYCODE_POUND && event.getRepeatCount() == 0) { showSettings(); return true; }
            return super.onKeyDown(keyCode, event);
        }
        // MODE_HOME
        if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
            showMenu(); return true;
        }
        if (keyCode == KeyEvent.KEYCODE_POUND && event.getRepeatCount() == 0) {
            showSettings(); return true;
        }
        if (keyCode == KeyEvent.KEYCODE_CALL) {
            openDialWith(""); return true;
        }
        if (keyCode >= KeyEvent.KEYCODE_0 && keyCode <= KeyEvent.KEYCODE_9) {
            openDialWith(String.valueOf(keyCode - KeyEvent.KEYCODE_0)); return true;
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT)  { launchShortcut("left"); return true; }
        if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) { launchShortcut("right"); return true; }
        if (keyCode == KeyEvent.KEYCODE_DPAD_UP)    { launchShortcut("up"); return true; }
        if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN)  { launchShortcut("down"); return true; }
        if (keyCode == KeyEvent.KEYCODE_BACK)       { return true; }
        return super.onKeyDown(keyCode, event);
    }
}
