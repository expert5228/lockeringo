package org.expert5.lockeringo;

import android.app.ActivityManager;
import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.IBinder;
import android.os.Process;
import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.List;

public class LockService extends Service {
    public static final String ACT_UNLOCK = "org.expert5.lockeringo.UNLOCKED";
    public static final String EXTRA_PKG = "pkg";
    public static final String EXTRA_SELF = "self";
    private static final int NOTIF_ID = 1001;
    private static final long POLL_MS = 400L;
    private static final long ROOT_MS = 60000L;

    public static volatile String unlockedPkg = null;
    public static volatile boolean selfUnlocked = false;

    private Handler handler;
    private boolean running = false;

    public static void markUnlocked(String pkg, boolean self) {
        if (self) {
            selfUnlocked = true;
        } else {
            unlockedPkg = pkg;
        }
    }

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
            if (i == null) return;
            String a = i.getAction();
            if (Intent.ACTION_SCREEN_OFF.equals(a)) {
                unlockedPkg = null;
                selfUnlocked = false;
            } else if (ACT_UNLOCK.equals(a)) {
                markUnlocked(i.getStringExtra(EXTRA_PKG), i.getBooleanExtra(EXTRA_SELF, false));
            }
        }
    };

    private final Runnable pollTask = new Runnable() {
        public void run() {
            if (!running) return;
            checkTop();
            handler.postDelayed(this, POLL_MS);
        }
    };

    private final Runnable rootTask = new Runnable() {
        public void run() {
            if (!running) return;
            if (Prefs.isAntiOomRoot(LockService.this)) {
                applyRootOom();
            }
            handler.postDelayed(this, ROOT_MS);
        }
    };

    public void onCreate() {
        super.onCreate();
        handler = new Handler();
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_SCREEN_OFF);
        f.addAction(ACT_UNLOCK);
        registerReceiver(receiver, f);
    }

    public int onStartCommand(Intent intent, int flags, int startId) {
        onStart(intent, startId);
        return 1;
    }

    public void onStart(Intent intent, int startId) {
        if (!Prefs.isServiceEnabled(this)) {
            stopSelf();
            return;
        }
        applyForeground();
        if (Prefs.isAntiOomRoot(this)) {
            applyRootOom();
        }
        if (!running) {
            running = true;
            handler.removeCallbacks(pollTask);
            handler.post(pollTask);
            handler.removeCallbacks(rootTask);
            handler.postDelayed(rootTask, ROOT_MS);
        }
    }

    public void onDestroy() {
        running = false;
        if (handler != null) {
            handler.removeCallbacks(pollTask);
            handler.removeCallbacks(rootTask);
        }
        try {
            unregisterReceiver(receiver);
        } catch (Throwable t) {
        }
        applyStopForeground();
        super.onDestroy();
    }

    public IBinder onBind(Intent intent) {
        return null;
    }

    private void applyForeground() {
        if (!Prefs.isShowNotification(this)) {
            applyStopForeground();
            return;
        }
        Notification n = buildNotification();
        if (Prefs.sdk() >= 5) {
            try {
                Method m = Service.class.getMethod("startForeground", int.class, Notification.class);
                m.invoke(this, Integer.valueOf(NOTIF_ID), n);
                return;
            } catch (Throwable t) {
            }
        }
        try {
            Method m = Service.class.getMethod("setForeground", boolean.class);
            m.invoke(this, Boolean.TRUE);
        } catch (Throwable t) {
        }
    }

    private void applyStopForeground() {
        if (Prefs.sdk() >= 5) {
            try {
                Method m = Service.class.getMethod("stopForeground", boolean.class);
                m.invoke(this, Boolean.TRUE);
                return;
            } catch (Throwable t) {
            }
        }
        try {
            Method m = Service.class.getMethod("setForeground", boolean.class);
            m.invoke(this, Boolean.FALSE);
        } catch (Throwable t) {
        }
    }

    private Notification buildNotification() {
        int mode = Prefs.getNotifIconMode(this);
        String resName = "ic_launcher";
        if (mode == 1) resName = "noti_2d";
        else if (mode == 2) resName = "blank";

        int icon = getResources().getIdentifier(resName, "drawable", getPackageName());
        if (icon == 0) icon = getResources().getIdentifier("ic_launcher", "drawable", getPackageName());
        if (icon == 0) icon = android.R.drawable.ic_lock_lock;

        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent pi = null;
        try {
            pi = PendingIntent.getActivity(this, 0, i, 0);
        } catch (Throwable t) {
        }

        if (Prefs.sdk() >= 21) {
            try {
                Class<?> bCls = Class.forName("android.app.Notification$Builder");
                Constructor<?> ctor = bCls.getConstructor(Context.class);
                Object b = ctor.newInstance(this);
                bCls.getMethod("setSmallIcon", int.class).invoke(b, Integer.valueOf(icon));
                bCls.getMethod("setContentTitle", CharSequence.class).invoke(b, "Lockeringo");
                bCls.getMethod("setContentText", CharSequence.class).invoke(b, "Защита активна");
                bCls.getMethod("setTicker", CharSequence.class).invoke(b, "Lockeringo");
                bCls.getMethod("setOngoing", boolean.class).invoke(b, Boolean.TRUE);
                if (pi != null) {
                    bCls.getMethod("setContentIntent", PendingIntent.class).invoke(b, pi);
                }
                Notification n = (Notification) bCls.getMethod("build").invoke(b);
                n.flags |= Notification.FLAG_NO_CLEAR | Notification.FLAG_ONGOING_EVENT;
                return n;
            } catch (Throwable t) {
            }
        }

        Notification n = new Notification(icon, "Lockeringo", System.currentTimeMillis());
        try {
            Method m = Notification.class.getMethod("setLatestEventInfo", Context.class, CharSequence.class, CharSequence.class, PendingIntent.class);
            m.invoke(n, this, "Lockeringo", "Защита активна", pi);
        } catch (Throwable t) {
        }
        n.flags |= Notification.FLAG_NO_CLEAR | Notification.FLAG_ONGOING_EVENT;
        return n;
    }

    private void checkTop() {
        String pin = Prefs.getPin(this);
        if (pin == null || pin.length() == 0) return;
        ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        if (am == null) return;
        List<ActivityManager.RunningTaskInfo> tasks;
        try {
            tasks = am.getRunningTasks(1);
        } catch (Throwable t) {
            return;
        }
        if (tasks == null || tasks.isEmpty()) return;
        ComponentName top = tasks.get(0).topActivity;
        if (top == null) return;
        String pkg = top.getPackageName();
        if (pkg == null) return;

        if (Prefs.PKG.equals(pkg)) {
            if (LockActivity.class.getName().equals(top.getClassName())) return;
            if (Prefs.isProtectSelf(this) && !selfUnlocked) {
                launchLock(pkg, true);
            }
            return;
        }

        selfUnlocked = false;
        if (unlockedPkg != null && !unlockedPkg.equals(pkg)) {
            unlockedPkg = null;
        }
        if (pkg.equals(unlockedPkg)) return;
        if (Prefs.getLocked(this).contains(pkg)) {
            launchLock(pkg, false);
        }
    }

    private void launchLock(String pkg, boolean self) {
        Intent i = new Intent(this, LockActivity.class);
        i.putExtra(EXTRA_PKG, pkg);
        i.putExtra(EXTRA_SELF, self);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        try {
            startActivity(i);
        } catch (Throwable t) {
        }
    }

    private void applyRootOom() {
        final int pid = Process.myPid();
        new Thread(new Runnable() {
            public void run() {
                String su = findSu();
                if (su == null) return;
                java.lang.Process p = null;
                try {
                    String cmd = "renice -15 " + pid + " ; echo -17 > /proc/" + pid + "/oom_adj 2>/dev/null ; echo -1000 > /proc/" + pid + "/oom_score_adj 2>/dev/null";
                    p = Runtime.getRuntime().exec(new String[]{su, "-c", cmd});
                    drain(p.getInputStream());
                    drain(p.getErrorStream());
                    p.waitFor();
                } catch (Throwable t) {
                } finally {
                    if (p != null) {
                        try { p.destroy(); } catch (Throwable t) {}
                    }
                }
            }
        }).start();
    }

    private String findSu() {
        String[] paths = {"/system/xbin/su", "/system/bin/su", "/sbin/su", "su"};
        for (int i = 0; i < paths.length; i++) {
            if ("su".equals(paths[i])) return paths[i];
            try {
                if (new File(paths[i]).exists()) return paths[i];
            } catch (Throwable t) {
            }
        }
        return null;
    }

    private void drain(InputStream is) {
        if (is == null) return;
        try {
            byte[] buf = new byte[128];
            while (is.read(buf) != -1) {
            }
            is.close();
        } catch (Throwable t) {
        }
    }
}
