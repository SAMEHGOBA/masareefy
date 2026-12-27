package com.sam.masareefy;

import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** كل التواريخ بالـCalendar عشان التطبيق يشتغل من أندرويد 7 من غير أي مكتبات زيادة. */
public final class DateUtil {

    public static final String[] MONTHS_AR = {
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    };
    public static final String[] DAYS_AR = {
            "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    };

    private DateUtil() {}

    public static Calendar cal(long ts) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        return c;
    }

    public static long startOfDay(long ts) {
        Calendar c = cal(ts);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static long endOfDay(long ts) {
        return startOfDay(ts) + 86400000L - 1;
    }

    public static long at(int y, int m0, int d, int hour, int min) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(y, m0, d, hour, min, 0);
        return c.getTimeInMillis();
    }

    /** yyyy-MM-dd */
    public static String dayKey(long ts) {
        Calendar c = cal(ts);
        return String.format(Locale.US, "%04d-%02d-%02d",
                c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }

    /** بداية الفترة اللي فيها الوقت ده، على أساس أول يوم في الشهر اللي المستخدم اختاره. */
    public static long periodStart(long ts, int firstDay) {
        int fd = clampFirstDay(firstDay);
        Calendar c = cal(ts);
        int day = c.get(Calendar.DAY_OF_MONTH);
        if (day < fd) {
            c.add(Calendar.MONTH, -1);
        }
        c.set(Calendar.DAY_OF_MONTH, Math.min(fd, c.getActualMaximum(Calendar.DAY_OF_MONTH)));
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    /** نهاية الفترة (غير شاملة) */
    public static long periodEnd(long periodStartTs) {
        Calendar c = cal(periodStartTs);
        c.add(Calendar.MONTH, 1);
        return c.getTimeInMillis();
    }

    public static String periodKey(long periodStartTs) {
        Calendar c = cal(periodStartTs);
        return String.format(Locale.US, "%04d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1);
    }

    public static long periodStartFromKey(String key, int firstDay) {
        String[] p = key.split("-");
        int y = Integer.parseInt(p[0]);
        int m0 = Integer.parseInt(p[1]) - 1;
        int fd = clampFirstDay(firstDay);
        Calendar c = Calendar.getInstance();
        c.clear();
        int maxDay = 31;
        c.set(y, m0, 1, 0, 0, 0);
        maxDay = c.getActualMaximum(Calendar.DAY_OF_MONTH);
        c.set(Calendar.DAY_OF_MONTH, Math.min(fd, maxDay));
        return c.getTimeInMillis();
    }

    public static long addMonths(long ts, int n) {
        Calendar c = cal(ts);
        c.add(Calendar.MONTH, n);
        return c.getTimeInMillis();
    }

    public static int daysInPeriod(long periodStartTs) {
        long end = periodEnd(periodStartTs);
        return (int) Math.round((end - periodStartTs) / 86400000.0);
    }

    public static int daysLeftInPeriod(long periodStartTs, long now) {
        long end = periodEnd(periodStartTs);
        long today = startOfDay(now);
        int left = (int) Math.round((end - today) / 86400000.0);
        return Math.max(left, 0);
    }

    public static int daysBetween(long a, long b) {
        return (int) Math.round((startOfDay(b) - startOfDay(a)) / 86400000.0);
    }

    public static int clampFirstDay(int fd) {
        if (fd < 1) return 1;
        if (fd > 28) return 28;
        return fd;
    }

    /** "الأحد 27 ديسمبر" */
    public static String dayLabel(long ts) {
        Calendar c = cal(ts);
        int dow = c.get(Calendar.DAY_OF_WEEK) - 1;
        return DAYS_AR[dow] + " " + c.get(Calendar.DAY_OF_MONTH) + " " + MONTHS_AR[c.get(Calendar.MONTH)];
    }

    /** "27 ديسمبر 2026" */
    public static String fullDate(long ts) {
        Calendar c = cal(ts);
        return c.get(Calendar.DAY_OF_MONTH) + " " + MONTHS_AR[c.get(Calendar.MONTH)] + " " + c.get(Calendar.YEAR);
    }

    /** "ديسمبر 2026" من بداية فترة */
    public static String periodLabel(long periodStartTs) {
        Calendar c = cal(periodStartTs);
        return MONTHS_AR[c.get(Calendar.MONTH)] + " " + c.get(Calendar.YEAR);
    }

    public static String periodLabelShort(long periodStartTs) {
        Calendar c = cal(periodStartTs);
        return MONTHS_AR[c.get(Calendar.MONTH)];
    }

    /** "07:45 م" */
    public static String timeLabel(long ts) {
        Calendar c = cal(ts);
        int h = c.get(Calendar.HOUR_OF_DAY);
        int m = c.get(Calendar.MINUTE);
        String suffix = h < 12 ? "ص" : "م";
        int h12 = h % 12;
        if (h12 == 0) h12 = 12;
        return String.format(Locale.US, "%02d:%02d %s", h12, m, suffix);
    }

    public static boolean sameDay(long a, long b) {
        return dayKey(a).equals(dayKey(b));
    }

    public static boolean isToday(long ts) {
        return sameDay(ts, System.currentTimeMillis());
    }

    /** نص نسبي: النهاردة / إمبارح / التاريخ */
    public static String relativeDay(long ts) {
        long today = startOfDay(System.currentTimeMillis());
        long d = startOfDay(ts);
        if (d == today) return "النهاردة";
        if (d == today - 86400000L) return "إمبارح";
        if (d == today + 86400000L) return "بكرة";
        return dayLabel(ts);
    }

    public static long now() {
        return System.currentTimeMillis();
    }

    /** للاختبارات: تحويل Date لـts */
    public static long ts(Date d) {
        return d.getTime();
    }
}
