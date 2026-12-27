package com.sam.masareefy;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.os.Build;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.Locale;

/** بيكتب تقرير الخطأ في ملف جوه التطبيق عشان المستخدم يبعته بدل ما الشاشة تقفل في وشه. */
public final class CrashLog {

    private static final String DIR = "crashes";

    private CrashLog() {}

    public static void install(final Context appCtx) {
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread th, Throwable e) {
                try {
                    write(appCtx, e);
                } catch (Throwable ignored) {
                }
                if (prev != null) prev.uncaughtException(th, e);
            }
        });
    }

    public static File write(Context ctx, Throwable e) throws Exception {
        File dir = new File(ctx.getFilesDir(), DIR);
        if (!dir.exists()) dir.mkdirs();
        StringWriter sw = new StringWriter();
        e.printStackTrace(new PrintWriter(sw));

        String version = "?";
        long code = -1;
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            version = pi.versionName;
            code = Build.VERSION.SDK_INT >= 28 ? pi.getLongVersionCode() : pi.versionCode;
        } catch (Throwable ignored) {
        }

        String body = "app=masareefy\n"
                + "version=" + version + " (" + code + ")\n"
                + "time=" + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date()) + "\n"
                + "device=" + Build.MANUFACTURER + " " + Build.MODEL + "\n"
                + "android=" + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\n"
                + "thread=" + Thread.currentThread().getName() + "\n\n"
                + sw.toString();

        File f = new File(dir, "crash-" + System.currentTimeMillis() + ".txt");
        FileOutputStream fos = new FileOutputStream(f);
        fos.write(body.getBytes("UTF-8"));
        fos.close();
        prune(dir);
        return f;
    }

    private static void prune(File dir) {
        File[] files = dir.listFiles();
        if (files == null || files.length <= 5) return;
        Arrays.sort(files, new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                return Long.compare(a.lastModified(), b.lastModified());
            }
        });
        for (int i = 0; i < files.length - 5; i++) {
            //noinspection ResultOfMethodCallIgnored
            files[i].delete();
        }
    }

    public static File latest(Context ctx) {
        File dir = new File(ctx.getFilesDir(), DIR);
        File[] files = dir.listFiles();
        if (files == null || files.length == 0) return null;
        Arrays.sort(files, new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                return Long.compare(b.lastModified(), a.lastModified());
            }
        });
        return files[0];
    }

    public static int count(Context ctx) {
        File dir = new File(ctx.getFilesDir(), DIR);
        File[] files = dir.listFiles();
        return files == null ? 0 : files.length;
    }

    public static void share(Context ctx, File f) {
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_SUBJECT, "تقرير مشكلة - مصاريفي");
            i.putExtra(Intent.EXTRA_TEXT, readFile(f));
            ctx.startActivity(Intent.createChooser(i, "ابعت التقرير"));
        } catch (Throwable t) {
            Ui.toast(ctx, "مش قادر يفتح المشاركة");
        }
    }

    private static String readFile(File f) {
        try {
            byte[] buf = new byte[(int) f.length()];
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            int read = in.read(buf);
            in.close();
            return new String(buf, 0, Math.max(read, 0), "UTF-8");
        } catch (Throwable t) {
            return "مش قادر يقرا التقرير";
        }
    }
}
