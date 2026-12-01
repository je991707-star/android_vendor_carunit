package org.gtelwifi.carhome;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.media.AudioManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.GridView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Collections;
import java.util.List;

public class HomeActivity extends Activity {
    private static final String DIPLAY = "com.shihab.diplay";

    private GridView mDrawer;
    private ArrayAdapter<ResolveInfo> mAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.home);

        final PackageManager pm = getPackageManager();
        final int iconPx = (int) (56 * getResources().getDisplayMetrics().density);
        mAdapter = new ArrayAdapter<ResolveInfo>(this, 0) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) convertView;
                if (tv == null) {
                    tv = new TextView(HomeActivity.this);
                    tv.setGravity(Gravity.CENTER_HORIZONTAL);
                    tv.setTextColor(0xFFFFFFFF);
                    tv.setTextSize(14);
                    tv.setMaxLines(2);
                    tv.setCompoundDrawablePadding(8);
                }
                ResolveInfo ri = getItem(position);
                Drawable icon = ri.loadIcon(pm);
                icon.setBounds(0, 0, iconPx, iconPx);
                tv.setCompoundDrawables(null, icon, null, null);
                tv.setText(ri.loadLabel(pm));
                return tv;
            }
        };
        mDrawer = findViewById(R.id.apps);
        mDrawer.setAdapter(mAdapter);
        mDrawer.setOnItemClickListener((parent, view, position, id) -> {
            ResolveInfo ri = mAdapter.getItem(position);
            start(new Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setClassName(ri.activityInfo.packageName, ri.activityInfo.name));
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // shortcut: reloads the app list on every resume instead of listening for package changes; fine for ~30 apps.
        PackageManager pm = getPackageManager();
        List<ResolveInfo> apps = pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        Collections.sort(apps, new ResolveInfo.DisplayNameComparator(pm));
        mAdapter.clear();
        mAdapter.addAll(apps);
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
