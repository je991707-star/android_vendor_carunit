package org.gtelwifi.carhome;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.media.AudioManager;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.GridView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Collections;
import java.util.List;

public class HomeActivity extends Activity {
    private View mDrawer;
    private ArrayAdapter<ResolveInfo> mAdapter;
    private TextView mSubCarPlay, mBattery;
    private View mTileHotspot, mTileBluetooth, mTileWifi, mTileNight;
    private TextView mSubHotspot, mSubBluetooth, mSubWifi, mSubNight;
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
        setContentView(R.layout.home);

        mDrawer = findViewById(R.id.drawer);
        mSubCarPlay = findViewById(R.id.sub_carplay);
        mBattery = findViewById(R.id.battery);
        mTileHotspot = findViewById(R.id.tile_hotspot);
        mTileBluetooth = findViewById(R.id.tile_bluetooth);
        mTileWifi = findViewById(R.id.tile_wifi);
        mTileNight = findViewById(R.id.tile_night);
        mSubHotspot = findViewById(R.id.tile_hotspot_sub);
        mSubBluetooth = findViewById(R.id.tile_bluetooth_sub);
        mSubWifi = findViewById(R.id.tile_wifi_sub);
        mSubNight = findViewById(R.id.tile_night_sub);
        mBrightness = Car.bindBrightness(this, findViewById(R.id.home_brightness),
                v -> updateNight());
        mVolume = Car.bindVolume(this, findViewById(R.id.home_volume), null);

        // Tap toggles, long-press opens the matching car settings page.
        longPress(mTileHotspot, CarSettingsActivity.TAB_NETWORK);
        longPress(mTileWifi, CarSettingsActivity.TAB_NETWORK);
        longPress(mTileBluetooth, CarSettingsActivity.TAB_BLUETOOTH);
        longPress(mTileNight, CarSettingsActivity.TAB_DISPLAY);

        final PackageManager pm = getPackageManager();
        final int iconPx = dp(56);
        mAdapter = new ArrayAdapter<ResolveInfo>(this, 0) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) convertView;
                if (tv == null) {
                    tv = new TextView(HomeActivity.this);
                    tv.setGravity(Gravity.CENTER_HORIZONTAL);
                    tv.setTextColor(getColor(R.color.text));
                    tv.setTextSize(15);
                    tv.setMaxLines(2);
                    tv.setEllipsize(TextUtils.TruncateAt.END);
                    tv.setCompoundDrawablePadding(dp(10));
                    tv.setPadding(dp(8), dp(14), dp(8), dp(14));
                    tv.setBackgroundResource(R.drawable.ripple_capsule);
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
        Car.immersive(this);

        // shortcut: reloads the app list on every resume instead of listening for package changes; fine for ~30 apps.
        PackageManager pm = getPackageManager();
        List<ResolveInfo> apps = pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        Collections.sort(apps, new ResolveInfo.DisplayNameComparator(pm));
        mAdapter.clear();
        mAdapter.addAll(apps);
        mSubCarPlay.setText(pm.getLaunchIntentForPackage(Car.DIPLAY) != null
                ? R.string.sub_carplay : R.string.sub_diplay_missing);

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

    private void longPress(View tile, int tab) {
        tile.setOnLongClickListener(v -> {
            openCarSettings(tab);
            return true;
        });
    }

    /** Activated tiles draw white with dark text (tile.xml and the color/tile_* selectors). */
    private void updateStatus() {
        int percent = Car.batteryPercent(mBatteryIntent);
        if (percent >= 0) {
            mBattery.setText(getString(R.string.percent, percent));
            mBattery.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    Car.charging(mBatteryIntent)
                            ? R.drawable.ic_battery_charging : R.drawable.ic_battery, 0, 0, 0);
        }

        boolean apOn = Car.apOn(this);
        String apSsid = apOn ? Car.apSsid(this) : null;
        mTileHotspot.setActivated(apOn);
        mSubHotspot.setText(apSsid != null ? apSsid : Car.apText(this));

        mTileBluetooth.setActivated(Car.btOn(this));
        mSubBluetooth.setText(Car.btText(this));

        String wifiSsid = Car.wifiSsid(this);
        mTileWifi.setActivated(Car.wifiOn(this));
        mSubWifi.setText(wifiSsid != null && !wifiSsid.isEmpty() ? wifiSsid : Car.wifiText(this));

        mBrightness.setProgress(Car.brightness(this));
        mVolume.setProgress(Car.volume(this));
        updateNight();
    }

    private void updateNight() {
        boolean night = Car.nightOn(this);
        mTileNight.setActivated(night);
        mSubNight.setText(night ? getString(R.string.night_on,
                Car.percent(Car.brightness(this), Car.BRIGHTNESS_MAX))
                : getString(R.string.state_off));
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

    /** Car settings stays in the home task, so Home brings us straight back. */
    private void openCarSettings(int tab) {
        mDrawer.setVisibility(View.GONE);
        startActivity(new Intent(this, CarSettingsActivity.class)
                .putExtra(CarSettingsActivity.EXTRA_TAB, tab));
    }

    private void mediaKey(int code) {
        AudioManager am = getSystemService(AudioManager.class);
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
    }

    // android:onClick handlers from home.xml. Tiles flip at once; the receiver confirms.

    public void openCarPlay(View v) {
        start(getPackageManager().getLaunchIntentForPackage(Car.DIPLAY));
    }

    public void openSettings(View v) {
        openCarSettings(CarSettingsActivity.TAB_NETWORK);
    }

    public void toggleHotspot(View v) {
        boolean on = !Car.apOn(this);
        v.setActivated(on);
        Car.setHotspot(this, on);
    }

    public void toggleBluetooth(View v) {
        boolean on = !Car.btOn(this);
        v.setActivated(on);
        Car.setBluetooth(on);
    }

    public void toggleWifi(View v) {
        boolean on = !Car.wifiOn(this);
        v.setActivated(on);
        Car.setWifi(this, on);
    }

    public void toggleNight(View v) {
        Car.toggleNight(this);
        mBrightness.setProgress(Car.brightness(this));
        updateNight();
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

    public void rotate180(View v) {
        Car.flip(this);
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
