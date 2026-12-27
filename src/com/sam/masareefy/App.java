package com.sam.masareefy;

import android.app.Application;

public class App extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        CrashLog.install(this);
        Ui.applyTheme(this, false);
        try {
            Notifier.ensureChannels(this);
            Notifier.scheduleDaily(this);
        } catch (Throwable t) {
            try {
                CrashLog.write(this, t);
            } catch (Throwable ignored) {
            }
        }
        // ترحيل المستحق في الخلفية عشان أول شاشة تفتح بسرعة
        final App self = this;
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    new Repo(self).postDue(System.currentTimeMillis());
                } catch (Throwable t) {
                    try {
                        CrashLog.write(self, t);
                    } catch (Throwable ignored) {
                    }
                }
            }
        }, "due-post").start();
    }
}
