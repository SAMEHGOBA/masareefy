package com.sam.masareefy;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import java.util.Date;
import java.util.Locale;

/** نسخ احتياطي JSON (كامل) وCSV (لإكسل)، واستعادة آمنة على مرحلة واحدة. */
public final class Backup {

    public static final int SCHEMA = 1;
    private static Handler handler;
    private static Runnable pending;

    private Backup() {}

    public static final class Stats {
        public int entries;
        public int categories;
        public int accounts;
        public int recurring;
        public int installments;
        /** مفاتيح في الملف مش من ضمن المسموح — بتتجاهل وبتتعد. */
        public int unknownKeys;
        /** حركات كان تصنيفها أو حسابها مش موجود في الملف — اتربطت بـ"بدون" واتعدت. */
        public int repairedRefs;
        /** صور الفواتير اللي رجعت مع النسخة. */
        public int photosIncluded;
        /** سجلات كان ليها صورة والنسخة مفيهاش الصورة. */
        public int photosMissing;
    }

    // المسموح بس. أي مفتاح برّه القوايم دي بيتجاهل ويتعد.
    private static final java.util.Set<String> ROOT_KEYS = keys("app", "schema", "exported_at", "version",
            "categories", "accounts", "entries", "budgets", "recurring", "installments", "settings");
    private static final java.util.Set<String> CAT_KEYS = keys("id", "name", "icon", "color", "type", "cap", "archived", "sort");
    private static final java.util.Set<String> ACC_KEYS = keys("id", "name", "kind", "opening", "archived");
    private static final java.util.Set<String> ENTRY_KEYS = keys("id", "type", "amount", "category_id", "account_id",
            "ts", "note", "photo", "recurring_id", "installment_id", "created_ts");
    private static final java.util.Set<String> BUDGET_KEYS = keys("period", "total");
    private static final java.util.Set<String> REC_KEYS = keys("id", "name", "amount", "type", "category_id",
            "account_id", "day", "auto_add", "remind_days", "active", "last_period");
    private static final java.util.Set<String> INST_KEYS = keys("id", "name", "total", "monthly", "paid_months",
            "months", "category_id", "account_id", "day", "active", "start_period");
    private static final java.util.Set<String> SETTINGS_KEYS = keys("currency", "first_day", "month_budget",
            "budget_rollover", "reminder_on", "reminder_min", "budget_alerts", "auto_post");

    private static java.util.Set<String> keys(String... k) {
        return new java.util.HashSet<>(java.util.Arrays.asList(k));
    }

    private static int countUnknown(JSONObject o, java.util.Set<String> allowed) {
        int n = 0;
        java.util.Iterator<String> it = o.keys();
        while (it.hasNext()) {
            if (!allowed.contains(it.next())) n++;
        }
        return n;
    }

    // حدود معقولة: ملف غريب أو متضخم بيترفض بدل ما يتطبق
    private static final int MAX_ROWS = 200000;
    private static final int MAX_LOOKUPS = 2000;
    private static final long MAX_AMOUNT = 1000000000000L;

    // ------------------------------------------------------------ تصدير

    public static String toJson(Context ctx) {
        Repo repo = new Repo(ctx);
        Prefs prefs = Prefs.get(ctx);
        SQLiteDatabase db = repo.db();
        JSONObject root = new JSONObject();
        try {
            root.put("app", "masareefy");
            root.put("schema", SCHEMA);
            root.put("exported_at", System.currentTimeMillis());
            root.put("version", Updater.currentVersion(ctx));

            JSONArray cats = new JSONArray();
            Cursor c = db.query("categories", null, null, null, null, null, "id");
            while (c.moveToNext()) {
                JSONObject o = new JSONObject();
                o.put("id", c.getLong(c.getColumnIndexOrThrow("id")));
                o.put("name", c.getString(c.getColumnIndexOrThrow("name")));
                o.put("icon", c.getString(c.getColumnIndexOrThrow("icon")));
                o.put("color", c.getInt(c.getColumnIndexOrThrow("color")));
                o.put("type", c.getInt(c.getColumnIndexOrThrow("type")));
                o.put("cap", c.getLong(c.getColumnIndexOrThrow("cap")));
                o.put("archived", c.getInt(c.getColumnIndexOrThrow("archived")));
                o.put("sort", c.getInt(c.getColumnIndexOrThrow("sort")));
                cats.put(o);
            }
            c.close();
            root.put("categories", cats);

            JSONArray accs = new JSONArray();
            c = db.query("accounts", null, null, null, null, null, "id");
            while (c.moveToNext()) {
                JSONObject o = new JSONObject();
                o.put("id", c.getLong(c.getColumnIndexOrThrow("id")));
                o.put("name", c.getString(c.getColumnIndexOrThrow("name")));
                o.put("kind", c.getInt(c.getColumnIndexOrThrow("kind")));
                o.put("opening", c.getLong(c.getColumnIndexOrThrow("opening")));
                o.put("archived", c.getInt(c.getColumnIndexOrThrow("archived")));
                accs.put(o);
            }
            c.close();
            root.put("accounts", accs);

            JSONArray entries = new JSONArray();
            c = db.query("entries", null, null, null, null, null, "id");
            while (c.moveToNext()) {
                JSONObject o = new JSONObject();
                o.put("id", c.getLong(c.getColumnIndexOrThrow("id")));
                o.put("type", c.getInt(c.getColumnIndexOrThrow("type")));
                o.put("amount", c.getLong(c.getColumnIndexOrThrow("amount")));
                o.put("category_id", c.getLong(c.getColumnIndexOrThrow("category_id")));
                o.put("account_id", c.getLong(c.getColumnIndexOrThrow("account_id")));
                o.put("ts", c.getLong(c.getColumnIndexOrThrow("ts")));
                o.put("note", c.getString(c.getColumnIndexOrThrow("note")));
                int pi = c.getColumnIndexOrThrow("photo");
                o.put("photo", c.isNull(pi) ? JSONObject.NULL : c.getString(pi));
                o.put("recurring_id", c.getLong(c.getColumnIndexOrThrow("recurring_id")));
                o.put("installment_id", c.getLong(c.getColumnIndexOrThrow("installment_id")));
                o.put("created_ts", c.getLong(c.getColumnIndexOrThrow("created_ts")));
                entries.put(o);
            }
            c.close();
            root.put("entries", entries);

            JSONArray budgets = new JSONArray();
            c = db.query("budgets", null, null, null, null, null, "period");
            while (c.moveToNext()) {
                JSONObject o = new JSONObject();
                o.put("period", c.getString(c.getColumnIndexOrThrow("period")));
                o.put("total", c.getLong(c.getColumnIndexOrThrow("total")));
                budgets.put(o);
            }
            c.close();
            root.put("budgets", budgets);

            JSONArray rec = new JSONArray();
            c = db.query("recurring", null, null, null, null, null, "id");
            while (c.moveToNext()) {
                JSONObject o = new JSONObject();
                o.put("id", c.getLong(c.getColumnIndexOrThrow("id")));
                o.put("name", c.getString(c.getColumnIndexOrThrow("name")));
                o.put("amount", c.getLong(c.getColumnIndexOrThrow("amount")));
                o.put("type", c.getInt(c.getColumnIndexOrThrow("type")));
                o.put("category_id", c.getLong(c.getColumnIndexOrThrow("category_id")));
                o.put("account_id", c.getLong(c.getColumnIndexOrThrow("account_id")));
                o.put("day", c.getInt(c.getColumnIndexOrThrow("day")));
                o.put("auto_add", c.getInt(c.getColumnIndexOrThrow("auto_add")));
                o.put("remind_days", c.getInt(c.getColumnIndexOrThrow("remind_days")));
                o.put("active", c.getInt(c.getColumnIndexOrThrow("active")));
                int pi = c.getColumnIndexOrThrow("last_period");
                o.put("last_period", c.isNull(pi) ? JSONObject.NULL : c.getString(pi));
                rec.put(o);
            }
            c.close();
            root.put("recurring", rec);

            JSONArray inst = new JSONArray();
            c = db.query("installments", null, null, null, null, null, "id");
            while (c.moveToNext()) {
                JSONObject o = new JSONObject();
                o.put("id", c.getLong(c.getColumnIndexOrThrow("id")));
                o.put("name", c.getString(c.getColumnIndexOrThrow("name")));
                o.put("total", c.getLong(c.getColumnIndexOrThrow("total")));
                o.put("monthly", c.getLong(c.getColumnIndexOrThrow("monthly")));
                o.put("paid_months", c.getInt(c.getColumnIndexOrThrow("paid_months")));
                o.put("months", c.getInt(c.getColumnIndexOrThrow("months")));
                o.put("category_id", c.getLong(c.getColumnIndexOrThrow("category_id")));
                o.put("account_id", c.getLong(c.getColumnIndexOrThrow("account_id")));
                o.put("day", c.getInt(c.getColumnIndexOrThrow("day")));
                o.put("active", c.getInt(c.getColumnIndexOrThrow("active")));
                int pi = c.getColumnIndexOrThrow("start_period");
                o.put("start_period", c.isNull(pi) ? JSONObject.NULL : c.getString(pi));
                inst.put(o);
            }
            c.close();
            root.put("installments", inst);

            JSONObject settings = new JSONObject();
            settings.put("currency", prefs.currency());
            settings.put("first_day", prefs.firstDay());
            settings.put("month_budget", prefs.monthBudget());
            settings.put("budget_rollover", prefs.budgetRolloverEnabled());
            settings.put("reminder_on", prefs.reminderEnabled());
            settings.put("reminder_min", prefs.reminderMinute());
            settings.put("budget_alerts", prefs.budgetAlerts());
            settings.put("auto_post", prefs.autoPostRecurring());
            root.put("settings", settings);

        } catch (Throwable t) {
            try {
                CrashLog.write(ctx, t);
            } catch (Throwable ignored) {
            }
        }
        return root.toString();
    }

    public static String toCsv(Context ctx) {
        Repo repo = new Repo(ctx);
        StringBuilder sb = new StringBuilder();
        sb.append("التاريخ,النوع,المبلغ,التصنيف,الحساب,ملاحظة\n");
        for (Models.Entry e : repo.entries(0, Long.MAX_VALUE / 2)) {
            sb.append(csv(DateUtil.fullDate(e.ts))).append(',')
                    .append(csv(typeName(e.type))).append(',')
                    .append(csv(Money.plain(e.amount))).append(',')
                    .append(csv(Ui.categoryName(ctx, e.categoryId))).append(',')
                    .append(csv(Ui.accountName(ctx, e.accountId))).append(',')
                    .append(csv(e.note == null ? "" : e.note)).append('\n');
        }
        return sb.toString();
    }

    private static String typeName(int t) {
        switch (t) {
            case Models.TYPE_INCOME:
                return "دخل";
            case Models.TYPE_TRANSFER_OUT:
                return "تحويل صادر";
            case Models.TYPE_TRANSFER_IN:
                return "تحويل وارد";
            default:
                return "مصروف";
        }
    }

    private static String csv(String s) {
        if (s == null) return "";
        String v = s.replace("\"", "\"\"");
        if (v.contains(",") || v.contains("\n") || v.contains("\"")) return "\"" + v + "\"";
        return v;
    }

    // ------------------------------------------------------------ استعادة

    /** بيقبل ZIP فيه الصور، أو JSON قديم من غير صور. */
    public static Stats restore(Context ctx, byte[] data) throws Exception {
        if (data.length > 4 && data[0] == 'P' && data[1] == 'K') {
            Map<String, byte[]> photos = new HashMap<>();
            String json = null;
            ZipInputStream z = new ZipInputStream(new java.io.ByteArrayInputStream(data));
            long total = 0;
            ZipEntry e;
            byte[] buf = new byte[8192];
            while ((e = z.getNextEntry()) != null) {
                if (e.isDirectory()) continue;
                java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
                int n;
                while ((n = z.read(buf)) > 0) {
                    b.write(buf, 0, n);
                    total += n;
                    if (total > 200L * 1024 * 1024) throw new Exception("الملف أكبر من المعقول");
                }
                String name = e.getName();
                if (name.endsWith("backup.json")) json = new String(b.toByteArray(), "UTF-8");
                else if (name.startsWith("photos/")) photos.put(name.substring("photos/".length()), b.toByteArray());
            }
            z.close();
            if (json == null) throw new Exception("الأرشيف مفيهوش backup.json");
            return restoreInternal(ctx, json, photos);
        }
        return restoreInternal(ctx, new String(data, "UTF-8"), null);
    }

    public static Stats restore(Context ctx, String json) throws Exception {
        return restoreInternal(ctx, json, null);
    }

    private static Stats restoreInternal(Context ctx, String json, Map<String, byte[]> photos) throws Exception {
        JSONObject root;
        try {
            root = new JSONObject(json);
        } catch (Throwable t) {
            throw new Exception("الملف مش JSON سليم — مفيش أي حاجة اتغيرت");
        }

        Stats st = new Stats();
        st.unknownKeys = countUnknown(root, ROOT_KEYS);

        if (!"masareefy".equals(root.optString("app", ""))) {
            throw new Exception("الملف مش نسخة من مصاريفي — مفيش أي حاجة اتغيرت");
        }
        int schema = root.optInt("schema", 0);
        if (schema < 1 || schema > SCHEMA) throw new Exception("نسخة الملف مش مدعومة (" + schema + ")");

        JSONArray cats = root.optJSONArray("categories");
        JSONArray accs = root.optJSONArray("accounts");
        JSONArray entries = root.optJSONArray("entries");
        if (cats == null || accs == null || entries == null) throw new Exception("الملف ناقص بيانات");
        if (cats.length() == 0) throw new Exception("الملف مفيهوش تصنيفات — مش هيتم استبدال حاجة");
        if (entries.length() > MAX_ROWS || cats.length() > MAX_LOOKUPS || accs.length() > MAX_LOOKUPS) {
            throw new Exception("الملف أكبر من المعقول (" + entries.length() + " حركة)");
        }

        java.util.HashSet<Long> catIds = new java.util.HashSet<>();
        java.util.HashSet<Long> accIds = new java.util.HashSet<>();
        for (int i = 0; i < cats.length(); i++) {
            JSONObject o = cats.getJSONObject(i);
            st.unknownKeys += countUnknown(o, CAT_KEYS);
            catIds.add(o.getLong("id"));
            if (o.optString("name", "").length() > 80) throw new Exception("اسم تصنيف طويل جدًا");
        }
        for (int i = 0; i < accs.length(); i++) {
            JSONObject o = accs.getJSONObject(i);
            st.unknownKeys += countUnknown(o, ACC_KEYS);
            accIds.add(o.getLong("id"));
        }

        for (int i = 0; i < entries.length(); i++) {
            JSONObject o = entries.getJSONObject(i);
            st.unknownKeys += countUnknown(o, ENTRY_KEYS);
            long amount = o.optLong("amount", -1);
            long ts = o.optLong("ts", 0);
            if (amount < 0) throw new Exception("حركة رقم " + (i + 1) + " مبلغها غلط");
            if (amount > MAX_AMOUNT) throw new Exception("حركة رقم " + (i + 1) + " مبلغها أكبر من المعقول");
            if (ts <= 0) throw new Exception("حركة رقم " + (i + 1) + " تاريخها غلط");
            if (o.optString("note", "").length() > 2000) throw new Exception("ملاحظة طويلة جدًا في حركة " + (i + 1));
            long cid = o.optLong("category_id", 0);
            long aid = o.optLong("account_id", 0);
            if (cid != 0 && !catIds.contains(cid)) st.repairedRefs++;
            if (aid != 0 && !accIds.contains(aid)) st.repairedRefs++;
        }

        JSONArray budgets0 = root.optJSONArray("budgets");
        if (budgets0 != null) {
            for (int i = 0; i < budgets0.length(); i++) st.unknownKeys += countUnknown(budgets0.getJSONObject(i), BUDGET_KEYS);
        }
        JSONArray rec0 = root.optJSONArray("recurring");
        if (rec0 != null) {
            for (int i = 0; i < rec0.length(); i++) st.unknownKeys += countUnknown(rec0.getJSONObject(i), REC_KEYS);
        }
        JSONArray inst0 = root.optJSONArray("installments");
        if (inst0 != null) {
            for (int i = 0; i < inst0.length(); i++) st.unknownKeys += countUnknown(inst0.getJSONObject(i), INST_KEYS);
        }
        JSONObject settings0 = root.optJSONObject("settings");
        if (settings0 != null) st.unknownKeys += countUnknown(settings0, SETTINGS_KEYS);

        Repo repo = new Repo(ctx);
        SQLiteDatabase db = repo.db();
        db.beginTransaction();
        try {
            db.delete("entries", null, null);
            db.delete("categories", null, null);
            db.delete("accounts", null, null);
            db.delete("budgets", null, null);
            db.delete("recurring", null, null);
            db.delete("installments", null, null);

            for (int i = 0; i < cats.length(); i++) {
                JSONObject o = cats.getJSONObject(i);
                android.content.ContentValues v = new android.content.ContentValues();
                v.put("id", o.getLong("id"));
                v.put("name", o.optString("name", "تصنيف"));
                v.put("icon", o.optString("icon", "•"));
                v.put("color", o.optInt("color", 0xFF0E7C66));
                v.put("type", o.optInt("type", 0));
                v.put("cap", o.optLong("cap", 0));
                v.put("archived", o.optInt("archived", 0));
                v.put("sort", o.optInt("sort", i));
                db.insertOrThrow("categories", null, v);
                st.categories++;
            }
            for (int i = 0; i < accs.length(); i++) {
                JSONObject o = accs.getJSONObject(i);
                android.content.ContentValues v = new android.content.ContentValues();
                v.put("id", o.getLong("id"));
                v.put("name", o.optString("name", "حساب"));
                v.put("kind", o.optInt("kind", 0));
                v.put("opening", o.optLong("opening", 0));
                v.put("archived", o.optInt("archived", 0));
                db.insertOrThrow("accounts", null, v);
                st.accounts++;
            }
            for (int i = 0; i < entries.length(); i++) {
                JSONObject o = entries.getJSONObject(i);
                android.content.ContentValues v = new android.content.ContentValues();
                v.put("id", o.getLong("id"));
                v.put("type", o.optInt("type", 0));
                v.put("amount", o.getLong("amount"));
                long cid2 = o.optLong("category_id", 0);
                long aid2 = o.optLong("account_id", 0);
                v.put("category_id", catIds.contains(cid2) ? cid2 : 0);
                v.put("account_id", accIds.contains(aid2) ? aid2 : 0);
                v.put("ts", o.getLong("ts"));
                v.put("note", o.optString("note", ""));
                String ph = o.isNull("photo") ? null : o.optString("photo", null);
                if (ph != null && !ph.isEmpty()) {
                    if (photos != null && photos.containsKey(ph)) {
                        try {
                            writePhoto(ctx, ph, photos.get(ph));
                            st.photosIncluded++;
                        } catch (Throwable t) {
                            ph = null;
                            st.photosMissing++;
                        }
                    } else if (photoFile(ctx, ph).exists()) {
                        st.photosIncluded++;
                    } else {
                        ph = null;
                        st.photosMissing++;
                    }
                } else {
                    ph = null;
                }
                if (ph == null) v.putNull("photo");
                else v.put("photo", ph);
                v.put("recurring_id", o.optLong("recurring_id", 0));
                v.put("installment_id", o.optLong("installment_id", 0));
                v.put("created_ts", o.optLong("created_ts", o.getLong("ts")));
                db.insertOrThrow("entries", null, v);
                st.entries++;
            }
            JSONArray budgets = root.optJSONArray("budgets");
            if (budgets != null) {
                for (int i = 0; i < budgets.length(); i++) {
                    JSONObject o = budgets.getJSONObject(i);
                    android.content.ContentValues v = new android.content.ContentValues();
                    v.put("period", o.getString("period"));
                    v.put("total", o.getLong("total"));
                    db.insertWithOnConflict("budgets", null, v, SQLiteDatabase.CONFLICT_REPLACE);
                }
            }
            JSONArray rec = root.optJSONArray("recurring");
            if (rec != null) {
                for (int i = 0; i < rec.length(); i++) {
                    JSONObject o = rec.getJSONObject(i);
                    android.content.ContentValues v = new android.content.ContentValues();
                    v.put("id", o.getLong("id"));
                    v.put("name", o.optString("name", ""));
                    v.put("amount", o.optLong("amount", 0));
                    v.put("type", o.optInt("type", 0));
                    v.put("category_id", o.optLong("category_id", 0));
                    v.put("account_id", o.optLong("account_id", 0));
                    v.put("day", o.optInt("day", 1));
                    v.put("auto_add", o.optInt("auto_add", 1));
                    v.put("remind_days", o.optInt("remind_days", 1));
                    v.put("active", o.optInt("active", 1));
                    if (o.isNull("last_period")) v.putNull("last_period");
                    else v.put("last_period", o.optString("last_period", null));
                    db.insertOrThrow("recurring", null, v);
                    st.recurring++;
                }
            }
            JSONArray inst = root.optJSONArray("installments");
            if (inst != null) {
                for (int i = 0; i < inst.length(); i++) {
                    JSONObject o = inst.getJSONObject(i);
                    android.content.ContentValues v = new android.content.ContentValues();
                    v.put("id", o.getLong("id"));
                    v.put("name", o.optString("name", ""));
                    v.put("total", o.optLong("total", 0));
                    v.put("monthly", o.optLong("monthly", 0));
                    v.put("paid_months", o.optInt("paid_months", 0));
                    v.put("months", o.optInt("months", 1));
                    v.put("category_id", o.optLong("category_id", 0));
                    v.put("account_id", o.optLong("account_id", 0));
                    v.put("day", o.optInt("day", 1));
                    v.put("active", o.optInt("active", 1));
                    if (o.isNull("start_period")) v.putNull("start_period");
                    else v.put("start_period", o.optString("start_period", null));
                    db.insertOrThrow("installments", null, v);
                    st.installments++;
                }
            }
            JSONObject s = root.optJSONObject("settings");
            if (s != null) {
                Prefs p = Prefs.get(ctx);
                p.setCurrency(s.optString("currency", "ج.م"));
                p.setFirstDay(s.optInt("first_day", 1));
                p.setMonthBudget(s.optLong("month_budget", 0));
                p.setBudgetRolloverEnabled(s.optBoolean("budget_rollover", false));
                p.setReminderEnabled(s.optBoolean("reminder_on", true));
                p.setReminderMinute(s.optInt("reminder_min", 21 * 60));
                p.setBudgetAlerts(s.optBoolean("budget_alerts", true));
                p.setAutoPostRecurring(s.optBoolean("auto_post", true));
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return st;
    }

    // ------------------------------------------------------------ نسخة محلية وتلقائية

    // ------------------------------------------------------------ الصور

    public static File photosDir(Context ctx) {
        File d = new File(ctx.getFilesDir(), "photos");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static File photoFile(Context ctx, String name) {
        if (name == null || name.isEmpty() || name.contains("/") || name.contains("..")) return new File(photosDir(ctx), "__none__");
        return new File(photosDir(ctx), name);
    }

    /** بينسخ صورة من منتقي النظام لمجلد التطبيق ويرجع اسمها. */
    public static String savePhoto(Context ctx, java.io.InputStream in) throws Exception {
        String name = "p-" + System.currentTimeMillis() + ".jpg";
        File f = new File(photosDir(ctx), name);
        FileOutputStream fos = new FileOutputStream(f);
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
        fos.close();
        in.close();
        return name;
    }

    public static void writePhoto(Context ctx, String name, byte[] bytes) throws Exception {
        File f = photoFile(ctx, name);
        FileOutputStream fos = new FileOutputStream(f);
        fos.write(bytes);
        fos.close();
    }

    // ------------------------------------------------------------ ZIP

    public static byte[] toZip(Context ctx) throws Exception {
        String json = toJson(ctx);
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        ZipOutputStream z = new ZipOutputStream(bos);
        z.putNextEntry(new ZipEntry("backup.json"));
        z.write(json.getBytes("UTF-8"));
        z.closeEntry();
        File[] photos = photosDir(ctx).listFiles();
        if (photos != null) {
            for (File f : photos) {
                if (!f.isFile()) continue;
                z.putNextEntry(new ZipEntry("photos/" + f.getName()));
                java.io.FileInputStream in = new java.io.FileInputStream(f);
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) z.write(buf, 0, n);
                in.close();
                z.closeEntry();
            }
        }
        z.finish();
        z.close();
        return bos.toByteArray();
    }

    public static File localCopy(Context ctx) throws Exception {
        byte[] zip = toZip(ctx);
        File dir = new File(ctx.getFilesDir(), "backup");
        if (!dir.exists()) dir.mkdirs();
        File f = new File(dir, "masareefy-backup.zip");
        FileOutputStream fos = new FileOutputStream(f);
        fos.write(zip);
        fos.close();
        File daily = new File(dir, "masareefy-" + new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()) + ".zip");
        FileOutputStream fos2 = new FileOutputStream(daily);
        fos2.write(zip);
        fos2.close();
        prune(dir);
        return f;
    }

    public static File localCopy(Context ctx, String json) throws Exception {
        File dir = new File(ctx.getFilesDir(), "backup");
        if (!dir.exists()) dir.mkdirs();
        File f = new File(dir, "masareefy-backup.json");
        FileOutputStream fos = new FileOutputStream(f);
        fos.write(json.getBytes("UTF-8"));
        fos.close();
        return f;
    }

    public static void writeUriBytes(Context ctx, Uri uri, byte[] content) throws Exception {
        OutputStream os = ctx.getContentResolver().openOutputStream(uri, "wt");
        if (os == null) throw new Exception("مش قادر يفتح الملف على Drive");
        os.write(content);
        os.flush();
        os.close();
    }

    public static byte[] readUriBytes(Context ctx, Uri uri) throws Exception {
        InputStream in = ctx.getContentResolver().openInputStream(uri);
        if (in == null) throw new Exception("مش قادر يقرا الملف");
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return bos.toByteArray();
    }

    /** هل التطبيق لسه ماسك صلاحية الكتابة على الملف المربوط؟ */
    public static boolean hasBackupPermission(Context ctx) {
        String uriStr = Prefs.get(ctx).backupUri();
        if (uriStr == null || uriStr.isEmpty()) return false;
        try {
            Uri uri = Uri.parse(uriStr);
            for (android.content.UriPermission p : ctx.getContentResolver().getPersistedUriPermissions()) {
                if (p.getUri().equals(uri) && p.isWritePermission()) return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    public static File localCopyUnused(Context ctx, String json) throws Exception {
        File dir = new File(ctx.getFilesDir(), "backup");
        if (!dir.exists()) dir.mkdirs();
        File f = new File(dir, "masareefy-backup.json");
        FileOutputStream fos = new FileOutputStream(f);
        fos.write(json.getBytes("UTF-8"));
        fos.close();
        File daily = new File(dir, "masareefy-" + new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()) + ".json");
        FileOutputStream fos2 = new FileOutputStream(daily);
        fos2.write(json.getBytes("UTF-8"));
        fos2.close();
        prune(dir);
        return f;
    }

    private static void prune(File dir) {
        File[] fs = dir.listFiles();
        if (fs == null || fs.length <= 10) return;
        java.util.Arrays.sort(fs, new java.util.Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                return Long.compare(a.lastModified(), b.lastModified());
            }
        });
        for (int i = 0; i < fs.length - 10; i++) {
            //noinspection ResultOfMethodCallIgnored
            fs[i].delete();
        }
    }

    /** بيأجل النسخة التلقائية شوية عشان مش كل ضغطة تكتب ملف. */
    public static void scheduleAuto(final Context ctx) {
        if (!Prefs.get(ctx).autoBackup()) return;
        if (handler == null) handler = new Handler(Looper.getMainLooper());
        if (pending != null) handler.removeCallbacks(pending);
        pending = new Runnable() {
            @Override
            public void run() {
                autoBackupNow(ctx);
            }
        };
        handler.postDelayed(pending, 6000);
    }

    public static boolean autoBackupNow(Context ctx) {
        try {
            byte[] zip = toZip(ctx);
            File dir = new File(ctx.getFilesDir(), "backup");
            if (!dir.exists()) dir.mkdirs();
            FileOutputStream lf = new FileOutputStream(new File(dir, "masareefy-backup.zip"));
            lf.write(zip);
            lf.close();
            localCopy(ctx);
            String uri = Prefs.get(ctx).backupUri();
            if (uri != null && uri.length() > 0) {
                writeUriBytes(ctx, Uri.parse(uri), zip);
            }
            Prefs.get(ctx).setLastBackupAt(System.currentTimeMillis());
            Prefs.get(ctx).setLastBackupState("تمت");
            return true;
        } catch (Throwable t) {
            Prefs.get(ctx).setLastBackupState("فشلت: " + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage()));
            try {
                CrashLog.write(ctx, t);
            } catch (Throwable ignored) {
            }
            return false;
        }
    }

    public static void writeUri(Context ctx, Uri uri, String content) throws Exception {
        ContentResolver cr = ctx.getContentResolver();
        OutputStream os = cr.openOutputStream(uri, "wt");
        if (os == null) throw new Exception("مش قادر يفتح الملف على Drive");
        os.write(content.getBytes("UTF-8"));
        os.flush();
        os.close();
    }

    public static String readUri(Context ctx, Uri uri) throws Exception {
        ContentResolver cr = ctx.getContentResolver();
        InputStream in = cr.openInputStream(uri);
        if (in == null) throw new Exception("مش قادر يقرا الملف");
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return bos.toString("UTF-8");
    }

    public static String readFile(File f) throws Exception {
        FileInputStream in = new FileInputStream(f);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return bos.toString("UTF-8");
    }
}
