package org.gtelwifi.diplaysetup;

import android.app.AppOpsManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.IDeviceIdleController;
import android.os.Process;
import android.os.ServiceManager;
import android.util.Log;

import java.security.MessageDigest;
import java.util.Arrays;
import java.util.List;

/** Pre-grants what DiPlay asks for on first launch, but only to the official signed build. */
public class SetupReceiver extends BroadcastReceiver {
    private static final String TAG = "DiPlaySetup";
    static final String PKG = "com.shihab.diplay";
    // SHA-256 of the signing certificate of the official releases (github.com/shihabal3amri/DiPlay).
    static final String CERT_SHA256 =
            "87b38b12788dcb202a961215f2572e30ec2dc9d8ef4bc070d05f77e49291a363";

    private static final List<String> RUNTIME_PERMS = Arrays.asList(
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.ACCESS_COARSE_LOCATION",
            "android.permission.RECORD_AUDIO",
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE");

    private static final int[] APP_OPS = {
            AppOpsManager.OP_SYSTEM_ALERT_WINDOW,
            AppOpsManager.OP_GET_USAGE_STATS,
            AppOpsManager.OP_WRITE_SETTINGS,
    };

    @Override
    public void onReceive(Context context, Intent intent) {
        PackageManager pm = context.getPackageManager();
        PackageInfo info;
        try {
            info = pm.getPackageInfo(PKG,
                    PackageManager.GET_SIGNATURES | PackageManager.GET_PERMISSIONS);
        } catch (PackageManager.NameNotFoundException e) {
            return; // not installed
        }
        if (!isOfficial(info.signatures)) {
            Log.w(TAG, PKG + " is not signed with the official key, skipping");
            return;
        }
        List<String> requested = info.requestedPermissions == null
                ? Arrays.<String>asList() : Arrays.asList(info.requestedPermissions);
        for (String perm : RUNTIME_PERMS) {
            if (!requested.contains(perm)) continue;
            try {
                pm.grantRuntimePermission(PKG, perm, Process.myUserHandle());
            } catch (RuntimeException e) {
                Log.w(TAG, "grant " + perm + " failed", e);
            }
        }
        AppOpsManager appOps = context.getSystemService(AppOpsManager.class);
        int uid = info.applicationInfo.uid;
        for (int op : APP_OPS) {
            appOps.setMode(op, uid, PKG, AppOpsManager.MODE_ALLOWED);
        }
        // sysconfig <allow-in-power-save> only covers system apps; DiPlay is user-installed,
        // so add it to the persisted user whitelist to keep CarPlay out of Doze / standby.
        try {
            IDeviceIdleController.Stub.asInterface(
                    ServiceManager.getService(Context.DEVICE_IDLE_CONTROLLER))
                    .addPowerSaveWhitelistApp(PKG);
        } catch (Exception e) {
            Log.w(TAG, "power-save whitelist failed", e);
        }
        Log.i(TAG, "granted DiPlay permissions (uid " + uid + ")");
    }

    static boolean isOfficial(Signature[] sigs) {
        if (sigs == null || sigs.length != 1) return false;
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(sigs[0].toByteArray());
            StringBuilder hex = new StringBuilder();
            for (byte b : d) hex.append(String.format("%02x", b));
            return CERT_SHA256.equals(hex.toString());
        } catch (Exception e) {
            return false;
        }
    }
}
