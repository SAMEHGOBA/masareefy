package com.sam.masareefy;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** تقرير الشهر كـPDF يتشارك أو يتطبع. النص العربي بيتشكّل تلقائيًا على أندرويد. */
public final class PdfReport {

    private static final int W = 595;
    private static final int H = 842;

    private PdfReport() {}

    public static File build(Context ctx, long periodStart) throws Exception {
        Repo repo = new Repo(ctx);
        int firstDay = Prefs.get(ctx).firstDay();
        long ps = periodStart;
        long pe = DateUtil.periodEnd(ps);

        long spent = repo.expenseTotal(ps, pe);
        long income = repo.incomeTotal(ps, pe);
        long budget = repo.budgetFor(DateUtil.periodKey(ps));
        int count = repo.count(ps, pe);
        int days = Math.max(DateUtil.daysInPeriod(ps), 1);
        LinkedHashMap<Long, Long> byCat = repo.byCategory(ps, pe, Models.TYPE_EXPENSE);
        List<long[]> months = repo.monthlyTotals(6, firstDay, ps);

        PdfDocument doc = new PdfDocument();
        PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(W, H, 1).create();
        PdfDocument.Page page = doc.startPage(info);
        Canvas c = page.getCanvas();

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Typeface regular = loadFont(ctx, "fonts/Almarai-Regular.ttf", Typeface.NORMAL);
        Typeface bold = loadFont(ctx, "fonts/Almarai-Bold.ttf", Typeface.BOLD);

        // ترويسة
        p.setColor(0xFF0E7C66);
        c.drawRect(0, 0, W, 96, p);
        text(c, "تقرير شهر " + DateUtil.periodLabel(ps), W - 40, 46, 24, Color.WHITE, bold, Align.RIGHT);
        text(c, "اتولد من تطبيق مصاريفي - " + DateUtil.fullDate(System.currentTimeMillis()), W - 40, 72, 11, 0xFFD7EFE9, regular, Align.RIGHT);

        // ملخص
        int y = 130;
        long[][] boxes = {
                {spent, 0xFFC0392B},
                {income, 0xFF1B8A5A},
                {income - spent, income - spent >= 0 ? 0xFF1B8A5A : 0xFFC0392B},
                {budget, 0xFF0E7C66}
        };
        String[] labels = {"مصاريف الشهر", "الدخل", "الفاضل", "ميزانية الشهر"};
        int bw = (W - 80 - 30) / 4;
        for (int i = 0; i < 4; i++) {
            int x = W - 40 - bw - i * (bw + 10);
            p.setColor(0xFFF4F6F8);
            c.drawRoundRect(new RectF(x, y, x + bw, y + 74), 10, 10, p);
            text(c, labels[i], x + bw - 10, y + 24, 10.5f, 0xFF5B6B66, regular, Align.RIGHT);
            String val = i == 3 && budget <= 0 ? "مش محددة" : Money.plain(boxes[i][0]);
            text(c, val, x + bw - 10, y + 52, 14, (int) boxes[i][1], bold, Align.RIGHT);
        }
        y += 96;

        // معلومات إضافية
        text(c, "عدد الحركات: " + count, W - 40, y + 6, 11, 0xFF5B6B66, regular, Align.RIGHT);
        text(c, "متوسط اليوم: " + Money.plain(spent / days), W - 250, y + 6, 11, 0xFF5B6B66, regular, Align.RIGHT);
        y += 30;

        // جدول التصنيفات
        text(c, "المصاريف بالتصنيف", W - 40, y, 14, 0xFF14211D, bold, Align.RIGHT);
        y += 18;
        p.setColor(0xFFE6EAEC);
        c.drawRect(40, y, W - 40, y + 1, p);
        y += 16;

        long total = spent == 0 ? 1 : spent;
        int rowCount = 0;
        for (Map.Entry<Long, Long> e : byCat.entrySet()) {
            if (rowCount >= 14) break;
            Models.Category cat = repo.category(e.getKey());
            String name = cat == null ? "بدون تصنيف" : cat.name;
            long v = e.getValue();
            int pct = (int) Math.round(v * 100.0 / total);

            text(c, name, W - 40, y, 12, 0xFF14211D, regular, Align.RIGHT);
            text(c, pct + "%", W / 2 + 30, y, 11, 0xFF5B6B66, regular, Align.CENTER);
            text(c, Money.plain(v), 40, y, 12, 0xFF14211D, bold, Align.LEFT);

            // شريط نسبة
            float barW = 120;
            p.setColor(0xFFEEF2F4);
            c.drawRoundRect(new RectF(W - 40 - barW, y + 4, W - 40, y + 9), 3, 3, p);
            p.setColor(cat == null ? 0xFF0E7C66 : cat.color);
            float fill = Math.max(2, barW * Math.min(1f, (float) v / total));
            c.drawRoundRect(new RectF(W - 40 - fill, y + 4, W - 40, y + 9), 3, 3, p);

            y += 22;
            rowCount++;
        }
        if (rowCount == 0) {
            text(c, "مفيش مصاريف في الشهر ده", W - 40, y, 12, 0xFF5B6B66, regular, Align.RIGHT);
            y += 22;
        }

        // رسم آخر 6 شهور
        y += 20;
        if (y > 640) {
            y = 660;
        }
        text(c, "آخر 6 شهور", W - 40, y, 14, 0xFF14211D, bold, Align.RIGHT);
        y += 16;
        long max = 1;
        for (long[] m : months) max = Math.max(max, m[1]);
        int chartH = 90;
        int slot = (W - 120) / Math.max(months.size(), 1);
        int baseY = y + chartH;
        p.setColor(0xFFE6EAEC);
        c.drawRect(60, baseY, W - 60, baseY + 1, p);
        for (int i = 0; i < months.size(); i++) {
            long[] m = months.get(i);
            float bh = chartH * ((float) m[1] / max);
            int x = W - 60 - (i + 1) * slot + slot / 2 - 14;
            p.setColor(i == months.size() - 1 ? 0xFF0E7C66 : 0x880E7C66);
            c.drawRoundRect(new RectF(x, baseY - bh, x + 28, baseY), 5, 5, p);
            text(c, DateUtil.periodLabelShort(m[0]), x + 14, baseY + 14, 9.5f, 0xFF5B6B66, regular, Align.CENTER);
        }

        text(c, "المبالغ بالجنيه المصري. التقرير ده ملخص شهري من بياناتك على الجهاز.",
                W - 40, H - 40, 9.5f, 0xFF9FB3AC, regular, Align.RIGHT);

        doc.finishPage(page);
        File dir = new File(ctx.getCacheDir(), "share");
        if (!dir.exists()) dir.mkdirs();
        File f = new File(dir, "masareefy-report-" + DateUtil.periodKey(ps) + ".pdf");
        FileOutputStream fos = new FileOutputStream(f);
        doc.writeTo(fos);
        fos.close();
        doc.close();
        return f;
    }

    public static void share(Context ctx, File pdf) {
        try {
            Uri uri = FileProviderLite.uriFor(ctx, pdf);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("application/pdf");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            ctx.startActivity(Intent.createChooser(i, "شارك التقرير"));
        } catch (Throwable t) {
            Ui.toast(ctx, "مش قادر يفتح المشاركة");
        }
    }

    private enum Align {RIGHT, LEFT, CENTER}

    private static void text(Canvas c, String s, float x, float y, float size, int color, Typeface tf, Align align) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(tf);
        p.setTextSize(size);
        p.setColor(color);
        p.setTextAlign(align == Align.RIGHT ? Paint.Align.RIGHT : align == Align.LEFT ? Paint.Align.LEFT : Paint.Align.CENTER);
        c.drawText(s, x, y, p);
    }

    private static Typeface loadFont(Context ctx, String path, int style) {
        try {
            return Typeface.createFromAsset(ctx.getAssets(), path);
        } catch (Throwable t) {
            return Typeface.create(Typeface.DEFAULT, style);
        }
    }
}
