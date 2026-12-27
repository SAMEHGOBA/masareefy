package com.sam.masareefy;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

/** تحديث من جوه التطبيق عن طريق GitHub Releases. */
public final class Updater {

    public static final String OWNER_REPO = "SAMEHGOBA/masareefy";
    private static final String API = "https://api.github.com/repos/" + OWNER_REPO + "/releases/latest";

    public interface Callback {
        void done(Result r);
    }

    public static final class Result {
        public boolean hasUpdate;
        public String version = "";
        public String notes = "";
        public String apkUrl = "";
        public String sha256 = "";
        public String error = "";
    }

    private Updater() {}

    public static String currentVersion(Context ctx) {
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            return pi.versionName == null ? "0" : pi.versionName;
        } catch (Throwable t) {
            return "0";
        }
    }

    public static void checkAsync(final Context ctx, final Callback cb) {
        final Handler main = new Handler(Looper.getMainLooper());
        new Thread(new Runnable() {
            @Override
            public void run() {
                final Result r = checkBlocking(ctx);
                main.post(new Runnable() {
                    @Override
                    public void run() {
                        cb.done(r);
                    }
                });
            }
        }, "update-check").start();
    }

    public static Result checkBlocking(Context ctx) {
        Result r = new Result();
        HttpURLConnection c = null;
        try {
            URL u = new URL(API);
            c = (HttpURLConnection) u.openConnection();
            c.setConnectTimeout(15000);
            c.setReadTimeout(15000);
            c.setRequestProperty("Accept", "application/vnd.github+json");
            c.setRequestProperty("User-Agent", "masareefy-app");
            int code = c.getResponseCode();
            if (code != 200) {
                r.error = "السيرفر رد بكود " + code;
                return r;
            }
            InputStream in = c.getInputStream();
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            in.close();
            String body = bos.toString("UTF-8");
            JSONObject o = new JSONObject(body);
            String tag = o.optString("tag_name", "");
            r.version = tag.startsWith("v") ? tag.substring(1) : tag;
            r.notes = o.optString("body", "");
            JSONArray assets = o.optJSONArray("assets");
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject a = assets.getJSONObject(i);
                    String name = a.optString("name", "");
                    if (name.endsWith(".apk")) {
                        r.apkUrl = a.optString("browser_download_url", "");
                        break;
                    }
                }
            }
            if (r.notes.contains("SHA-256:")) {
                int idx = r.notes.indexOf("SHA-256:");
                String tail = r.notes.substring(idx + 8).trim();
                int end = tail.indexOf('\n');
                if (end > 0) tail = tail.substring(0, end);
                r.sha256 = tail.trim();
            }
            r.hasUpdate = r.apkUrl.length() > 0 && compareVersions(r.version, currentVersion(ctx)) > 0;
        } catch (Throwable t) {
            r.error = t.getClass().getSimpleName() + (t.getMessage() == null ? "" : ": " + t.getMessage());
        } finally {
            if (c != null) c.disconnect();
        }
        return r;
    }

    /** 1 لو a أحدث من b */
    public static int compareVersions(String a, String b) {
        String[] pa = a.split("[^0-9]");
        String[] pb = b.split("[^0-9]");
        int n = Math.max(pa.length, pb.length);
        for (int i = 0; i < n; i++) {
            int va = i < pa.length && !pa[i].isEmpty() ? Integer.parseInt(pa[i]) : 0;
            int vb = i < pb.length && !pb[i].isEmpty() ? Integer.parseInt(pb[i]) : 0;
            if (va != vb) return va > vb ? 1 : -1;
        }
        return 0;
    }

    public static void downloadAndInstall(final Activity a, final String url, final String expectedSha, final String version) {
        final Handler main = new Handler(Looper.getMainLooper());
        Ui.toast(a, "بنزّل التحديث...");
        new Thread(new Runnable() {
            @Override
            public void run() {
                String err = null;
                File out = null;
                HttpURLConnection c = null;
                try {
                    File dir = new File(a.getCacheDir(), "share");
                    if (!dir.exists()) dir.mkdirs();
                    out = new File(dir, "update.apk");
                    URL u = new URL(url);
                    c = (HttpURLConnection) u.openConnection();
                    c.setConnectTimeout(20000);
                    c.setReadTimeout(60000);
                    c.setInstanceFollowRedirects(true);
                    c.setRequestProperty("User-Agent", "masareefy-app");
                    int code = c.getResponseCode();
                    if (code != 200) throw new RuntimeException("كود " + code);
                    InputStream in = c.getInputStream();
                    FileOutputStream fos = new FileOutputStream(out);
                    MessageDigest md = MessageDigest.getInstance("SHA-256");
                    byte[] buf = new byte[16384];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        fos.write(buf, 0, n);
                        md.update(buf, 0, n);
                    }
                    fos.close();
                    in.close();
                    if (expectedSha != null && expectedSha.length() == 64) {
                        StringBuilder sb = new StringBuilder();
                        for (byte b : md.digest()) sb.append(String.format("%02x", b));
                        if (!sb.toString().equalsIgnoreCase(expectedSha)) {
                            //noinspection ResultOfMethodCallIgnored
                            out.delete();
                            throw new RuntimeException("البصمة مش مطابقة للملف اللي نزل");
                        }
                    }
                } catch (Throwable t) {
                    err = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
                } finally {
                    if (c != null) c.disconnect();
                }
                final String ferr = err;
                final File fout = out;
                main.post(new Runnable() {
                    @Override
                    public void run() {
                        if (ferr != null) {
                            Ui.toast(a, "التحديث فشل: " + ferr);
                            return;
                        }
                        install(a, fout, version);
                    }
                });
            }
        }, "update-download").start();
    }

    private static void install(Activity a, File apk, String version) {
        try {
            if (Build.VERSION.SDK_INT >= 26 && !a.getPackageManager().canRequestPackageInstalls()) {
                Ui.toast(a, "لازم تسمح للتطبيق إنه يثبّت تحديثات");
                Intent s = new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + a.getPackageName()));
                a.startActivity(s);
                return;
            }
            Uri uri = FileProviderLite.uriFor(a, apk);
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(i);
        } catch (Throwable t) {
            Ui.toast(a, "مش قادر يفتح المُثبّت: " + t.getMessage());
        }
    }
}
