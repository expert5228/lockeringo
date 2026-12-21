package org.expert5.lockeringo;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashSet;
import java.util.Set;

public class Prefs {
    public static final String PKG = "org.expert5.lockeringo";
    private static final String NAME = "lockeringo_prefs";
    public static final String K_PIN = "pin";
    public static final String K_SVC = "service_enabled";
    public static final String K_SELF = "protect_self";
    public static final String K_NOTIF = "show_notification";
    public static final String K_ROOT = "anti_oom_root";
    public static final String K_DARK = "dark_theme";
    public static final String K_LOCKED = "locked_packages";
    public static final String K_SHOW_SYS = "show_system_apps";
    public static final String K_NOTIF_ICON = "notif_icon_mode";

    public static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static int sdk() {
        try {
            return Integer.parseInt(android.os.Build.VERSION.SDK);
        } catch (Throwable t) {
            return 3;
        }
    }

    public static int themeRes(Context c) {
        return sp(c).getBoolean(K_DARK, true)
                ? android.R.style.Theme_Black_NoTitleBar
                : android.R.style.Theme_Light_NoTitleBar;
    }

    public static String getPin(Context c) {
        return sp(c).getString(K_PIN, "");
    }

    public static void setPin(Context c, String pin) {
        sp(c).edit().putString(K_PIN, pin).commit();
    }

    public static boolean isServiceEnabled(Context c) {
        return sp(c).getBoolean(K_SVC, true);
    }

    public static void setServiceEnabled(Context c, boolean v) {
        sp(c).edit().putBoolean(K_SVC, v).commit();
    }

    public static boolean isProtectSelf(Context c) {
        return sp(c).getBoolean(K_SELF, true);
    }

    public static boolean isShowNotification(Context c) {
        return sp(c).getBoolean(K_NOTIF, true);
    }

    public static boolean isAntiOomRoot(Context c) {
        return sp(c).getBoolean(K_ROOT, false);
    }

    public static boolean isDarkTheme(Context c) {
        return sp(c).getBoolean(K_DARK, true);
    }

    public static void setBool(Context c, String k, boolean v) {
        sp(c).edit().putBoolean(k, v).commit();
    }

    public static Set<String> getLocked(Context c) {
        HashSet<String> out = new HashSet<String>();
        String raw = sp(c).getString(K_LOCKED, "");
        if (raw != null && raw.length() > 0) {
            String[] parts = raw.split("\\|");
            for (int i = 0; i < parts.length; i++) {
                if (parts[i].length() > 0) out.add(parts[i]);
            }
        }
        return out;
    }

    public static void setLockedPkg(Context c, String pkg, boolean locked) {
        Set<String> set = getLocked(c);
        if (locked) set.add(pkg);
        else set.remove(pkg);
        StringBuilder sb = new StringBuilder();
        for (String s : set) {
            if (sb.length() > 0) sb.append('|');
            sb.append(s);
        }
        sp(c).edit().putString(K_LOCKED, sb.toString()).commit();
    }

    public static boolean isShowSystem(Context c) {
        return sp(c).getBoolean(K_SHOW_SYS, false);
    }

    public static int getNotifIconMode(Context c) {
        return sp(c).getInt(K_NOTIF_ICON, 0);
    }

    public static void setInt(Context c, String k, int v) {
        sp(c).edit().putInt(k, v).commit();
    }
}
