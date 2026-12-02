package org.gtelwifi.carhome;

import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothProfile;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.wifi.WifiConfiguration;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.net.wifi.WifiSsid;
import android.os.BatteryManager;
import android.provider.Settings;
import android.view.Surface;
import android.view.View;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.Toast;

/** State and controls shared by the home screen and the car settings page. CarHome is a
 *  platform-signed priv-app, so it calls the hidden tethering / soft AP APIs directly. */
final class Car {
    static final String DIPLAY = "com.shihab.diplay";

    private static final int IMMERSIVE = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            | View.SYSTEM_UI_FLAG_FULLSCREEN
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE;

    private Car() {}

    static void immersive(Activity a) {
        a.getWindow().getDecorView().setSystemUiVisibility(IMMERSIVE);
    }

    /** Everything either screen shows; the sticky battery / AP intents arrive on register. */
    static IntentFilter statusFilter() {
        IntentFilter f = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        f.addAction(WifiManager.WIFI_STATE_CHANGED_ACTION);
        f.addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION);
        f.addAction(WifiManager.WIFI_AP_STATE_CHANGED_ACTION);
        f.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        f.addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED);
        f.addAction(AudioManager.VOLUME_CHANGED_ACTION);
        f.addAction(AudioManager.STREAM_MUTE_CHANGED_ACTION);
        return f;
    }

    // ---- battery

    static int batteryPercent(Intent battery) {
        if (battery == null) return -1;
        int level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, 0);
        int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        return scale > 0 ? level * 100 / scale : level;
    }

    static boolean charging(Intent battery) {
        return battery != null && battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
    }

    // ---- Wi-Fi

    static boolean wifiOn(Context c) {
        int s = c.getSystemService(WifiManager.class).getWifiState();
        return s == WifiManager.WIFI_STATE_ENABLED || s == WifiManager.WIFI_STATE_ENABLING;
    }

    /** Connected SSID, or null when not connected (or hidden from us). */
    static String wifiSsid(Context c) {
        WifiInfo info = c.getSystemService(WifiManager.class).getConnectionInfo();
        if (info == null || info.getNetworkId() == -1) return null;
        String ssid = info.getSSID();
        if (ssid == null || WifiSsid.NONE.equals(ssid)) return "";
        return ssid.startsWith("\"") && ssid.endsWith("\"") && ssid.length() > 1
                ? ssid.substring(1, ssid.length() - 1) : ssid;
    }

    static String wifiText(Context c) {
        WifiManager wm = c.getSystemService(WifiManager.class);
        switch (wm.getWifiState()) {
            case WifiManager.WIFI_STATE_ENABLED:
                return c.getString(wifiSsid(c) != null
                        ? R.string.state_connected : R.string.state_not_connected);
            case WifiManager.WIFI_STATE_ENABLING:
                return c.getString(R.string.state_turning_on);
            case WifiManager.WIFI_STATE_DISABLING:
                return c.getString(R.string.state_turning_off);
            default:
                return c.getString(R.string.state_off);
        }
    }

    static void setWifi(Context c, boolean on) {
        c.getSystemService(WifiManager.class).setWifiEnabled(on);
    }

    // ---- hotspot

    static int apState(Context c) {
        return c.getSystemService(WifiManager.class).getWifiApState();
    }

    static boolean apOn(Context c) {
        int s = apState(c);
        return s == WifiManager.WIFI_AP_STATE_ENABLED || s == WifiManager.WIFI_AP_STATE_ENABLING;
    }

    static String apText(Context c) {
        switch (apState(c)) {
            case WifiManager.WIFI_AP_STATE_ENABLED: return c.getString(R.string.state_on);
            case WifiManager.WIFI_AP_STATE_ENABLING: return c.getString(R.string.state_turning_on);
            case WifiManager.WIFI_AP_STATE_DISABLING: return c.getString(R.string.state_turning_off);
            default: return c.getString(R.string.state_off);
        }
    }

    static String apSsid(Context c) {
        try {
            WifiConfiguration conf = c.getSystemService(WifiManager.class).getWifiApConfiguration();
            return conf != null ? conf.SSID : null;
        } catch (SecurityException e) {
            return null;
        }
    }

    static String apPassword(Context c) {
        try {
            WifiConfiguration conf = c.getSystemService(WifiManager.class).getWifiApConfiguration();
            if (conf == null || conf.allowedKeyManagement.get(WifiConfiguration.KeyMgmt.NONE)) {
                return null;
            }
            return conf.preSharedKey;
        } catch (SecurityException e) {
            return null;
        }
    }

    static boolean setApConfig(Context c, String newSsid, String newPassword) {
        try {
            WifiManager wm = c.getSystemService(WifiManager.class);
            WifiConfiguration conf = wm.getWifiApConfiguration();
            if (conf == null) conf = new WifiConfiguration();
            if (newSsid != null) conf.SSID = newSsid;
            if (newPassword != null) {
                conf.preSharedKey = newPassword;
                conf.allowedKeyManagement.clear();
                conf.allowedKeyManagement.set(WifiConfiguration.KeyMgmt.WPA2_PSK);
            }
            return wm.setWifiApConfiguration(conf);
        } catch (SecurityException e) {
            return false;
        }
    }

    /** Same call Settings' tether switch makes; falls back to the Settings page if refused. */
    static void setHotspot(Context c, boolean on) {
        ConnectivityManager cm = c.getSystemService(ConnectivityManager.class);
        try {
            if (on) {
                cm.startTethering(ConnectivityManager.TETHERING_WIFI, false,
                        new ConnectivityManager.OnStartTetheringCallback() {
                            @Override
                            public void onTetheringFailed() {
                                Toast.makeText(c, R.string.hotspot_failed, Toast.LENGTH_SHORT).show();
                            }
                        });
            } else {
                cm.stopTethering(ConnectivityManager.TETHERING_WIFI);
            }
        } catch (SecurityException e) {
            Toast.makeText(c, R.string.hotspot_failed, Toast.LENGTH_SHORT).show();
            c.startActivity(new Intent("com.android.settings.WIFI_TETHER_SETTINGS")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }
    }

    // ---- Bluetooth

    static boolean btOn(Context c) {
        BluetoothAdapter ba = BluetoothAdapter.getDefaultAdapter();
        int s = ba == null ? BluetoothAdapter.STATE_OFF : ba.getState();
        return s == BluetoothAdapter.STATE_ON || s == BluetoothAdapter.STATE_TURNING_ON;
    }

    static String btText(Context c) {
        BluetoothAdapter ba = BluetoothAdapter.getDefaultAdapter();
        int s = ba == null ? BluetoothAdapter.STATE_OFF : ba.getState();
        if (s == BluetoothAdapter.STATE_ON) {
            boolean connected =
                    ba.getProfileConnectionState(BluetoothProfile.A2DP)
                            == BluetoothProfile.STATE_CONNECTED
                    || ba.getProfileConnectionState(BluetoothProfile.HEADSET)
                            == BluetoothProfile.STATE_CONNECTED;
            return c.getString(connected ? R.string.state_connected : R.string.state_on);
        }
        if (s == BluetoothAdapter.STATE_TURNING_ON) return c.getString(R.string.state_turning_on);
        if (s == BluetoothAdapter.STATE_TURNING_OFF) return c.getString(R.string.state_turning_off);
        return c.getString(R.string.state_off);
    }

    static void setBluetooth(boolean on) {
        BluetoothAdapter ba = BluetoothAdapter.getDefaultAdapter();
        if (ba == null) return;
        if (on) ba.enable(); else ba.disable();
    }

    // ---- 180° flip: the patched PhoneWindowManager follows USER_ROTATION (90 ↔ 270).

    static boolean flipped(Context c) {
        return Settings.System.getInt(c.getContentResolver(), Settings.System.USER_ROTATION,
                Surface.ROTATION_90) == Surface.ROTATION_270;
    }

    static void flip(Context c) {
        try {
            Settings.System.putInt(c.getContentResolver(), Settings.System.USER_ROTATION,
                    flipped(c) ? Surface.ROTATION_90 : Surface.ROTATION_270);
        } catch (SecurityException e) {
            Toast.makeText(c, R.string.rotate_failed, Toast.LENGTH_SHORT).show();
        }
    }

    // ---- screen sleep timeout & clock format

    static final int TIMEOUT_1M = 60_000;
    static final int TIMEOUT_5M = 300_000;
    static final int TIMEOUT_30M = 1_800_000;
    static final int TIMEOUT_NEVER = Integer.MAX_VALUE;

    static int screenTimeout(Context c) {
        return Settings.System.getInt(c.getContentResolver(),
                Settings.System.SCREEN_OFF_TIMEOUT, TIMEOUT_5M);
    }

    static void setScreenTimeout(Context c, int ms) {
        Settings.System.putInt(c.getContentResolver(),
                Settings.System.SCREEN_OFF_TIMEOUT, ms);
    }

    static boolean is24Hour(Context c) {
        return android.text.format.DateFormat.is24HourFormat(c);
    }

    static void set24Hour(Context c, boolean h24) {
        Settings.System.putString(c.getContentResolver(),
                Settings.System.TIME_12_24, h24 ? "24" : "12");
    }

    // ---- capsule sliders (layout/slider.xml)

    static final int BRIGHTNESS_MIN = 10;
    static final int BRIGHTNESS_MAX = 255;

    static int brightness(Context c) {
        return Settings.System.getInt(c.getContentResolver(),
                Settings.System.SCREEN_BRIGHTNESS, 128);
    }

    /** Manual mode first, or the auto-brightness controller overrides the value right away. */
    static void setBrightness(Context c, int value) {
        Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
        Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS,
                Math.max(BRIGHTNESS_MIN, Math.min(BRIGHTNESS_MAX, value)));
    }

    static final int BRIGHTNESS_NIGHT = BRIGHTNESS_MAX * 15 / 100;
    private static final String PREF_DAY_BRIGHTNESS = "day_brightness";

    static boolean nightOn(Context c) {
        return brightness(c) <= BRIGHTNESS_NIGHT;
    }

    /** Night dim on: remember the current level, drop to 15%. Off: restore it (or 55%). */
    static void toggleNight(Context c) {
        SharedPreferences prefs = c.getSharedPreferences("car", Context.MODE_PRIVATE);
        if (nightOn(c)) {
            int day = prefs.getInt(PREF_DAY_BRIGHTNESS, BRIGHTNESS_MAX * 55 / 100);
            setBrightness(c, day > BRIGHTNESS_NIGHT ? day : BRIGHTNESS_MAX * 55 / 100);
        } else {
            prefs.edit().putInt(PREF_DAY_BRIGHTNESS, brightness(c)).apply();
            setBrightness(c, BRIGHTNESS_NIGHT);
        }
    }

    static int percent(int value, int max) {
        return max > 0 ? Math.round(value * 100f / max) : 0;
    }

    interface OnChange { void onChange(int value); }

    static SeekBar bindSlider(View slider, int iconRes, int min, int max, OnChange change) {
        ((ImageView) slider.findViewById(R.id.slider_icon)).setImageResource(iconRes);
        SeekBar seek = slider.findViewById(R.id.slider_seek);
        seek.setMin(min);
        seek.setMax(max);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                if (fromUser) change.onChange(progress);
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        return seek;
    }

    static SeekBar bindBrightness(Context c, View slider, OnChange after) {
        return bindSlider(slider, R.drawable.ic_brightness, BRIGHTNESS_MIN, BRIGHTNESS_MAX, v -> {
            setBrightness(c, v);
            if (after != null) after.onChange(v);
        });
    }

    static SeekBar bindVolume(Context c, View slider, OnChange after) {
        AudioManager am = c.getSystemService(AudioManager.class);
        return bindSlider(slider, R.drawable.ic_volume, 0,
                am.getStreamMaxVolume(AudioManager.STREAM_MUSIC), v -> {
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0);
                    if (after != null) after.onChange(v);
                });
    }

    /** Muted shows as 0 so the bar matches what you hear. */
    static int volume(Context c) {
        AudioManager am = c.getSystemService(AudioManager.class);
        return am.isStreamMute(AudioManager.STREAM_MUSIC)
                ? 0 : am.getStreamVolume(AudioManager.STREAM_MUSIC);
    }
}
