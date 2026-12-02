package org.gtelwifi.carhome;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiConfiguration;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.text.InputType;
import android.text.TextUtils;
import android.text.format.Formatter;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Two-pane car settings: handles daily head-unit adjustments (hotspot SSID/password, Wi-Fi list,
 *  paired Bluetooth devices, brightness, sleep timeout, 180° flip, volume, 24h clock) inline,
 *  with a clean side entry into stock Settings for advanced options. */
public class CarSettingsActivity extends Activity {
    static final String EXTRA_TAB = "tab";
    static final int TAB_NETWORK = 0;
    static final int TAB_BLUETOOTH = 1;
    static final int TAB_DISPLAY = 2;
    static final int TAB_SOUND = 3;
    static final int TAB_SYSTEM = 4;

    private static final int[] NAV = {
            R.id.nav_network, R.id.nav_bluetooth, R.id.nav_display, R.id.nav_sound, R.id.nav_system};
    private static final int[] PAGES = {
            R.id.page_network, R.id.page_bluetooth, R.id.page_display, R.id.page_sound,
            R.id.page_system};

    private static final int MAX_WIFI_ROWS = 8;

    private final Handler mHandler = new Handler();
    private ScrollView mScroll;
    private Switch mSwHotspot, mSwWifi, mSwBluetooth, mSwRotate, mSw24h;
    private TextView mHotspotSub, mApSsidVal, mApPassVal, mWifiSub, mBluetoothSub;
    private TextView mRotateSub, mClockFormatSub;
    private TextView mBrightValue, mVolumeValue, mMute;
    private TextView mBtnBrightNight, mBtnBrightNormal, mBtnBrightDay;
    private TextView mBtnTimeout1m, mBtnTimeout5m, mBtnTimeout30m, mBtnTimeoutNever;
    private TextView mInfoModel, mInfoBattery, mInfoMemory, mInfoDiplay;
    private View mWifiListSection, mBtPairedSection;
    private LinearLayout mWifiList, mBtPairedList;
    private SeekBar mBrightness, mVolume;
    private Intent mBatteryIntent;
    private boolean mScanning;

    private final BroadcastReceiver mStatusReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (Intent.ACTION_BATTERY_CHANGED.equals(action)) {
                mBatteryIntent = intent;
            } else if (WifiManager.SCAN_RESULTS_AVAILABLE_ACTION.equals(action)) {
                mScanning = false;
            }
            updateStatus();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.settings);

        mScroll = findViewById(R.id.settings_scroll);
        mSwHotspot = findViewById(R.id.sw_hotspot);
        mSwWifi = findViewById(R.id.sw_wifi);
        mSwBluetooth = findViewById(R.id.sw_bluetooth);
        mSwRotate = findViewById(R.id.sw_rotate);
        mSw24h = findViewById(R.id.sw_24h);
        mHotspotSub = findViewById(R.id.hotspot_sub);
        mApSsidVal = findViewById(R.id.ap_ssid_value);
        mApPassVal = findViewById(R.id.ap_pass_value);
        mWifiSub = findViewById(R.id.wifi_sub);
        mBluetoothSub = findViewById(R.id.bluetooth_sub);
        mRotateSub = findViewById(R.id.rotate_sub);
        mClockFormatSub = findViewById(R.id.clock_format_sub);
        mBrightValue = findViewById(R.id.brightness_value);
        mVolumeValue = findViewById(R.id.volume_value);
        mMute = findViewById(R.id.btn_mute);
        mBtnBrightNight = findViewById(R.id.btn_bright_night);
        mBtnBrightNormal = findViewById(R.id.btn_bright_normal);
        mBtnBrightDay = findViewById(R.id.btn_bright_day);
        mBtnTimeout1m = findViewById(R.id.btn_timeout_1m);
        mBtnTimeout5m = findViewById(R.id.btn_timeout_5m);
        mBtnTimeout30m = findViewById(R.id.btn_timeout_30m);
        mBtnTimeoutNever = findViewById(R.id.btn_timeout_never);
        mWifiListSection = findViewById(R.id.wifi_list_section);
        mWifiList = findViewById(R.id.wifi_list);
        mBtPairedSection = findViewById(R.id.bt_paired_section);
        mBtPairedList = findViewById(R.id.bt_paired_list);
        mInfoModel = findViewById(R.id.info_model);
        mInfoBattery = findViewById(R.id.info_battery);
        mInfoMemory = findViewById(R.id.info_memory);
        mInfoDiplay = findViewById(R.id.info_diplay);

        mBrightness = Car.bindBrightness(this, findViewById(R.id.settings_brightness), v -> {
            showBrightness(v);
            updateBrightnessPills(v);
        });
        mVolume = Car.bindVolume(this, findViewById(R.id.settings_volume), v -> updateStatus());

        for (int i = 0; i < NAV.length; i++) {
            final int tab = i;
            findViewById(NAV[i]).setOnClickListener(v -> showTab(tab));
        }
        showTab(getIntent().getIntExtra(EXTRA_TAB, TAB_NETWORK));
    }

    @Override
    protected void onResume() {
        super.onResume();
        Car.immersive(this);
        IntentFilter filter = Car.statusFilter();
        filter.addAction(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION);
        registerReceiver(mStatusReceiver, filter);
        if (Car.wifiOn(this)) {
            triggerWifiScan();
        }
        updateStatus();
    }

    @Override
    protected void onPause() {
        super.onPause();
        unregisterReceiver(mStatusReceiver);
        mHandler.removeCallbacksAndMessages(null);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) Car.immersive(this);
    }

    private void showTab(int tab) {
        for (int i = 0; i < NAV.length; i++) {
            findViewById(NAV[i]).setSelected(i == tab);
            findViewById(PAGES[i]).setVisibility(i == tab ? View.VISIBLE : View.GONE);
        }
        mScroll.scrollTo(0, 0);
        if (tab == TAB_NETWORK && Car.wifiOn(this)) {
            triggerWifiScan();
        }
    }

    private void showBrightness(int value) {
        mBrightValue.setText(getString(R.string.percent,
                Car.percent(value, Car.BRIGHTNESS_MAX)));
    }

    private void updateBrightnessPills(int value) {
        int pct = Car.percent(value, Car.BRIGHTNESS_MAX);
        mBtnBrightNight.setSelected(pct <= 22);
        mBtnBrightNormal.setSelected(pct >= 45 && pct <= 65);
        mBtnBrightDay.setSelected(pct >= 92);
    }

    private void updateTimeoutPills() {
        int t = Car.screenTimeout(this);
        mBtnTimeout1m.setSelected(t <= Car.TIMEOUT_1M);
        mBtnTimeout5m.setSelected(t > Car.TIMEOUT_1M && t <= Car.TIMEOUT_5M);
        mBtnTimeout30m.setSelected(t > Car.TIMEOUT_5M && t <= Car.TIMEOUT_30M);
        mBtnTimeoutNever.setSelected(t > Car.TIMEOUT_30M);
    }

    private void updateStatus() {
        boolean apOn = Car.apOn(this);
        String apSsid = Car.apSsid(this);
        String apPass = Car.apPassword(this);
        mSwHotspot.setChecked(apOn);
        mHotspotSub.setText(apOn && apSsid != null
                ? getString(R.string.state_with_name, Car.apText(this), apSsid)
                : Car.apText(this));
        mApSsidVal.setText(apSsid != null && !apSsid.isEmpty() ? apSsid : "—");
        mApPassVal.setText(apPass != null && !apPass.isEmpty() ? apPass : getString(R.string.ap_open));

        boolean wifiOn = Car.wifiOn(this);
        String wifiSsid = Car.wifiSsid(this);
        mSwWifi.setChecked(wifiOn);
        mWifiSub.setText(wifiSsid != null && !wifiSsid.isEmpty()
                ? getString(R.string.state_with_name, Car.wifiText(this), wifiSsid)
                : Car.wifiText(this));
        mWifiListSection.setVisibility(wifiOn ? View.VISIBLE : View.GONE);
        if (wifiOn) {
            refreshWifiList(wifiSsid);
        }

        boolean btOn = Car.btOn(this);
        mSwBluetooth.setChecked(btOn);
        mBluetoothSub.setText(Car.btText(this));
        mBtPairedSection.setVisibility(btOn ? View.VISIBLE : View.GONE);
        if (btOn) {
            refreshBluetoothList();
        }

        int brightness = Car.brightness(this);
        mBrightness.setProgress(brightness);
        showBrightness(brightness);
        updateBrightnessPills(brightness);
        updateTimeoutPills();

        AudioManager am = getSystemService(AudioManager.class);
        boolean muted = am.isStreamMute(AudioManager.STREAM_MUSIC);
        int volume = Car.volume(this);
        mVolume.setProgress(volume);
        mVolumeValue.setText(muted ? getString(R.string.muted) : getString(R.string.percent,
                Car.percent(volume, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC))));
        mMute.setText(muted ? R.string.unmute : R.string.mute);
        mMute.setCompoundDrawablesRelativeWithIntrinsicBounds(
                muted ? R.drawable.ic_volume : R.drawable.ic_volume_off, 0, 0, 0);

        boolean flipped = Car.flipped(this);
        mSwRotate.setChecked(flipped);
        mRotateSub.setText(flipped ? R.string.rotate_270 : R.string.rotate_90);

        boolean h24 = Car.is24Hour(this);
        mSw24h.setChecked(h24);
        mClockFormatSub.setText(h24 ? R.string.clock_24h_sub : R.string.clock_12h_sub);

        mInfoModel.setText(Build.MODEL);
        int percent = Car.batteryPercent(mBatteryIntent);
        mInfoBattery.setText(percent < 0 ? "—" : getString(Car.charging(mBatteryIntent)
                ? R.string.percent_charging : R.string.percent, percent));
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        getSystemService(ActivityManager.class).getMemoryInfo(mi);
        mInfoMemory.setText(getString(R.string.memory_value,
                Formatter.formatShortFileSize(this, mi.availMem),
                Formatter.formatShortFileSize(this, mi.totalMem)));
        mInfoDiplay.setText(getPackageManager().getLaunchIntentForPackage(Car.DIPLAY) != null
                ? R.string.installed : R.string.not_available);
    }

    // ---- inline Wi-Fi list

    private void triggerWifiScan() {
        WifiManager wm = getSystemService(WifiManager.class);
        mScanning = true;
        wm.startScan();
    }

    private void refreshWifiList(String connectedSsid) {
        mWifiList.removeAllViews();
        WifiManager wm = getSystemService(WifiManager.class);
        List<ScanResult> raw;
        try {
            raw = wm.getScanResults();
        } catch (SecurityException e) {
            raw = Collections.emptyList();
        }

        Map<String, WifiConfiguration> savedMap = new LinkedHashMap<>();
        try {
            List<WifiConfiguration> saved = wm.getConfiguredNetworks();
            if (saved != null) {
                for (WifiConfiguration cfg : saved) {
                    String s = unquote(cfg.SSID);
                    if (!TextUtils.isEmpty(s)) savedMap.put(s, cfg);
                }
            }
        } catch (SecurityException ignored) {}

        // Deduplicate by SSID, keeping strongest signal.
        Map<String, ScanResult> best = new LinkedHashMap<>();
        if (raw != null) {
            for (ScanResult sr : raw) {
                if (TextUtils.isEmpty(sr.SSID)) continue;
                ScanResult prev = best.get(sr.SSID);
                if (prev == null || sr.level > prev.level) {
                    best.put(sr.SSID, sr);
                }
            }
        }

        List<ScanResult> sorted = new ArrayList<>(best.values());
        Collections.sort(sorted, (a, b) -> {
            boolean ac = a.SSID.equals(connectedSsid);
            boolean bc = b.SSID.equals(connectedSsid);
            if (ac != bc) return ac ? -1 : 1;
            return Integer.compare(b.level, a.level);
        });

        if (sorted.isEmpty()) {
            mWifiList.addView(makeEmptyRow(mScanning ? R.string.wifi_scanning : R.string.wifi_none_found));
            return;
        }

        int count = Math.min(sorted.size(), MAX_WIFI_ROWS);
        for (int i = 0; i < count; i++) {
            ScanResult sr = sorted.get(i);
            boolean connected = sr.SSID.equals(connectedSsid);
            boolean secured = isSecured(sr.capabilities);
            WifiConfiguration savedCfg = savedMap.get(sr.SSID);
            String sub = connected ? getString(R.string.state_connected)
                    : savedCfg != null ? getString(R.string.wifi_saved)
                    : getString(secured ? R.string.wifi_secured : R.string.wifi_open_network);

            mWifiList.addView(makeDeviceRow(
                    R.drawable.ic_wifi,
                    sr.SSID,
                    sub,
                    connected,
                    secured ? R.drawable.ic_lock : 0,
                    v -> onWifiItemClick(sr, connected, savedCfg)));
        }
    }

    private void onWifiItemClick(ScanResult sr, boolean connected, WifiConfiguration savedCfg) {
        WifiManager wm = getSystemService(WifiManager.class);
        if (connected) {
            AlertDialog.Builder b = new AlertDialog.Builder(this,
                    R.style.CarDialog)
                    .setTitle(sr.SSID)
                    .setNegativeButton(R.string.cancel, null)
                    .setNeutralButton(R.string.disconnect, (d, w) -> {
                        wm.disconnect();
                        updateStatus();
                    });
            if (savedCfg != null) {
                b.setPositiveButton(R.string.forget, (d, w) -> {
                    wm.removeNetwork(savedCfg.networkId);
                    wm.saveConfiguration();
                    updateStatus();
                });
            }
            showImmersiveDialog(b.create());
            return;
        }
        if (savedCfg != null) {
            wm.enableNetwork(savedCfg.networkId, true);
            wm.reconnect();
            Toast.makeText(this, R.string.wifi_connecting, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!isSecured(sr.capabilities)) {
            connectWifi(sr.SSID, null);
            return;
        }
        showTextDialog(getString(R.string.wifi_enter_password, sr.SSID), "",
                getString(R.string.ap_pass_hint), true, R.string.connect, pass -> {
                    if (pass.length() < 8) {
                        Toast.makeText(this, R.string.ap_pass_too_short, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    connectWifi(sr.SSID, pass);
                });
    }

    private void connectWifi(String ssid, String password) {
        WifiManager wm = getSystemService(WifiManager.class);
        WifiConfiguration cfg = new WifiConfiguration();
        cfg.SSID = "\"" + ssid + "\"";
        if (password == null) {
            cfg.allowedKeyManagement.set(WifiConfiguration.KeyMgmt.NONE);
        } else {
            cfg.preSharedKey = "\"" + password + "\"";
        }
        int id = wm.addNetwork(cfg);
        if (id != -1) {
            wm.enableNetwork(id, true);
            wm.reconnect();
            Toast.makeText(this, R.string.wifi_connecting, Toast.LENGTH_SHORT).show();
        }
    }

    private static boolean isSecured(String caps) {
        return caps != null && (caps.contains("WPA") || caps.contains("WEP") || caps.contains("EAP"));
    }

    private static String unquote(String s) {
        if (s == null) return "";
        return s.startsWith("\"") && s.endsWith("\"") && s.length() > 1
                ? s.substring(1, s.length() - 1) : s;
    }

    // ---- inline Bluetooth paired list

    private void refreshBluetoothList() {
        mBtPairedList.removeAllViews();
        BluetoothAdapter ba = BluetoothAdapter.getDefaultAdapter();
        Set<BluetoothDevice> bonded = ba != null ? ba.getBondedDevices() : null;
        if (bonded == null || bonded.isEmpty()) {
            mBtPairedList.addView(makeEmptyRow(R.string.bt_no_paired));
            return;
        }
        List<BluetoothDevice> devices = new ArrayList<>(bonded);
        Collections.sort(devices, (a, b) -> {
            boolean ac = a.isConnected();
            boolean bc = b.isConnected();
            if (ac != bc) return ac ? -1 : 1;
            String an = a.getName() != null ? a.getName() : a.getAddress();
            String bn = b.getName() != null ? b.getName() : b.getAddress();
            return an.compareToIgnoreCase(bn);
        });
        for (BluetoothDevice dev : devices) {
            boolean connected = dev.isConnected();
            String name = !TextUtils.isEmpty(dev.getName()) ? dev.getName() : dev.getAddress();
            String sub = getString(connected ? R.string.state_connected : R.string.wifi_saved);
            mBtPairedList.addView(makeDeviceRow(
                    R.drawable.ic_bluetooth, name, sub, connected, R.drawable.ic_chevron,
                    v -> openBluetoothSettings(v)));
        }
    }

    // ---- dynamic row builders

    private View makeDeviceRow(int iconRes, String title, String sub, boolean highlight,
            int endIconRes, View.OnClickListener click) {
        LinearLayout row = new LinearLayout(this);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        row.setMinimumHeight(dp(64));
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(8), dp(12), dp(8));
        row.setBackgroundResource(R.drawable.ripple_capsule);
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(click);

        ImageView icon = new ImageView(this);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(24), dp(24));
        iconLp.setMarginEnd(dp(16));
        icon.setLayoutParams(iconLp);
        icon.setImageResource(iconRes);
        icon.setColorFilter(getColor(highlight ? R.color.accent : R.color.text2));
        row.addView(icon);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        tvTitle.setTextColor(getColor(highlight ? R.color.text : R.color.text));
        tvTitle.setMaxLines(1);
        tvTitle.setEllipsize(TextUtils.TruncateAt.END);
        textCol.addView(tvTitle);

        TextView tvSub = new TextView(this);
        tvSub.setText(sub);
        tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tvSub.setTextColor(getColor(highlight ? R.color.accent : R.color.text2));
        tvSub.setMaxLines(1);
        textCol.addView(tvSub);

        row.addView(textCol);

        if (endIconRes != 0) {
            ImageView end = new ImageView(this);
            end.setLayoutParams(new LinearLayout.LayoutParams(dp(20), dp(20)));
            end.setImageResource(endIconRes);
            end.setColorFilter(getColor(R.color.text2));
            row.addView(end);
        }
        return row;
    }

    private TextView makeEmptyRow(int textRes) {
        TextView tv = new TextView(this);
        tv.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        tv.setPadding(dp(12), dp(14), dp(12), dp(14));
        tv.setText(textRes);
        tv.setTextColor(getColor(R.color.text2));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        return tv;
    }

    // ---- dialogs

    interface TextCallback { void onConfirm(String text); }

    private void showTextDialog(String title, String initial, String hint, boolean password,
            int okRes, TextCallback callback) {
        FrameLayout wrap = new FrameLayout(this);
        wrap.setPadding(dp(24), dp(12), dp(24), dp(4));

        EditText input = new EditText(this);
        input.setText(initial);
        input.setHint(hint);
        input.setSingleLine(true);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        input.setTextColor(getColor(R.color.text));
        input.setHintTextColor(getColor(R.color.text2));
        input.setInputType(InputType.TYPE_CLASS_TEXT
                | (password ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD : 0));
        if (initial != null) input.setSelection(initial.length());
        wrap.addView(input);

        AlertDialog dialog = new AlertDialog.Builder(this,
                R.style.CarDialog)
                .setTitle(title)
                .setView(wrap)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(okRes, (d, w) -> callback.onConfirm(input.getText().toString().trim()))
                .create();
        showImmersiveDialog(dialog);
    }

    private void showImmersiveDialog(AlertDialog dialog) {
        dialog.setOnDismissListener(d -> Car.immersive(this));
        dialog.show();
    }

    private int dp(int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics());
    }

    private void open(Intent intent) {
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.not_available, Toast.LENGTH_SHORT).show();
        }
    }

    // ---- android:onClick handlers from settings.xml

    public void back(View v) {
        finish();
    }

    public void toggleHotspot(View v) {
        boolean on = !mSwHotspot.isChecked();
        mSwHotspot.setChecked(on);
        Car.setHotspot(this, on);
    }

    public void editApSsid(View v) {
        String cur = Car.apSsid(this);
        showTextDialog(getString(R.string.edit_ap_ssid_title), cur != null ? cur : "",
                "", false, R.string.save, ssid -> {
                    if (ssid.isEmpty()) return;
                    applyApConfig(ssid, null);
                });
    }

    public void editApPassword(View v) {
        String cur = Car.apPassword(this);
        showTextDialog(getString(R.string.edit_ap_pass_title), cur != null ? cur : "",
                getString(R.string.ap_pass_hint), true, R.string.save, pass -> {
                    if (pass.length() < 8) {
                        Toast.makeText(this, R.string.ap_pass_too_short, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    applyApConfig(null, pass);
                });
    }

    private void applyApConfig(String ssid, String pass) {
        boolean wasOn = Car.apOn(this);
        if (!Car.setApConfig(this, ssid, pass)) {
            Toast.makeText(this, R.string.hotspot_failed, Toast.LENGTH_SHORT).show();
            return;
        }
        updateStatus();
        if (wasOn) {
            Toast.makeText(this, R.string.ap_saved_restarting, Toast.LENGTH_SHORT).show();
            Car.setHotspot(this, false);
            mHandler.postDelayed(() -> Car.setHotspot(this, true), 1200);
        } else {
            Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show();
        }
    }

    public void toggleWifi(View v) {
        boolean on = !mSwWifi.isChecked();
        mSwWifi.setChecked(on);
        Car.setWifi(this, on);
        if (on) mHandler.postDelayed(this::triggerWifiScan, 1500);
    }

    public void rescanWifi(View v) {
        triggerWifiScan();
        updateStatus();
    }

    public void toggleBluetooth(View v) {
        boolean on = !mSwBluetooth.isChecked();
        mSwBluetooth.setChecked(on);
        Car.setBluetooth(on);
    }

    public void toggleRotate(View v) {
        Car.flip(this);
        updateStatus();
    }

    public void toggleMute(View v) {
        getSystemService(AudioManager.class).adjustStreamVolume(AudioManager.STREAM_MUSIC,
                AudioManager.ADJUST_TOGGLE_MUTE, 0);
        updateStatus();
    }

    public void playTestSound(View v) {
        ToneGenerator tg = new ToneGenerator(AudioManager.STREAM_MUSIC, 80);
        tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 180);
        mHandler.postDelayed(tg::release, 300);
    }

    public void brightnessNight(View v) { setBrightnessPercent(15); }
    public void brightnessNormal(View v) { setBrightnessPercent(55); }
    public void brightnessDay(View v) { setBrightnessPercent(100); }

    private void setBrightnessPercent(int percent) {
        Car.setBrightness(this, Car.BRIGHTNESS_MAX * percent / 100);
        updateStatus();
    }

    public void timeout1m(View v) { setTimeout(Car.TIMEOUT_1M); }
    public void timeout5m(View v) { setTimeout(Car.TIMEOUT_5M); }
    public void timeout30m(View v) { setTimeout(Car.TIMEOUT_30M); }
    public void timeoutNever(View v) { setTimeout(Car.TIMEOUT_NEVER); }

    private void setTimeout(int ms) {
        Car.setScreenTimeout(this, ms);
        updateTimeoutPills();
    }

    public void toggle24Hour(View v) {
        Car.set24Hour(this, !mSw24h.isChecked());
        updateStatus();
    }

    public void openDateSettings(View v) {
        open(new Intent(Settings.ACTION_DATE_SETTINGS));
    }

    public void openWifiSettings(View v) {
        open(new Intent(Settings.ACTION_WIFI_SETTINGS));
    }

    public void openBluetoothSettings(View v) {
        open(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
    }

    public void openAndroidSettings(View v) {
        open(new Intent(Settings.ACTION_SETTINGS));
    }
}
