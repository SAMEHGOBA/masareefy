package com.sam.masareefy;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** بعد ما الموبايل يرست أو التطبيق يتحدّث، المنبه اليومي بيرجع يتظبط. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            Notifier.ensureChannels(context);
            Notifier.scheduleDaily(context);
            new Repo(context).postDue(System.currentTimeMillis());
        } catch (Throwable t) {
            try {
                CrashLog.write(context, t);
            } catch (Throwable ignored) {
            }
        }
    }
}
