package com.sam.masareefy;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** كل عناصر الواجهة بتتبني من هنا، والألوان بتتغير مع الثيم في مكان واحد. */
public final class Ui {

    public static int bg = 0xFFF4F6F8;
    public static int card = 0xFFFFFFFF;
    public static int accent = 0xFF0E7C66;
    public static int accentSoft = 0xFFE6F2EF;
    public static int text = 0xFF14211D;
    public static int muted = 0xFF5B6B66;
    public static int divider = 0xFFE6EAEC;
    public static int danger = 0xFFC0392B;
    public static int income = 0xFF1B8A5A;
    public static int warn = 0xFFD98324;
    public static int chip = 0xFFEEF2F4;

    public static boolean dark = false;

    private static Typeface regular;
    private static Typeface bold;
    public static boolean fontsLoadedFromAssets = false;
    public static boolean boldLoadedFromAssets = false;

    private Ui() {}

    public static void applyTheme(Context ctx, boolean isDark) {
        dark = isDark;
        if (isDark) {
            bg = 0xFF0E1512;
            card = 0xFF17211D;
            accent = 0xFF35C1A0;
            accentSoft = 0xFF14342C;
            text = 0xFFE8F0EC;
            muted = 0xFF9FB3AC;
            divider = 0xFF233029;
            danger = 0xFFEF6A5B;
            income = 0xFF4ED08C;
            warn = 0xFFE7A94B;
            chip = 0xFF1F2A26;
        } else {
            bg = 0xFFF4F6F8;
            card = 0xFFFFFFFF;
            accent = 0xFF0E7C66;
            accentSoft = 0xFFE6F2EF;
            text = 0xFF14211D;
            muted = 0xFF5B6B66;
            divider = 0xFFE6EAEC;
            danger = 0xFFC0392B;
            income = 0xFF1B8A5A;
            warn = 0xFFD98324;
            chip = 0xFFEEF2F4;
        }
        regular = loadFont(ctx, "fonts/Almarai-Regular.ttf", Typeface.NORMAL);
        bold = loadFont(ctx, "fonts/Almarai-Bold.ttf", Typeface.BOLD);
        fontsLoadedFromAssets = regular != null && regular != Typeface.DEFAULT;
        boldLoadedFromAssets = bold != null && bold != Typeface.DEFAULT;
    }

    private static Typeface loadFont(Context ctx, String path, int style) {
        try {
            Typeface tf = Typeface.createFromAsset(ctx.getAssets(), path);
            if (tf != null) return tf;
        } catch (Throwable ignored) {
        }
        try {
            return Typeface.create(Typeface.SANS_SERIF, style);
        } catch (Throwable t) {
            return Typeface.DEFAULT;
        }
    }

    public static Typeface font(boolean isBold) {
        if (isBold && bold != null) return bold;
        if (!isBold && regular != null) return regular;
        return Typeface.DEFAULT;
    }

    public static int dp(Context ctx, float v) {
        return (int) (v * ctx.getResources().getDisplayMetrics().density + 0.5f);
    }

    public static GradientDrawable round(Context ctx, int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(ctx, radiusDp));
        return d;
    }

    public static GradientDrawable roundStroke(Context ctx, int color, float radiusDp, int strokeColor, float strokeDp) {
        GradientDrawable d = round(ctx, color, radiusDp);
        d.setStroke(dp(ctx, strokeDp), strokeColor);
        return d;
    }

    public static TextView t(Context ctx, String s, float sp, int color, boolean isBold) {
        TextView v = new TextView(ctx);
        v.setText(s);
        v.setTextSize(sp);
        v.setTextColor(color);
        v.setTypeface(font(isBold));
        v.setIncludeFontPadding(false);
        return v;
    }

    public static TextView money(Context ctx, long piastres, float sp, int color) {
        return t(ctx, Money.fmt(piastres), sp, color, true);
    }

    public static LinearLayout v(Context ctx) {
        LinearLayout l = new LinearLayout(ctx);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout h(Context ctx) {
        LinearLayout l = new LinearLayout(ctx);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout card(Context ctx) {
        LinearLayout l = v(ctx);
        l.setBackground(round(ctx, card, 18));
        int p = dp(ctx, 14);
        l.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, 10);
        l.setLayoutParams(lp);
        l.setElevation(dp(ctx, 1));
        return l;
    }

    public static LinearLayout.LayoutParams lp(Context ctx, int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams lpW(Context ctx) {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    public static LinearLayout.LayoutParams lpWeight(Context ctx) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    public static View spacer(Context ctx, int heightDp) {
        View v = new View(ctx);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, heightDp)));
        return v;
    }

    public static View line(Context ctx) {
        View v = new View(ctx);
        v.setBackgroundColor(divider);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(ctx, 0.7f)));
        lp.topMargin = dp(ctx, 8);
        lp.bottomMargin = dp(ctx, 8);
        v.setLayoutParams(lp);
        return v;
    }

    public static TextView pill(Context ctx, String label, int color) {
        TextView v = t(ctx, label, 11.5f, color, true);
        v.setBackground(round(ctx, withAlpha(color, dark ? 0x2E : 0x1A), 9));
        int px = dp(ctx, 8);
        int py = dp(ctx, 4);
        v.setPadding(px, py, px, py);
        return v;
    }

    public static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    public static TextView button(Context ctx, String label, boolean filled, View.OnClickListener click) {
        TextView v = t(ctx, label, 14f, filled ? (dark ? 0xFF06231C : 0xFFFFFFFF) : accent, true);
        v.setGravity(Gravity.CENTER);
        v.setBackground(filled ? round(ctx, accent, 14) : roundStroke(ctx, 0x00000000, 14, accent, 1));
        int py = dp(ctx, 12);
        v.setPadding(dp(ctx, 14), py, dp(ctx, 14), py);
        v.setOnClickListener(click);
        v.setClickable(true);
        return v;
    }

    public static TextView smallButton(Context ctx, String label, int color) {
        TextView v = t(ctx, label, 12.5f, color, true);
        v.setGravity(Gravity.CENTER);
        v.setBackground(roundStroke(ctx, 0x00000000, 12, color, 1));
        int py = dp(ctx, 7);
        v.setPadding(dp(ctx, 12), py, dp(ctx, 12), py);
        v.setClickable(true);
        return v;
    }

    /** شريط أعلى الشاشة: رجوع + عنوان */
    public static void header(Activity a, String title, String subtitle) {
        FrameLayout host = a.findViewById(R.id.header);
        if (host == null) return;
        host.removeAllViews();
        host.setBackgroundColor(bg);
        LinearLayout row = h(a);
        row.setPadding(dp(a, 8), dp(a, 10), dp(a, 14), dp(a, 6));

        TextView back = t(a, "‹", 30f, text, false);
        back.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(a, 40), dp(a, 40));
        back.setLayoutParams(blp);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                a.onBackPressed();
            }
        });
        row.addView(back);

        LinearLayout titles = v(a);
        titles.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView tt = t(a, title, 19f, text, true);
        titles.addView(tt);
        if (subtitle != null && !subtitle.isEmpty()) {
            TextView st = t(a, subtitle, 12f, muted, false);
            st.setPadding(0, dp(a, 2), 0, 0);
            titles.addView(st);
        }
        row.addView(titles);
        host.addView(row);
    }

    public static TextView sectionTitle(Context ctx, String s) {
        TextView v = t(ctx, s, 14.5f, text, true);
        LinearLayout.LayoutParams lp = lpW(ctx);
        lp.topMargin = dp(ctx, 6);
        lp.bottomMargin = dp(ctx, 8);
        v.setLayoutParams(lp);
        return v;
    }

    public static TextView label(Context ctx, String s) {
        return t(ctx, s, 12.5f, muted, false);
    }

    public static TextView value(Context ctx, String s) {
        return t(ctx, s, 13.5f, text, true);
    }

    /** صف: أيقونة دايرة + عنوان + تحت عنوان + مبلغ على الشمال */
    public static LinearLayout listRow(Context ctx, String icon, int iconColor, String title, String sub,
                                       String amount, int amountColor, boolean clickable) {
        LinearLayout row = h(ctx);
        row.setPadding(0, dp(ctx, 9), 0, dp(ctx, 9));
        row.setBackground(round(ctx, 0x00000000, 12));

        TextView ic = t(ctx, icon, 15f, iconColor, false);
        ic.setGravity(Gravity.CENTER);
        ic.setBackground(round(ctx, withAlpha(iconColor, dark ? 0x33 : 0x1F), 13));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(ctx, 38), dp(ctx, 38));
        ilp.setMarginEnd(dp(ctx, 10));
        ic.setLayoutParams(ilp);
        row.addView(ic);

        LinearLayout mid = v(ctx);
        mid.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView ti = t(ctx, title, 13.5f, text, true);
        mid.addView(ti);
        if (sub != null && !sub.isEmpty()) {
            TextView su = t(ctx, sub, 11.5f, muted, false);
            su.setPadding(0, dp(ctx, 2), 0, 0);
            mid.addView(su);
        }
        row.addView(mid);

        if (amount != null) {
            TextView am = t(ctx, amount, 14f, amountColor, true);
            am.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(am);
        }
        if (clickable) row.setClickable(true);
        return row;
    }

    public static LinearLayout statBlock(Context ctx, String title, String valueStr, int color) {
        LinearLayout l = v(ctx);
        l.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        l.addView(t(ctx, title, 11.5f, muted, false));
        TextView val = t(ctx, valueStr, 16f, color, true);
        val.setPadding(0, dp(ctx, 4), 0, 0);
        l.addView(val);
        return l;
    }

    public static void empty(LinearLayout parent, Context ctx, String emoji, String title, String sub) {
        LinearLayout box = v(ctx);
        box.setPadding(0, dp(ctx, 34), 0, dp(ctx, 34));
        box.setGravity(Gravity.CENTER);
        TextView e = t(ctx, emoji, 34f, muted, false);
        e.setGravity(Gravity.CENTER);
        box.addView(e);
        TextView ti = t(ctx, title, 15f, text, true);
        ti.setGravity(Gravity.CENTER);
        ti.setPadding(0, dp(ctx, 10), 0, 0);
        box.addView(ti);
        if (sub != null) {
            TextView su = t(ctx, sub, 12.5f, muted, false);
            su.setGravity(Gravity.CENTER);
            su.setPadding(0, dp(ctx, 6), 0, 0);
            box.addView(su);
        }
        parent.addView(box);
    }

    public static void progressBar(Context ctx, LinearLayout parent, long spent, long total, int color) {
        LinearLayout track = new LinearLayout(ctx);
        track.setBackground(round(ctx, chip, 6));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 9));
        tlp.topMargin = dp(ctx, 8);
        track.setLayoutParams(tlp);
        View fill = new View(ctx);
        float ratio = total <= 0 ? 0 : Math.min(1f, (float) spent / (float) total);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, Math.max(ratio, 0.001f));
        fill.setLayoutParams(flp);
        fill.setBackground(round(ctx, color, 6));
        track.addView(fill);
        if (total > 0) parent.addView(track);
    }

    public static void toast(Context ctx, String msg) {
        android.widget.Toast.makeText(ctx, msg, android.widget.Toast.LENGTH_SHORT).show();
    }

    public static String categoryName(Context ctx, long id) {
        Models.Category c = new Repo(ctx).category(id);
        return c == null ? "بدون تصنيف" : c.name;
    }

    public static String categoryIcon(Context ctx, long id) {
        Models.Category c = new Repo(ctx).category(id);
        return c == null ? "•" : c.icon;
    }

    public static int categoryColor(Context ctx, long id) {
        Models.Category c = new Repo(ctx).category(id);
        return c == null ? accent : c.color;
    }

    public static String accountName(Context ctx, long id) {
        Models.Account a = new Repo(ctx).account(id);
        return a == null ? "بدون حساب" : a.name;
    }

    public static String amountText(Context ctx, long piastres, boolean hide) {
        if (hide) return "••••";
        return Money.fmt(piastres);
    }

    public static int accentFor(int type) {
        if (type == Models.TYPE_INCOME || type == Models.TYPE_TRANSFER_IN) return income;
        return danger;
    }
}
