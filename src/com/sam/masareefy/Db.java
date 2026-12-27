package com.sam.masareefy;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class Db extends SQLiteOpenHelper {

    public static final String NAME = "masareefy.db";
    public static final int VERSION = 1;

    public Db(Context ctx) {
        super(ctx.getApplicationContext(), NAME, null, VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(false);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE categories(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "icon TEXT NOT NULL DEFAULT ''," +
                "color INTEGER NOT NULL DEFAULT 0," +
                "type INTEGER NOT NULL DEFAULT 0," +
                "cap INTEGER NOT NULL DEFAULT 0," +
                "archived INTEGER NOT NULL DEFAULT 0," +
                "sort INTEGER NOT NULL DEFAULT 0)");

        db.execSQL("CREATE TABLE accounts(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "kind INTEGER NOT NULL DEFAULT 0," +
                "opening INTEGER NOT NULL DEFAULT 0," +
                "archived INTEGER NOT NULL DEFAULT 0)");

        db.execSQL("CREATE TABLE entries(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "type INTEGER NOT NULL," +
                "amount INTEGER NOT NULL," +
                "category_id INTEGER NOT NULL DEFAULT 0," +
                "account_id INTEGER NOT NULL DEFAULT 0," +
                "ts INTEGER NOT NULL," +
                "note TEXT NOT NULL DEFAULT ''," +
                "photo TEXT," +
                "recurring_id INTEGER NOT NULL DEFAULT 0," +
                "installment_id INTEGER NOT NULL DEFAULT 0," +
                "created_ts INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX idx_entries_ts ON entries(ts)");
        db.execSQL("CREATE INDEX idx_entries_cat ON entries(category_id)");

        db.execSQL("CREATE TABLE budgets(period TEXT PRIMARY KEY, total INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE recurring(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "amount INTEGER NOT NULL," +
                "type INTEGER NOT NULL DEFAULT 0," +
                "category_id INTEGER NOT NULL DEFAULT 0," +
                "account_id INTEGER NOT NULL DEFAULT 0," +
                "day INTEGER NOT NULL DEFAULT 1," +
                "auto_add INTEGER NOT NULL DEFAULT 1," +
                "remind_days INTEGER NOT NULL DEFAULT 1," +
                "active INTEGER NOT NULL DEFAULT 1," +
                "last_period TEXT)");

        db.execSQL("CREATE TABLE installments(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "total INTEGER NOT NULL," +
                "monthly INTEGER NOT NULL," +
                "paid_months INTEGER NOT NULL DEFAULT 0," +
                "months INTEGER NOT NULL," +
                "category_id INTEGER NOT NULL DEFAULT 0," +
                "account_id INTEGER NOT NULL DEFAULT 0," +
                "day INTEGER NOT NULL DEFAULT 1," +
                "active INTEGER NOT NULL DEFAULT 1," +
                "start_period TEXT)");

        db.execSQL("CREATE TABLE meta(k TEXT PRIMARY KEY, v TEXT)");

        seed(db);
    }

    private void seed(SQLiteDatabase db) {
        Object[][] exp = {
                {"أكل وشرب", "🍽", 0xFFE4572E},
                {"مواصلات", "🚕", 0xFF2E86AB},
                {"فواتير", "💡", 0xFFF2A541},
                {"إيجار", "🏠", 0xFF6A4C93},
                {"صحة", "💊", 0xFFE0486B},
                {"تعليم", "📚", 0xFF3B7DD8},
                {"لبس", "👕", 0xFFB5179E},
                {"ترفيه", "🎬", 0xFF8E44AD},
                {"هدايا", "🎁", 0xFFD64545},
                {"اشتراكات", "📱", 0xFF1B998B},
                {"صيانة العربية", "🔧", 0xFF5C6B73},
                {"أخرى", "•", 0xFF7A8B8F}
        };
        for (int i = 0; i < exp.length; i++) {
            db.execSQL("INSERT INTO categories(name,icon,color,type,cap,archived,sort) VALUES(?,?,?,?,?,?,?)",
                    new Object[]{exp[i][0], exp[i][1], exp[i][2], 0, 0L, 0, i});
        }
        Object[][] inc = {
                {"مرتب", "💼", 0xFF1B8A5A},
                {"شغل حر", "🧾", 0xFF2A9D8F},
                {"دخل آخر", "➕", 0xFF52796F}
        };
        for (int i = 0; i < inc.length; i++) {
            db.execSQL("INSERT INTO categories(name,icon,color,type,cap,archived,sort) VALUES(?,?,?,?,?,?,?)",
                    new Object[]{inc[i][0], inc[i][1], inc[i][2], 1, 0L, 0, i});
        }
        db.execSQL("INSERT INTO accounts(name,kind,opening,archived) VALUES(?,?,?,?)",
                new Object[]{"كاش", Models.ACC_CASH, 0L, 0});
        db.execSQL("INSERT INTO accounts(name,kind,opening,archived) VALUES(?,?,?,?)",
                new Object[]{"محفظة الموبايل", Models.ACC_WALLET, 0L, 0});
        db.execSQL("INSERT INTO accounts(name,kind,opening,archived) VALUES(?,?,?,?)",
                new Object[]{"البنك", Models.ACC_BANK, 0L, 0});
        db.execSQL("INSERT INTO meta(k,v) VALUES('schema','1')");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // النسخة الأولى. أي ترقية مستقبلية تتحط هنا وتكون آمنة: تعديل بالزيادة بس، مفيش مسح.
        if (oldVersion < 1) {
            onCreate(db);
        }
    }
}
