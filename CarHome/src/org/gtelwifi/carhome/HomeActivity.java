package org.gtelwifi.carhome;

import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothProfile;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.media.AudioManager;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.GridView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Collections;
import java.util.List;

public class HomeActivity extends Activity {
    private static final String DIPLAY = "com.shihab.diplay";

    // WifiManager hides the soft AP broadcast and states from the public SDK.
    private static final String WIFI_AP_STATE_CHANGED = "android.net.wifi.WIFI_AP_STATE_CHANGED";
    private static final String EXTRA_WIFI_AP_STATE = "wifi_state";
    private static final int WIFI_AP_STATE_DISABLING = 10;
    private static final int WIFI_AP_STATE_DISABLED = 11;
    private static final int WIFI_AP_STATE_ENABLING = 12;
    private static final int WIFI_AP_STATE_ENABLED = 13;

    private static final int IMMERSIVE = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            | View.SYSTEM_UI_FLAG_FULLSCREEN
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE;

    private View mDrawer;
    private ArrayAdapter<ResolveInfo> mAdapter;
    private TextView mSubCarPlay, mSubHotspot, mSubBluetooth;
    private TextView mBattery, mWifi, mHotspot, mBluetooth;
    private Intent mBatteryIntent;
    private int mApState = WIFI_AP_STATE_DISABLED;

    private final BroadcastReceiver mStatusReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (Intent.ACTION_BATTERY_CHANGED.equals(intent.getAction())) {
                mBatteryIntent = intent;
            } else if (WIFI_AP_STATE_CHANGED.equals(intent.getAction())) {
                mApState = intent.getIntExtra(EXTRA_WIFI_AP_STATE, WIFI_AP_STATE_DISABLED);
            }
            updateStatus();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.home);

        mDrawer = findViewById(R.id.drawer);
        mSubCarPlay = findViewById(R.id.sub_carplay);
        mSubHotspot = findViewById(R.id.sub_hotspot);
        mSubBluetooth = findViewById(R.id.sub_bluetooth);
        mBattery = findViewById(R.id.status_battery);
        mWifi = findViewById(R.id.status_wifi);
        mHotspot = findViewById(R.id.status_hotspot);
        mBluetooth = findViewById(R.id.status_bluetooth);

        final PackageManager pm = getPackageManager();
        final int iconPx = dp(56);
        mAdapter = new ArrayAdapter<ResolveInfo>(this, 0) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) convertView;
                if (tv == null) {
                    tv = new TextView(HomeActivity.this);
                    tv.setGravity(Gravity.CENTER_HORIZONTAL);
                    tv.setTextColor(0xFFFFFFFF);
                    tv.setTextSize(15);
                    tv.setMaxLines(2);
                    tv.setEllipsize(TextUtils.TruncateAt.END);
                    tv.setCompoundDrawablePadding(dp(8));
                    tv.setPadding(dp(8), dp(12), dp(8), dp(12));
                    tv.setBackgroundResource(R.drawable.ripple_item);
                }
                ResolveInfo ri = getItem(position);
                Drawable icon = ri.loadIcon(pm);
                icon.setBounds(0, 0, iconPx, iconPx);
                tv.setCompoundDrawables(null, icon, null, null);
                tv.setText(ri.loadLabel(pm));
                return tv;
            }
        };
        GridView grid = findViewById(R.id.apps);
        grid.setAdapter(mAdapter);
        grid.setOnItemClickListener((parent, view, position, id) -> {
            ResolveInfo ri = mAdapter.getItem(position);
            start(new Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setClassName(ri.activityInfo.packageName, ri.activityInfo.name));
        });
        // The grid swallows taps on its empty cells, so close the drawer from there too.
        grid.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP
                    && grid.pointToPosition((int) event.getX(), (int) event.getY())
                            == AdapterView.INVALID_POSITION) {
                closeDrawer(v);
            }
            return false;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        getWindow().getDecorView().setSystemUiVisibility(IMMERSIVE);

        // shortcut: reloads the app list on every resume instead of listening for package changes; fine for ~30 apps.
        PackageManager pm = getPackageManager();
        List<ResolveInfo> apps = pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        Collections.sort(apps, new ResolveInfo.DisplayNameComparator(pm));
        mAdapter.clear();
        mAdapter.addAll(apps);
        mSubCarPlay.setText(pm.getLaunchIntentForPackage(DIPLAY) != null
                ? R.string.sub_carplay : R.string.sub_diplay_missing);

        IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        filter.addAction(WifiManager.WIFI_STATE_CHANGED_ACTION);
        filter.addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION);
        filter.addAction(WIFI_AP_STATE_CHANGED);
        filter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        filter.addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED);
        registerReceiver(mStatusReceiver, filter); // sticky battery / AP intents arrive right away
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
        if (hasFocus) {
            getWindow().getDecorView().setSystemUiVisibility(IMMERSIVE);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        // Pressing Home while already home closes the drawer.
        mDrawer.setVisibility(View.GONE);
    }

    @Override
    public void onBackPressed() {
        mDrawer.setVisibility(View.GONE);
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                getResources().getDisplayMetrics());
    }

    private void updateStatus() {
        if (mBatteryIntent != null) {
            int level = mBatteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0);
            int scale = mBatteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int percent = scale > 0 ? level * 100 / scale : level;
            boolean charging = mBatteryIntent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
            mBattery.setText(getString(charging
                    ? R.string.status_battery_charging : R.string.status_battery, percent));
            mBattery.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    charging ? R.drawable.ic_battery_charging : R.drawable.ic_battery, 0, 0, 0);
        }

        WifiManager wm = getSystemService(WifiManager.class);
        String wifi;
        switch (wm.getWifiState()) {
            case WifiManager.WIFI_STATE_ENABLED:
                WifiInfo info = wm.getConnectionInfo();
                wifi = getString(info != null && info.getNetworkId() != -1
                        ? R.string.state_connected : R.string.state_not_connected);
                break;
            case WifiManager.WIFI_STATE_ENABLING:
                wifi = getString(R.string.state_turning_on);
                break;
            default:
                wifi = getString(R.string.state_off);
        }
        mWifi.setText(getString(R.string.status_wifi, wifi));

        String ap = getString(mApState == WIFI_AP_STATE_ENABLED ? R.string.state_on
                : mApState == WIFI_AP_STATE_ENABLING ? R.string.state_turning_on
                : mApState == WIFI_AP_STATE_DISABLING ? R.string.state_turning_off
                : R.string.state_off);
        mHotspot.setText(getString(R.string.status_hotspot, ap));
        mSubHotspot.setText(ap);

        String bt;
        BluetoothAdapter ba = BluetoothAdapter.getDefaultAdapter();
        int btState = ba == null ? BluetoothAdapter.STATE_OFF : ba.getState();
        if (btState == BluetoothAdapter.STATE_ON) {
            boolean connected =
                    ba.getProfileConnectionState(BluetoothProfile.A2DP)
                            == BluetoothProfile.STATE_CONNECTED
                    || ba.getProfileConnectionState(BluetoothProfile.HEADSET)
                            == BluetoothProfile.STATE_CONNECTED;
            bt = getString(connected ? R.string.state_connected : R.string.state_on);
        } else if (btState == BluetoothAdapter.STATE_TURNING_ON) {
            bt = getString(R.string.state_turning_on);
        } else if (btState == BluetoothAdapter.STATE_TURNING_OFF) {
            bt = getString(R.string.state_turning_off);
        } else {
            bt = getString(R.string.state_off);
        }
        mBluetooth.setText(getString(R.string.status_bluetooth, bt));
        mSubBluetooth.setText(bt);
    }

    private void start(Intent intent) {
        if (intent == null) {
            Toast.makeText(this, R.string.not_available, Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
            mDrawer.setVisibility(View.GONE);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.not_available, Toast.LENGTH_SHORT).show();
        }
    }

    private void mediaKey(int code) {
        AudioManager am = getSystemService(AudioManager.class);
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
    }

    // android:onClick handlers from home.xml

    public void openCarPlay(View v) {
        start(getPackageManager().getLaunchIntentForPackage(DIPLAY));
    }

    public void openHotspot(View v) {
        start(new Intent("com.android.settings.WIFI_TETHER_SETTINGS"));
    }

    public void openBluetooth(View v) {
        start(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
    }

    public void openWifi(View v) {
        start(new Intent(Settings.ACTION_WIFI_SETTINGS));
    }

    public void openSettings(View v) {
        start(new Intent(Settings.ACTION_SETTINGS));
    }

    public void openMusic(View v) {
        start(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC));
    }

    public void openDrawer(View v) {
        mDrawer.setVisibility(View.VISIBLE);
    }

    public void closeDrawer(View v) {
        mDrawer.setVisibility(View.GONE);
    }

    /** Flips the whole display between the two landscape sides; the patched PhoneWindowManager
     *  follows USER_ROTATION, and Settings keeps it across reboots. */
    public void rotate180(View v) {
        int current = Settings.System.getInt(getContentResolver(),
                Settings.System.USER_ROTATION, Surface.ROTATION_90);
        int next = current == Surface.ROTATION_270 ? Surface.ROTATION_90 : Surface.ROTATION_270;
        try {
            Settings.System.putInt(getContentResolver(), Settings.System.USER_ROTATION, next);
        } catch (SecurityException e) {
            Toast.makeText(this, R.string.rotate_failed, Toast.LENGTH_SHORT).show();
        }
    }

    public void mediaPrev(View v) {
        mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS);
    }

    public void mediaPlayPause(View v) {
        mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
    }

    public void mediaNext(View v) {
        mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT);
    }
}
