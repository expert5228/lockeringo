package org.expert5.lockeringo;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String act = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(act) && Prefs.isServiceEnabled(context)) {
            context.startService(new Intent(context, LockService.class));
        }
    }
}
