package org.gtelwifi.carhome;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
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
    private TextView mSubCarPlay, mSubHotspot, mPillHotspot, mPillBluetooth;
    private TextView mChipBattery, mChipWifi, mChipHotspot, mChipBluetooth;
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
        mSubHotspot = findViewById(R.id.sub_hotspot);
        mPillHotspot = findViewById(R.id.pill_hotspot);
        mPillBluetooth = findViewById(R.id.pill_bluetooth);
        mChipBattery = findViewById(R.id.chip_battery);
        mChipWifi = findViewById(R.id.chip_wifi);
        mChipHotspot = findViewById(R.id.chip_hotspot);
        mChipBluetooth = findViewById(R.id.chip_bluetooth);
        mBrightness = Car.bindBrightness(this, findViewById(R.id.home_brightness), null);
        mVolume = Car.bindVolume(this, findViewById(R.id.home_volume), null);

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

    /** Lit accent when on, muted grey when off — for chip icons and pill dots. */
    private void tint(TextView tv, boolean on, int colorRes) {
        tv.setCompoundDrawableTintList(
                ColorStateList.valueOf(on ? getColor(colorRes) : Car.COLOR_OFF));
    }

    private void updateStatus() {
        int percent = Car.batteryPercent(mBatteryIntent);
        if (percent >= 0) {
            boolean charging = Car.charging(mBatteryIntent);
            mChipBattery.setText(getString(R.string.percent, percent));
            mChipBattery.setCompoundDrawablesRelativeWithIntrinsicBounds(0,
                    charging ? R.drawable.ic_battery_charging : R.drawable.ic_battery, 0, 0);
            tint(mChipBattery, true, charging ? R.color.green : R.color.text);
        }

        mChipWifi.setText(Car.wifiText(this));
        tint(mChipWifi, Car.wifiOn(this), R.color.accent);

        boolean apOn = Car.apOn(this);
        String ap = Car.apText(this);
        String ssid = apOn ? Car.apSsid(this) : null;
        mChipHotspot.setText(ap);
        tint(mChipHotspot, apOn, R.color.indigo);
        mPillHotspot.setText(ap);
        tint(mPillHotspot, apOn, R.color.green);
        mSubHotspot.setText(ssid != null ? ssid : getString(R.string.sub_hotspot));

        boolean btOn = Car.btOn(this);
        String bt = Car.btText(this);
        mChipBluetooth.setText(bt);
        tint(mChipBluetooth, btOn, R.color.sky);
        mPillBluetooth.setText(bt);
        tint(mPillBluetooth, btOn, R.color.green);

        mBrightness.setProgress(Car.brightness(this));
        mVolume.setProgress(Car.volume(this));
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

    // android:onClick handlers from home.xml

    public void openCarPlay(View v) {
        start(getPackageManager().getLaunchIntentForPackage(Car.DIPLAY));
    }

    public void openNetwork(View v) {
        openCarSettings(CarSettingsActivity.TAB_NETWORK);
    }

    public void openBluetooth(View v) {
        openCarSettings(CarSettingsActivity.TAB_BLUETOOTH);
    }

    public void openSettings(View v) {
        openCarSettings(CarSettingsActivity.TAB_NETWORK);
    }

    public void toggleHotspot(View v) {
        Car.setHotspot(this, !Car.apOn(this));
    }

    public void toggleBluetooth(View v) {
        Car.setBluetooth(!Car.btOn(this));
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
