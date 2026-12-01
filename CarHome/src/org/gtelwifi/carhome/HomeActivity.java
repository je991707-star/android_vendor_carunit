package org.gtelwifi.carhome;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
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

    private ArrayAdapter<ResolveInfo> mAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.home);

        findViewById(R.id.diplay).setOnClickListener(v -> {
            Intent i = getPackageManager().getLaunchIntentForPackage(DIPLAY);
            if (i == null) {
                Toast.makeText(this, R.string.diplay_missing, Toast.LENGTH_SHORT).show();
            } else {
                startActivity(i);
            }
        });

        final PackageManager pm = getPackageManager();
        final int iconPx = (int) (64 * getResources().getDisplayMetrics().density);
        mAdapter = new ArrayAdapter<ResolveInfo>(this, 0) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) convertView;
                if (tv == null) {
                    tv = new TextView(HomeActivity.this);
                    tv.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
                    tv.setTextColor(0xFFFFFFFF);
                    tv.setTextSize(16);
                    tv.setMaxLines(2);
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
            startActivity(new Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setClassName(ri.activityInfo.packageName, ri.activityInfo.name)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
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
    public void onBackPressed() {
        // Home screen: nothing to go back to.
    }
}
