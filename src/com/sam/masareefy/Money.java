package com.sam.masareefy;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** كل المبالغ في التطبيق بتتخزن بالقرش (long) ومفيش أي float في أي مكان. */
public final class Money {

    private static final DecimalFormat FMT;

    static {
        DecimalFormatSymbols sym = DecimalFormatSymbols.getInstance(Locale.US);
        sym.setGroupingSeparator(',');
        sym.setDecimalSeparator('.');
        FMT = new DecimalFormat("#,##0.00", sym);
    }

    private Money() {}

    /** "1,234.50" */
    public static String plain(long piastres) {
        String s = FMT.format(Math.abs(piastres) / 100.0);
        return piastres < 0 ? "-" + s : s;
    }

    /** "1,234.50 ج.م" */
    public static String fmt(long piastres) {
        return plain(piastres) + " " + Prefs.currencyStatic();
    }

    /** بدون كسور لو الكسور صفر: "1,234" أو "1,234.50" */
    public static String shortFmt(long piastres) {
        if (piastres % 100 == 0) {
            String s = new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.US))
                    .format(Math.abs(piastres) / 100);
            return piastres < 0 ? "-" + s : s;
        }
        return plain(piastres);
    }

    /** يحوّل نص المستخدم لمبلغ بالقرش. بيرجع -1 لو النص مش رقم. */
    public static long parse(String raw) {
        if (raw == null) return -1;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c >= '\u0660' && c <= '\u0669') {          // ٠١٢٣٤٥٦٧٨٩
                sb.append((char) ('0' + (c - '\u0660')));
            } else if (c >= '\u06F0' && c <= '\u06F9') {    // ۰۱۲۳۴۵۶۷۸۹
                sb.append((char) ('0' + (c - '\u06F0')));
            } else if (c == '\u066B') {                     // الفاصلة العشرية العربية
                sb.append('.');
            } else if ((c >= '0' && c <= '9') || c == '.' || c == ',') {
                sb.append(c);
            } else if (c == ' ' || c == '\u00A0') {
                continue;
            } else {
                return -1;
            }
        }
        String s = sb.toString();
        if (s.isEmpty()) return -1;

        int dot = s.indexOf('.');
        if (dot >= 0) {
            // فيه نقطة عشرية: أي فاصلة بعد كده أو قبله هي فاصل آلاف
            s = s.replace(",", "");
        } else if (s.indexOf(',') >= 0) {
            // فاصلة واحدة وآخرها رقمين أو أقل = عشرية، غير كده فاصل آلاف
            int lastComma = s.lastIndexOf(',');
            String tail = s.substring(lastComma + 1);
            if (s.indexOf(',') == lastComma && tail.length() <= 2 && tail.length() > 0) {
                s = s.substring(0, lastComma) + "." + tail;
            } else {
                s = s.replace(",", "");
            }
        }

        dot = s.indexOf('.');
        if (dot != s.lastIndexOf('.')) return -1;
        String whole, frac;
        if (dot < 0) {
            whole = s;
            frac = "";
        } else {
            whole = s.substring(0, dot);
            frac = s.substring(dot + 1);
        }
        if (whole.isEmpty()) whole = "0";
        if (whole.length() > 12) return -1;
        if (frac.length() > 2) return -1;   // مفيش قص صامت
        while (frac.length() < 2) frac = frac + "0";
        try {
            long w = Long.parseLong(whole);
            long f = Long.parseLong(frac);
            return w * 100 + f;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** نص لوحة الأرقام: بيبني "12.5" من اللي اتكتب. */
    public static String keypadAppend(String current, String key) {
        if (current == null) current = "";
        if (key.equals(".")) {
            if (current.contains(".")) return current;
            return current.isEmpty() ? "0." : current + ".";
        }
        int dot = current.indexOf('.');
        if (dot >= 0 && current.length() - dot - 1 >= 2) return current;   // أقصى خانتين عشريتين
        if (dot < 0 && current.length() >= 9) return current;              // حد للجزء الصحيح
        if (current.equals("0")) current = "";
        return current + key;
    }

    public static String keypadBack(String current) {
        if (current == null || current.isEmpty()) return "";
        return current.substring(0, current.length() - 1);
    }
}
