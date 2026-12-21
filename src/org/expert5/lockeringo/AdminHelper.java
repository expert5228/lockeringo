package org.expert5.lockeringo;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

public class AdminHelper {
    public static boolean isAdminActive(Context c) {
        try {
            DevicePolicyManager dpm = (DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
            ComponentName cn = new ComponentName(c, LockDeviceAdmin.class);
            return dpm != null && dpm.isAdminActive(cn);
        } catch (Throwable t) {
            return false;
        }
    }

    public static void requestAdmin(Activity a) {
        try {
            ComponentName cn = new ComponentName(a, LockDeviceAdmin.class);
            Intent i = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
            i.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, cn);
            i.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "Защищает Lockeringo от простого удаления и остановки.");
            a.startActivity(i);
        } catch (Throwable t) {
        }
    }

    public static void removeAdmin(Context c) {
        try {
            DevicePolicyManager dpm = (DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
            ComponentName cn = new ComponentName(c, LockDeviceAdmin.class);
            if (dpm != null) dpm.removeActiveAdmin(cn);
        } catch (Throwable t) {
        }
    }
}
