package com.sam.masareefy;

import android.content.Context;
import android.content.SharedPreferences;

/** إعدادات التطبيق. المبالغ بتتخزن بالقرش دايمًا. */
public final class Prefs {

    private static final String FILE = "masareefy_prefs";
    private static volatile Prefs instance;

    public static final int THEME_SYSTEM = 0;
    public static final int THEME_LIGHT = 1;
    public static final int THEME_DARK = 2;

    private final SharedPreferences sp;

    private Prefs(Context ctx) {
        sp = ctx.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static Prefs get(Context ctx) {
        if (instance == null) {
            synchronized (Prefs.class) {
                if (instance == null) instance = new Prefs(ctx);
            }
        }
        return instance;
    }

    /** للاستخدام في Money.fmt من غير Context. */
    public static String currencyStatic() {
        return instance == null ? "ج.م" : instance.currency();
    }

    public String currency() {
        return sp.getString("currency", "ج.م");
    }

    public void setCurrency(String c) {
        sp.edit().putString("currency", c).apply();
    }

    public int firstDay() {
        return DateUtil.clampFirstDay(sp.getInt("first_day", 1));
    }

    public void setFirstDay(int d) {
        sp.edit().putInt("first_day", DateUtil.clampFirstDay(d)).apply();
    }

    public int theme() {
        return sp.getInt("theme", THEME_SYSTEM);
    }

    public void setTheme(int t) {
        sp.edit().putInt("theme", t).apply();
    }

    public boolean hideAmounts() {
        return sp.getBoolean("hide_amounts", false);
    }

    public void setHideAmounts(boolean v) {
        sp.edit().putBoolean("hide_amounts", v).apply();
    }

    public String pinHash() {
        return sp.getString("pin_hash", null);
    }

    public void setPinHash(String h) {
        if (h == null) sp.edit().remove("pin_hash").apply();
        else sp.edit().putString("pin_hash", h).apply();
    }

    public boolean reminderEnabled() {
        return sp.getBoolean("reminder_on", true);
    }

    public void setReminderEnabled(boolean v) {
        sp.edit().putBoolean("reminder_on", v).apply();
    }

    /** دقايق من نص الليل */
    public int reminderMinute() {
        return sp.getInt("reminder_min", 21 * 60);
    }

    public void setReminderMinute(int m) {
        sp.edit().putInt("reminder_min", m).apply();
    }

    public boolean budgetAlerts() {
        return sp.getBoolean("budget_alerts", true);
    }

    public void setBudgetAlerts(boolean v) {
        sp.edit().putBoolean("budget_alerts", v).apply();
    }

    public boolean autoBackup() {
        return sp.getBoolean("auto_backup", false);
    }

    public void setAutoBackup(boolean v) {
        sp.edit().putBoolean("auto_backup", v).apply();
    }

    public String backupUri() {
        return sp.getString("backup_uri", null);
    }

    public void setBackupUri(String uri) {
        sp.edit().putString("backup_uri", uri).apply();
    }

    public long lastBackupAt() {
        return sp.getLong("last_backup_at", 0);
    }

    public void setLastBackupAt(long t) {
        sp.edit().putLong("last_backup_at", t).apply();
    }

    public String lastBackupState() {
        return sp.getString("last_backup_state", "");
    }

    public void setLastBackupState(String s) {
        sp.edit().putString("last_backup_state", s).apply();
    }

    public boolean autoPostRecurring() {
        return sp.getBoolean("auto_post", true);
    }

    public void setAutoPostRecurring(boolean v) {
        sp.edit().putBoolean("auto_post", v).apply();
    }

    public long rollover() {
        return sp.getLong("rollover", 0);
    }

    public void setRollover(long v) {
        sp.edit().putLong("rollover", v).apply();
    }

    public long monthBudget() {
        return sp.getLong("month_budget", 0);
    }

    public void setMonthBudget(long v) {
        sp.edit().putLong("month_budget", v).apply();
    }

    public boolean budgetRolloverEnabled() {
        return sp.getBoolean("budget_rollover", false);
    }

    public void setBudgetRolloverEnabled(boolean v) {
        sp.edit().putBoolean("budget_rollover", v).apply();
    }

    public boolean onboarded() {
        return sp.getBoolean("onboarded", false);
    }

    public void setOnboarded(boolean v) {
        sp.edit().putBoolean("onboarded", v).apply();
    }

    public long lastUpdateCheck() {
        return sp.getLong("last_update_check", 0);
    }

    public void setLastUpdateCheck(long t) {
        sp.edit().putLong("last_update_check", t).apply();
    }

    /** الإصدار اللي المستخدم قال «لاحقًا» عليه، عشان ما نزعّجوش بيه تاني. */
    public String dismissedUpdate() {
        return sp.getString("dismissed_update", "");
    }

    public void setDismissedUpdate(String version) {
        sp.edit().putString("dismissed_update", version == null ? "" : version).apply();
    }
}
