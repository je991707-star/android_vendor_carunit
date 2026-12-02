package org.gtelwifi.carhome;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.format.Formatter;
import android.view.View;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

/** Two-pane car settings: big toggles and capsule sliders for what drivers change daily,
 *  with links into stock Settings for the rest. */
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

    private ScrollView mScroll;
    private Switch mSwHotspot, mSwWifi, mSwBluetooth, mSwRotate;
    private TextView mHotspotSub, mWifiSub, mBluetoothSub, mRotateSub;
    private TextView mBrightValue, mVolumeValue, mMute;
    private TextView mInfoModel, mInfoBattery, mInfoMemory, mInfoDiplay;
    private SeekBar mBrightness, mVolume;
    private Intent mBatteryIntent;

    private final BroadcastReceiver mStatusReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (Intent.ACTION_BATTERY_CHANGED.equals(intent.getAction())) {
                mBatteryIntent = intent;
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
        mHotspotSub = findViewById(R.id.hotspot_sub);
        mWifiSub = findViewById(R.id.wifi_sub);
        mBluetoothSub = findViewById(R.id.bluetooth_sub);
        mRotateSub = findViewById(R.id.rotate_sub);
        mBrightValue = findViewById(R.id.brightness_value);
        mVolumeValue = findViewById(R.id.volume_value);
        mMute = findViewById(R.id.btn_mute);
        mInfoModel = findViewById(R.id.info_model);
        mInfoBattery = findViewById(R.id.info_battery);
        mInfoMemory = findViewById(R.id.info_memory);
        mInfoDiplay = findViewById(R.id.info_diplay);

        mBrightness = Car.bindBrightness(this, findViewById(R.id.settings_brightness),
                v -> showBrightness(v));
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
        registerReceiver(mStatusReceiver, Car.statusFilter());
        updateStatus();
    }

    @Override
    protected void onPause() {
        super.onPause();
        unregisterReceiver(mStatusReceiver);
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
    }

    private void showBrightness(int value) {
        mBrightValue.setText(getString(R.string.percent,
                Car.percent(value, Car.BRIGHTNESS_MAX)));
    }

    private void updateStatus() {
        boolean apOn = Car.apOn(this);
        String ssid = apOn ? Car.apSsid(this) : null;
        mSwHotspot.setChecked(apOn);
        mHotspotSub.setText(ssid != null
                ? getString(R.string.state_with_name, Car.apText(this), ssid) : Car.apText(this));

        String wifiSsid = Car.wifiSsid(this);
        mSwWifi.setChecked(Car.wifiOn(this));
        mWifiSub.setText(wifiSsid != null && !wifiSsid.isEmpty()
                ? getString(R.string.state_with_name, Car.wifiText(this), wifiSsid)
                : Car.wifiText(this));

        mSwBluetooth.setChecked(Car.btOn(this));
        mBluetoothSub.setText(Car.btText(this));

        int brightness = Car.brightness(this);
        mBrightness.setProgress(brightness);
        showBrightness(brightness);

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

    private void open(Intent intent) {
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.not_available, Toast.LENGTH_SHORT).show();
        }
    }

    // android:onClick handlers from settings.xml. Switches are display-only; the whole row
    // is the 72dp touch target and the receiver confirms the real state.

    public void back(View v) {
        finish();
    }

    public void toggleHotspot(View v) {
        boolean on = !mSwHotspot.isChecked();
        mSwHotspot.setChecked(on);
        Car.setHotspot(this, on);
    }

    public void toggleWifi(View v) {
        boolean on = !mSwWifi.isChecked();
        mSwWifi.setChecked(on);
        Car.setWifi(this, on);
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

    public void brightnessNight(View v) { setBrightnessPercent(15); }
    public void brightnessNormal(View v) { setBrightnessPercent(55); }
    public void brightnessDay(View v) { setBrightnessPercent(100); }

    private void setBrightnessPercent(int percent) {
        Car.setBrightness(this, Car.BRIGHTNESS_MAX * percent / 100);
        updateStatus();
    }

    public void openHotspotSettings(View v) {
        open(new Intent("com.android.settings.WIFI_TETHER_SETTINGS"));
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
