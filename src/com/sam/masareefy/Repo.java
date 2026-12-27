package com.sam.masareefy;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** كل قراءة وكتابة في قاعدة البيانات من هنا. */
public class Repo {

    private static Db sharedDb;
    private static Context sharedCtx;

    private final Db helper;
    private final Context ctx;

    public Repo(Context ctx) {
        this.ctx = ctx.getApplicationContext();
        this.helper = shared(this.ctx);
    }

    /** اتصال واحد بس بقاعدة البيانات، عشان خيط الخلفية وأول شاشة ما يتخانقوش على إنشاء الجداول. */
    private static synchronized Db shared(Context appCtx) {
        if (sharedDb == null || sharedCtx != appCtx) {
            sharedDb = new Db(appCtx);
            sharedCtx = appCtx;
        }
        return sharedDb;
    }

    public SQLiteDatabase db() {
        return helper.getWritableDatabase();
    }

    private Prefs prefs() {
        return Prefs.get(ctx);
    }

    // ---------------------------------------------------------------- تصنيفات

    public List<Models.Category> categories(int type, boolean includeArchived) {
        List<Models.Category> out = new ArrayList<>();
        String where = "type=" + type + (includeArchived ? "" : " AND archived=0");
        Cursor c = db().query("categories", null, where, null, null, null, "sort, id");
        try {
            while (c.moveToNext()) out.add(readCategory(c));
        } finally {
            c.close();
        }
        return out;
    }

    public List<Models.Category> allCategories() {
        List<Models.Category> out = new ArrayList<>();
        Cursor c = db().query("categories", null, null, null, null, null, "type, sort, id");
        try {
            while (c.moveToNext()) out.add(readCategory(c));
        } finally {
            c.close();
        }
        return out;
    }

    private Models.Category readCategory(Cursor c) {
        Models.Category k = new Models.Category();
        k.id = c.getLong(c.getColumnIndexOrThrow("id"));
        k.name = str(c, "name");
        k.icon = str(c, "icon");
        k.color = c.getInt(c.getColumnIndexOrThrow("color"));
        k.type = c.getInt(c.getColumnIndexOrThrow("type"));
        k.cap = c.getLong(c.getColumnIndexOrThrow("cap"));
        k.archived = c.getInt(c.getColumnIndexOrThrow("archived")) != 0;
        k.sort = c.getInt(c.getColumnIndexOrThrow("sort"));
        return k;
    }

    public Models.Category category(long id) {
        Cursor c = db().query("categories", null, "id=?", new String[]{String.valueOf(id)}, null, null, null);
        try {
            return c.moveToFirst() ? readCategory(c) : null;
        } finally {
            c.close();
        }
    }

    public long addCategory(Models.Category k) {
        ContentValues v = new ContentValues();
        v.put("name", k.name);
        v.put("icon", k.icon);
        v.put("color", k.color);
        v.put("type", k.type);
        v.put("cap", k.cap);
        v.put("archived", k.archived ? 1 : 0);
        v.put("sort", k.sort);
        return db().insert("categories", null, v);
    }

    public void updateCategory(Models.Category k) {
        ContentValues v = new ContentValues();
        v.put("name", k.name);
        v.put("icon", k.icon);
        v.put("color", k.color);
        v.put("type", k.type);
        v.put("cap", k.cap);
        v.put("archived", k.archived ? 1 : 0);
        v.put("sort", k.sort);
        db().update("categories", v, "id=?", new String[]{String.valueOf(k.id)});
    }

    public void archiveCategory(long id, boolean archived) {
        ContentValues v = new ContentValues();
        v.put("archived", archived ? 1 : 0);
        db().update("categories", v, "id=?", new String[]{String.valueOf(id)});
    }

    public int countEntriesInCategory(long id) {
        Cursor c = db().rawQuery("SELECT COUNT(*) FROM entries WHERE category_id=?", new String[]{String.valueOf(id)});
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    // ---------------------------------------------------------------- حسابات

    public List<Models.Account> accounts(boolean includeArchived) {
        List<Models.Account> out = new ArrayList<>();
        Cursor c = db().query("accounts", null, includeArchived ? null : "archived=0", null, null, null, "id");
        try {
            while (c.moveToNext()) {
                Models.Account a = new Models.Account();
                a.id = c.getLong(c.getColumnIndexOrThrow("id"));
                a.name = str(c, "name");
                a.kind = c.getInt(c.getColumnIndexOrThrow("kind"));
                a.opening = c.getLong(c.getColumnIndexOrThrow("opening"));
                a.archived = c.getInt(c.getColumnIndexOrThrow("archived")) != 0;
                out.add(a);
            }
        } finally {
            c.close();
        }
        return out;
    }

    public Models.Account account(long id) {
        Cursor c = db().query("accounts", null, "id=?", new String[]{String.valueOf(id)}, null, null, null);
        try {
            if (!c.moveToFirst()) return null;
            Models.Account a = new Models.Account();
            a.id = c.getLong(c.getColumnIndexOrThrow("id"));
            a.name = str(c, "name");
            a.kind = c.getInt(c.getColumnIndexOrThrow("kind"));
            a.opening = c.getLong(c.getColumnIndexOrThrow("opening"));
            a.archived = c.getInt(c.getColumnIndexOrThrow("archived")) != 0;
            return a;
        } finally {
            c.close();
        }
    }

    public long addAccount(Models.Account a) {
        ContentValues v = new ContentValues();
        v.put("name", a.name);
        v.put("kind", a.kind);
        v.put("opening", a.opening);
        v.put("archived", a.archived ? 1 : 0);
        return db().insert("accounts", null, v);
    }

    public void updateAccount(Models.Account a) {
        ContentValues v = new ContentValues();
        v.put("name", a.name);
        v.put("kind", a.kind);
        v.put("opening", a.opening);
        v.put("archived", a.archived ? 1 : 0);
        db().update("accounts", v, "id=?", new String[]{String.valueOf(a.id)});
    }

    public long accountBalance(long accountId) {
        Models.Account a = account(accountId);
        long opening = a == null ? 0 : a.opening;
        Cursor c = db().rawQuery(
                "SELECT COALESCE(SUM(CASE WHEN type=1 THEN amount WHEN type=3 THEN amount ELSE 0 END),0) - " +
                        "COALESCE(SUM(CASE WHEN type=0 THEN amount WHEN type=2 THEN amount ELSE 0 END),0) " +
                        "FROM entries WHERE account_id=?",
                new String[]{String.valueOf(accountId)});
        try {
            return opening + (c.moveToFirst() ? c.getLong(0) : 0);
        } finally {
            c.close();
        }
    }

    public long totalBalance() {
        long sum = 0;
        for (Models.Account a : accounts(false)) sum += accountBalance(a.id);
        return sum;
    }

    // ---------------------------------------------------------------- حركات

    public long addEntry(Models.Entry e) {
        ContentValues v = entryValues(e);
        v.put("created_ts", e.createdTs == 0 ? System.currentTimeMillis() : e.createdTs);
        return db().insert("entries", null, v);
    }

    public void updateEntry(Models.Entry e) {
        db().update("entries", entryValues(e), "id=?", new String[]{String.valueOf(e.id)});
    }

    private ContentValues entryValues(Models.Entry e) {
        ContentValues v = new ContentValues();
        v.put("type", e.type);
        v.put("amount", e.amount);
        v.put("category_id", e.categoryId);
        v.put("account_id", e.accountId);
        v.put("ts", e.ts);
        v.put("note", e.note == null ? "" : e.note);
        if (e.photo == null) v.putNull("photo");
        else v.put("photo", e.photo);
        v.put("recurring_id", e.recurringId);
        v.put("installment_id", e.installmentId);
        return v;
    }

    public void deleteEntry(long id) {
        db().delete("entries", "id=?", new String[]{String.valueOf(id)});
    }

    public Models.Entry entry(long id) {
        Cursor c = db().query("entries", null, "id=?", new String[]{String.valueOf(id)}, null, null, null);
        try {
            return c.moveToFirst() ? readEntry(c) : null;
        } finally {
            c.close();
        }
    }

    private Models.Entry readEntry(Cursor c) {
        Models.Entry e = new Models.Entry();
        e.id = c.getLong(c.getColumnIndexOrThrow("id"));
        e.type = c.getInt(c.getColumnIndexOrThrow("type"));
        e.amount = c.getLong(c.getColumnIndexOrThrow("amount"));
        e.categoryId = c.getLong(c.getColumnIndexOrThrow("category_id"));
        e.accountId = c.getLong(c.getColumnIndexOrThrow("account_id"));
        e.ts = c.getLong(c.getColumnIndexOrThrow("ts"));
        e.note = str(c, "note");
        int pi = c.getColumnIndexOrThrow("photo");
        e.photo = c.isNull(pi) ? null : c.getString(pi);
        e.recurringId = c.getLong(c.getColumnIndexOrThrow("recurring_id"));
        e.installmentId = c.getLong(c.getColumnIndexOrThrow("installment_id"));
        e.createdTs = c.getLong(c.getColumnIndexOrThrow("created_ts"));
        return e;
    }

    public List<Models.Entry> entries(long fromTs, long toTs) {
        List<Models.Entry> out = new ArrayList<>();
        Cursor c = db().query("entries", null, "ts>=? AND ts<?",
                new String[]{String.valueOf(fromTs), String.valueOf(toTs)}, null, null, "ts DESC, id DESC");
        try {
            while (c.moveToNext()) out.add(readEntry(c));
        } finally {
            c.close();
        }
        return out;
    }

    public List<Models.Entry> recent(int limit) {
        List<Models.Entry> out = new ArrayList<>();
        Cursor c = db().query("entries", null, null, null, null, null, "ts DESC, id DESC", String.valueOf(limit));
        try {
            while (c.moveToNext()) out.add(readEntry(c));
        } finally {
            c.close();
        }
        return out;
    }

    public long sum(long fromTs, long toTs, int... types) {
        StringBuilder in = new StringBuilder();
        for (int i = 0; i < types.length; i++) {
            if (i > 0) in.append(',');
            in.append(types[i]);
        }
        Cursor c = db().rawQuery("SELECT COALESCE(SUM(amount),0) FROM entries WHERE ts>=? AND ts<? AND type IN (" + in + ")",
                new String[]{String.valueOf(fromTs), String.valueOf(toTs)});
        try {
            return c.moveToFirst() ? c.getLong(0) : 0;
        } finally {
            c.close();
        }
    }

    public long expenseTotal(long fromTs, long toTs) {
        return sum(fromTs, toTs, Models.TYPE_EXPENSE);
    }

    public long incomeTotal(long fromTs, long toTs) {
        return sum(fromTs, toTs, Models.TYPE_INCOME);
    }

    public int count(long fromTs, long toTs) {
        Cursor c = db().rawQuery("SELECT COUNT(*) FROM entries WHERE ts>=? AND ts<? AND type IN (0,1)",
                new String[]{String.valueOf(fromTs), String.valueOf(toTs)});
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    /** مجموع المصاريف لكل تصنيف، الأكبر الأول. */
    public LinkedHashMap<Long, Long> byCategory(long fromTs, long toTs, int type) {
        LinkedHashMap<Long, Long> out = new LinkedHashMap<>();
        Cursor c = db().rawQuery(
                "SELECT category_id, SUM(amount) AS s FROM entries WHERE ts>=? AND ts<? AND type=? " +
                        "GROUP BY category_id ORDER BY s DESC",
                new String[]{String.valueOf(fromTs), String.valueOf(toTs), String.valueOf(type)});
        try {
            while (c.moveToNext()) out.put(c.getLong(0), c.getLong(1));
        } finally {
            c.close();
        }
        return out;
    }

    public long categorySpend(long categoryId, long fromTs, long toTs) {
        Cursor c = db().rawQuery("SELECT COALESCE(SUM(amount),0) FROM entries WHERE category_id=? AND ts>=? AND ts<? AND type=0",
                new String[]{String.valueOf(categoryId), String.valueOf(fromTs), String.valueOf(toTs)});
        try {
            return c.moveToFirst() ? c.getLong(0) : 0;
        } finally {
            c.close();
        }
    }

    /** يوم ← مجموع المصاريف، مرتب بالتاريخ */
    public LinkedHashMap<Long, Long> byDay(long fromTs, long toTs) {
        LinkedHashMap<Long, Long> out = new LinkedHashMap<>();
        Cursor c = db().rawQuery(
                "SELECT ts, amount FROM entries WHERE ts>=? AND ts<? AND type=0 ORDER BY ts",
                new String[]{String.valueOf(fromTs), String.valueOf(toTs)});
        try {
            while (c.moveToNext()) {
                long day = DateUtil.startOfDay(c.getLong(0));
                Long cur = out.get(day);
                out.put(day, (cur == null ? 0 : cur) + c.getLong(1));
            }
        } finally {
            c.close();
        }
        return out;
    }

    /** أعلى مصروف واحد في الفترة */
    public Models.Entry biggestExpense(long fromTs, long toTs) {
        Cursor c = db().query("entries", null, "ts>=? AND ts<? AND type=0",
                new String[]{String.valueOf(fromTs), String.valueOf(toTs)}, null, null, "amount DESC", "1");
        try {
            return c.moveToFirst() ? readEntry(c) : null;
        } finally {
            c.close();
        }
    }

    /** آخر n فترة: [بداية الفترة, مصاريف, دخل] */
    public List<long[]> monthlyTotals(int periods, int firstDay, long now) {
        List<long[]> out = new ArrayList<>();
        long start = DateUtil.periodStart(now, firstDay);
        for (int i = periods - 1; i >= 0; i--) {
            long ps = DateUtil.addMonths(start, -i);
            long pe = DateUtil.periodEnd(ps);
            out.add(new long[]{ps, expenseTotal(ps, pe), incomeTotal(ps, pe)});
        }
        return out;
    }

    public List<Models.Entry> search(String q, long fromTs, long toTs, long categoryId, long accountId, long minAmt, long maxAmt) {
        StringBuilder w = new StringBuilder("ts>=? AND ts<? AND type IN (0,1)");
        List<String> args = new ArrayList<>();
        args.add(String.valueOf(fromTs));
        args.add(String.valueOf(toTs));
        if (q != null && !q.trim().isEmpty()) {
            w.append(" AND note LIKE ?");
            args.add("%" + q.trim() + "%");
        }
        if (categoryId > 0) {
            w.append(" AND category_id=?");
            args.add(String.valueOf(categoryId));
        }
        if (accountId > 0) {
            w.append(" AND account_id=?");
            args.add(String.valueOf(accountId));
        }
        if (minAmt > 0) {
            w.append(" AND amount>=?");
            args.add(String.valueOf(minAmt));
        }
        if (maxAmt > 0) {
            w.append(" AND amount<=?");
            args.add(String.valueOf(maxAmt));
        }
        List<Models.Entry> out = new ArrayList<>();
        Cursor c = db().query("entries", null, w.toString(), args.toArray(new String[0]), null, null, "ts DESC, id DESC", "500");
        try {
            while (c.moveToNext()) out.add(readEntry(c));
        } finally {
            c.close();
        }
        return out;
    }

    // ---------------------------------------------------------------- ميزانية

    public long budgetFor(String periodKey) {
        Cursor c = db().query("budgets", new String[]{"total"}, "period=?", new String[]{periodKey}, null, null, null);
        try {
            if (c.moveToFirst()) return c.getLong(0);
        } finally {
            c.close();
        }
        return prefs().monthBudget();
    }

    /** الفاضل اللي بيتنقل من الفترة اللي فاتت (لو الترحيل مفعّل). */
    public long carryOver(long periodStartTs) {
        if (!prefs().budgetRolloverEnabled()) return 0;
        long prev = DateUtil.addMonths(periodStartTs, -1);
        long prevBudget = budgetFor(DateUtil.periodKey(prev));
        if (prevBudget <= 0) return 0;
        long prevSpent = expenseTotal(prev, DateUtil.periodEnd(prev));
        long left = prevBudget - prevSpent;
        return left > 0 ? left : 0;
    }

    /** الميزانية الفعلية للفترة = المحددة + المرحّل من الشهر اللي فات. */
    public long effectiveBudget(long periodStartTs) {
        long base = budgetFor(DateUtil.periodKey(periodStartTs));
        if (base <= 0) return 0;
        return base + carryOver(periodStartTs);
    }

    public void setBudgetFor(String periodKey, long total) {
        ContentValues v = new ContentValues();
        v.put("period", periodKey);
        v.put("total", total);
        db().insertWithOnConflict("budgets", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // ---------------------------------------------------------------- التزامات متكررة

    public List<Models.Recurring> recurring() {
        List<Models.Recurring> out = new ArrayList<>();
        Cursor c = db().query("recurring", null, null, null, null, null, "day, id");
        try {
            while (c.moveToNext()) {
                Models.Recurring r = new Models.Recurring();
                r.id = c.getLong(c.getColumnIndexOrThrow("id"));
                r.name = str(c, "name");
                r.amount = c.getLong(c.getColumnIndexOrThrow("amount"));
                r.type = c.getInt(c.getColumnIndexOrThrow("type"));
                r.categoryId = c.getLong(c.getColumnIndexOrThrow("category_id"));
                r.accountId = c.getLong(c.getColumnIndexOrThrow("account_id"));
                r.day = c.getInt(c.getColumnIndexOrThrow("day"));
                r.autoAdd = c.getInt(c.getColumnIndexOrThrow("auto_add")) != 0;
                r.remindDays = c.getInt(c.getColumnIndexOrThrow("remind_days"));
                r.active = c.getInt(c.getColumnIndexOrThrow("active")) != 0;
                int pi = c.getColumnIndexOrThrow("last_period");
                r.lastPeriod = c.isNull(pi) ? null : c.getString(pi);
                out.add(r);
            }
        } finally {
            c.close();
        }
        return out;
    }

    public long addRecurring(Models.Recurring r) {
        return db().insert("recurring", null, recurringValues(r));
    }

    public void updateRecurring(Models.Recurring r) {
        db().update("recurring", recurringValues(r), "id=?", new String[]{String.valueOf(r.id)});
    }

    private ContentValues recurringValues(Models.Recurring r) {
        ContentValues v = new ContentValues();
        v.put("name", r.name);
        v.put("amount", r.amount);
        v.put("type", r.type);
        v.put("category_id", r.categoryId);
        v.put("account_id", r.accountId);
        v.put("day", r.day);
        v.put("auto_add", r.autoAdd ? 1 : 0);
        v.put("remind_days", r.remindDays);
        v.put("active", r.active ? 1 : 0);
        if (r.lastPeriod == null) v.putNull("last_period");
        else v.put("last_period", r.lastPeriod);
        return v;
    }

    public void deleteRecurring(long id) {
        db().delete("recurring", "id=?", new String[]{String.valueOf(id)});
    }

    // ---------------------------------------------------------------- أقساط

    public List<Models.Installment> installments() {
        List<Models.Installment> out = new ArrayList<>();
        Cursor c = db().query("installments", null, null, null, null, null, "active DESC, id");
        try {
            while (c.moveToNext()) {
                Models.Installment in = new Models.Installment();
                in.id = c.getLong(c.getColumnIndexOrThrow("id"));
                in.name = str(c, "name");
                in.total = c.getLong(c.getColumnIndexOrThrow("total"));
                in.monthly = c.getLong(c.getColumnIndexOrThrow("monthly"));
                in.paidMonths = c.getInt(c.getColumnIndexOrThrow("paid_months"));
                in.months = c.getInt(c.getColumnIndexOrThrow("months"));
                in.categoryId = c.getLong(c.getColumnIndexOrThrow("category_id"));
                in.accountId = c.getLong(c.getColumnIndexOrThrow("account_id"));
                in.day = c.getInt(c.getColumnIndexOrThrow("day"));
                in.active = c.getInt(c.getColumnIndexOrThrow("active")) != 0;
                int pi = c.getColumnIndexOrThrow("start_period");
                in.startPeriod = c.isNull(pi) ? null : c.getString(pi);
                out.add(in);
            }
        } finally {
            c.close();
        }
        return out;
    }

    public long addInstallment(Models.Installment in) {
        return db().insert("installments", null, installmentValues(in));
    }

    public void updateInstallment(Models.Installment in) {
        db().update("installments", installmentValues(in), "id=?", new String[]{String.valueOf(in.id)});
    }

    private ContentValues installmentValues(Models.Installment in) {
        ContentValues v = new ContentValues();
        v.put("name", in.name);
        v.put("total", in.total);
        v.put("monthly", in.monthly);
        v.put("paid_months", in.paidMonths);
        v.put("months", in.months);
        v.put("category_id", in.categoryId);
        v.put("account_id", in.accountId);
        v.put("day", in.day);
        v.put("active", in.active ? 1 : 0);
        if (in.startPeriod == null) v.putNull("start_period");
        else v.put("start_period", in.startPeriod);
        return v;
    }

    public void deleteInstallment(long id) {
        db().delete("installments", "id=?", new String[]{String.valueOf(id)});
    }

    // ---------------------------------------------------------------- meta

    public String meta(String k) {
        Cursor c = db().query("meta", new String[]{"v"}, "k=?", new String[]{k}, null, null, null);
        try {
            return c.moveToFirst() ? c.getString(0) : null;
        } finally {
            c.close();
        }
    }

    public void setMeta(String k, String v) {
        ContentValues cv = new ContentValues();
        cv.put("k", k);
        cv.put("v", v);
        db().insertWithOnConflict("meta", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // ---------------------------------------------------------------- ترحيل تلقائي

    /**
     * بيضيف الحركات المستحقة: الالتزامات المتكررة والأقساط اللي فات ميعادها في الفترة الحالية.
     * بيرجع عدد الحركات اللي اتضافت.
     */
    public int postDue(long now) {
        int added = 0;
        int firstDay = prefs().firstDay();
        long ps = DateUtil.periodStart(now, firstDay);
        String period = DateUtil.periodKey(ps);
        int todayDom = DateUtil.cal(now).get(Calendar.DAY_OF_MONTH);
        boolean autoPost = prefs().autoPostRecurring();

        for (Models.Recurring r : recurring()) {
            if (!r.active || !r.autoAdd || !autoPost) continue;
            if (period.equals(r.lastPeriod)) continue;
            if (todayDom < Math.min(r.day, 28)) continue;
            Models.Entry e = new Models.Entry();
            e.type = r.type;
            e.amount = r.amount;
            e.categoryId = r.categoryId;
            e.accountId = r.accountId;
            e.ts = dueTs(ps, r.day);
            e.note = r.name;
            e.recurringId = r.id;
            addEntry(e);
            r.lastPeriod = period;
            updateRecurring(r);
            added++;
        }

        for (Models.Installment in : installments()) {
            if (!in.active || !autoPost) continue;
            if (in.paidMonths >= in.months) continue;
            if (in.startPeriod == null) {
                in.startPeriod = period;
                updateInstallment(in);
                continue;
            }
            if (period.equals(in.startPeriod)) continue;
            if (todayDom < Math.min(in.day, 28)) continue;
            Models.Entry e = new Models.Entry();
            e.type = Models.TYPE_EXPENSE;
            e.amount = in.monthly;
            e.categoryId = in.categoryId;
            e.accountId = in.accountId;
            e.ts = dueTs(ps, in.day);
            e.note = in.name + " (قسط)";
            e.installmentId = in.id;
            addEntry(e);
            in.paidMonths++;
            if (in.paidMonths >= in.months) in.active = false;
            updateInstallment(in);
            added++;
        }
        return added;
    }

    private long dueTs(long periodStart, int day) {
        java.util.Calendar c = DateUtil.cal(periodStart);
        int max = c.getActualMaximum(java.util.Calendar.DAY_OF_MONTH);
        c.set(java.util.Calendar.DAY_OF_MONTH, Math.min(Math.max(day, 1), max));
        c.set(java.util.Calendar.HOUR_OF_DAY, 9);
        c.set(java.util.Calendar.MINUTE, 0);
        c.set(java.util.Calendar.SECOND, 0);
        c.set(java.util.Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    /** الالتزامات المستحقة خلال عدد أيام من النهاردة. */
    public List<Object[]> upcoming(int days) {
        List<Object[]> out = new ArrayList<>();
        long now = System.currentTimeMillis();
        long todayStart = DateUtil.startOfDay(now);
        for (Models.Recurring r : recurring()) {
            if (!r.active) continue;
            long due = nextDue(r.day, todayStart);
            int inDays = DateUtil.daysBetween(todayStart, due);
            if (inDays <= days) out.add(new Object[]{r, due, inDays});
        }
        for (Models.Installment in : installments()) {
            if (!in.active) continue;
            long due = nextDue(in.day, todayStart);
            int inDays = DateUtil.daysBetween(todayStart, due);
            if (inDays <= days) out.add(new Object[]{in, due, inDays});
        }
        return out;
    }

    private long nextDue(int day, long todayStart) {
        java.util.Calendar c = DateUtil.cal(todayStart);
        int dom = c.get(java.util.Calendar.DAY_OF_MONTH);
        if (dom > Math.min(day, 28)) {
            c.add(java.util.Calendar.MONTH, 1);
        }
        int max = c.getActualMaximum(java.util.Calendar.DAY_OF_MONTH);
        c.set(java.util.Calendar.DAY_OF_MONTH, Math.min(Math.max(day, 1), max));
        return c.getTimeInMillis();
    }

    private static String str(Cursor c, String col) {
        int i = c.getColumnIndexOrThrow(col);
        return c.isNull(i) ? "" : c.getString(i);
    }
}
