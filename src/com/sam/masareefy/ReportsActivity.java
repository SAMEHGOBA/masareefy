package com.sam.masareefy;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ReportsActivity extends BaseActivity {

    private LinearLayout content;
    private long periodStart;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scroll);
        setRtl();
        content = findViewById(R.id.content);
        Ui.header(this, "التقارير", null);
        periodStart = DateUtil.periodStart(System.currentTimeMillis(), prefs.firstDay());
        render();
    }

    private void render() {
        content.removeAllViews();
        long ps = periodStart;
        long pe = DateUtil.periodEnd(ps);
        long spent = repo.expenseTotal(ps, pe);
        long income = repo.incomeTotal(ps, pe);
        int count = repo.count(ps, pe);
        int days = Math.max(DateUtil.daysInPeriod(ps), 1);

        LinearLayout nav = Ui.h(this);
        TextView prev = Ui.t(this, "‹", 26f, Ui.text, false);
        prev.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), 0);
        prev.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                periodStart = DateUtil.addMonths(periodStart, -1);
                render();
            }
        });
        TextView title = Ui.t(this, DateUtil.periodLabel(ps), 15f, Ui.text, true);
        title.setGravity(android.view.Gravity.CENTER);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView next = Ui.t(this, "›", 26f, Ui.text, false);
        next.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), 0);
        next.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                long n = DateUtil.addMonths(periodStart, 1);
                if (n <= DateUtil.periodStart(System.currentTimeMillis(), prefs.firstDay())) {
                    periodStart = n;
                    render();
                }
            }
        });
        nav.addView(prev);
        nav.addView(title);
        nav.addView(next);
        content.addView(nav);

        LinearLayout hero = Ui.card(this);
        hero.addView(Ui.t(this, "إجمالي المصاريف", 12.5f, Ui.muted, false));
        hero.addView(Ui.t(this, Money.fmt(spent), 28f, Ui.text, true));
        LinearLayout row = Ui.h(this);
        row.setPadding(0, Ui.dp(this, 12), 0, 0);
        row.addView(Ui.statBlock(this, "الدخل", Money.fmt(income), Ui.income));
        row.addView(Ui.statBlock(this, "الفاضل", Money.fmt(income - spent), income - spent >= 0 ? Ui.income : Ui.danger));
        hero.addView(row);
        LinearLayout row2 = Ui.h(this);
        row2.setPadding(0, Ui.dp(this, 10), 0, 0);
        row2.addView(Ui.statBlock(this, "عدد الحركات", String.valueOf(count), Ui.text));
        row2.addView(Ui.statBlock(this, "متوسط اليوم", Money.fmt(spent / days), Ui.text));
        hero.addView(row2);
        content.addView(hero);

        LinkedHashMap<Long, Long> byCat = repo.byCategory(ps, pe, Models.TYPE_EXPENSE);
        LinearLayout pieCard = Ui.card(this);
        pieCard.addView(Ui.t(this, "التقسيم بالتصنيف", 13.5f, Ui.text, true));
        if (byCat.isEmpty()) {
            Ui.empty(pieCard, this, "📊", "مفيش بيانات", "الشهر ده مفيهوش مصاريف.");
        } else {
            List<Charts.Slice> slices = new ArrayList<>();
            int n = 0;
            for (Map.Entry<Long, Long> en : byCat.entrySet()) {
                if (n++ >= 7) break;
                Models.Category c = repo.category(en.getKey());
                slices.add(new Charts.Slice(c == null ? "أخرى" : c.name, en.getValue(), c == null ? Ui.accent : c.color));
            }
            Charts.PieView pie = new Charts.PieView(this);
            pie.setData(slices, Money.shortFmt(spent), "المصاريف");
            pieCard.addView(pie);
            long total = spent == 0 ? 1 : spent;
            int shown = 0;
            for (Map.Entry<Long, Long> en : byCat.entrySet()) {
                if (shown++ >= 5) break;
                Models.Category c = repo.category(en.getKey());
                pieCard.addView(Ui.listRow(this, c == null ? "•" : c.icon, c == null ? Ui.accent : c.color,
                        c == null ? "بدون تصنيف" : c.name,
                        Math.round(en.getValue() * 100.0 / total) + "%",
                        Money.plain(en.getValue()), Ui.text, false));
            }
        }
        content.addView(pieCard);

        List<long[]> months = repo.monthlyTotals(6, prefs.firstDay(), ps);
        List<long[]> vals = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (long[] m : months) {
            vals.add(new long[]{m[0], m[1]});
            labels.add(DateUtil.periodLabelShort(m[0]));
        }
        LinearLayout barCard = Ui.card(this);
        barCard.addView(Ui.t(this, "آخر 6 شهور", 13.5f, Ui.text, true));
        Charts.BarView bars = new Charts.BarView(this);
        bars.setData(vals, labels);
        barCard.addView(bars);
        content.addView(barCard);

        LinkedHashMap<Long, Long> byDay = repo.byDay(ps, pe);
        List<Long> daily = new ArrayList<>();
        long cursor = ps;
        while (cursor < pe) {
            Long v = byDay.get(DateUtil.startOfDay(cursor));
            daily.add(v == null ? 0L : v);
            cursor += 86400000L;
        }
        LinearLayout lineCard = Ui.card(this);
        lineCard.addView(Ui.t(this, "صرف كل يوم في الشهر", 13.5f, Ui.text, true));
        Charts.LineView line = new Charts.LineView(this);
        line.setData(daily);
        lineCard.addView(line);
        content.addView(lineCard);

        LinearLayout buttons = Ui.card(this);
        buttons.addView(Ui.button(this, "📄  تقرير PDF للشهر", true, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                exportPdf();
            }
        }));
        TextView csv = Ui.button(this, "تصدير CSV", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                shareText("masareefy.csv", "text/csv", Backup.toCsv(ReportsActivity.this));
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 10);
        csv.setLayoutParams(lp);
        buttons.addView(csv);
        content.addView(buttons);
    }

    private void exportPdf() {
        try {
            final File f = PdfReport.build(this, periodStart);
            PdfReport.share(this, f);
        } catch (Throwable t) {
            toast("مش قادر يعمل التقرير: " + t.getMessage());
        }
    }

    private void shareText(String name, String type, String body) {
        try {
            File dir = new File(getCacheDir(), "share");
            if (!dir.exists()) dir.mkdirs();
            File f = new File(dir, name);
            java.io.FileOutputStream fos = new java.io.FileOutputStream(f);
            fos.write(("\ufeff" + body).getBytes("UTF-8"));
            fos.close();
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType(type);
            i.putExtra(Intent.EXTRA_STREAM, FileProviderLite.uriFor(this, f));
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, "شارك الملف"));
        } catch (Throwable t) {
            toast("مش قادر يصدّر: " + t.getMessage());
        }
    }
}
