package com.sam.masareefy;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends BaseActivity {

    private static final int TAB_TODAY = 0;
    private static final int TAB_MONTH = 1;

    private int tab = TAB_TODAY;
    private Updater.Result pendingUpdate;
    private boolean checkingUpdate;
    private LinearLayout content;
    private ScrollView scroll;
    private LinearLayout bottomBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setRtl();
        content = findViewById(R.id.content);
        scroll = findViewById(R.id.scroll);
        bottomBar = findViewById(R.id.bottom_bar);
        buildBottomBar();
        askNotificationPermission();
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
        maybeCheckUpdate();
    }

    /** فحص التحديث لوحده، مرة كل ١٢ ساعة بالكتير، وبيسأل قبل ما ينزّل. */
    private void maybeCheckUpdate() {
        if (checkingUpdate || pendingUpdate != null) return;
        long last = prefs.lastUpdateCheck();
        if (System.currentTimeMillis() - last < 60L * 60 * 1000) return;
        checkingUpdate = true;
        Updater.checkAsync(this, new Updater.Callback() {
            @Override
            public void done(Updater.Result r) {
                checkingUpdate = false;
                prefs.setLastUpdateCheck(System.currentTimeMillis());
                if (r.hasUpdate && !r.version.equals(prefs.dismissedUpdate())) {
                    pendingUpdate = r;
                    render();
                }
            }
        });
    }

    private void addUpdateCard(LinearLayout parent) {
        if (pendingUpdate == null) return;
        LinearLayout card = Ui.card(this);
        card.setBackground(Ui.roundStroke(this, Ui.accentSoft, 18, Ui.accent, 1));
        card.addView(Ui.t(this, "فيه إصدار أحدث: " + pendingUpdate.version, 14f, Ui.accent, true));
        String notes = cleanNotes(pendingUpdate.notes);
        if (!notes.isEmpty()) {
            TextView n = Ui.t(this, notes, 11.5f, Ui.muted, false);
            n.setPadding(0, Ui.dp(this, 6), 0, 0);
            card.addView(n);
        }
        LinearLayout row = Ui.h(this);
        row.setPadding(0, Ui.dp(this, 12), 0, 0);
        TextView go = Ui.button(this, "نزّل وثبّت", true, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Updater.downloadAndInstall(MainActivity.this, pendingUpdate.apkUrl, pendingUpdate.sha256, pendingUpdate.version);
            }
        });
        go.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(go);
        TextView later = Ui.t(this, "  لاحقًا", 12.5f, Ui.muted, true);
        later.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12));
        later.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (pendingUpdate != null) prefs.setDismissedUpdate(pendingUpdate.version);
                pendingUpdate = null;
                render();
            }
        });
        row.addView(later);
        card.addView(row);
        parent.addView(card);
    }

    /** ملاحظات الإصدار من غير سطور تقنية (رقم البناء والبصمة). */
    private String cleanNotes(String raw) {
        if (raw == null) return "";
        StringBuilder sb = new StringBuilder();
        int lines = 0;
        for (String line : raw.split("\n")) {
            String t = line.trim();
            if (t.isEmpty() || t.startsWith("versionCode") || t.startsWith("SHA-256")) continue;
            if (t.startsWith("##")) t = t.substring(2).trim();
            if (t.startsWith("-")) t = t.substring(1).trim();
            if (t.isEmpty()) continue;
            if (lines > 0) sb.append("\n");
            sb.append(t);
            if (++lines >= 4) break;
        }
        return sb.toString();
    }

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) {
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 101);
            }
        }
    }

    // ------------------------------------------------------------ الشريط السفلي

    private void buildBottomBar() {
        bottomBar.removeAllViews();
        bottomBar.addView(navItem("النهاردة", TAB_TODAY));
        bottomBar.addView(navItem("الشهر", TAB_MONTH));
        bottomBar.addView(addButton());
        bottomBar.addView(navItem("التقارير", 2));
        bottomBar.addView(navItem("الإعدادات", 3));
    }

    private LinearLayout navItem(final String label, final int which) {
        LinearLayout box = Ui.v(this);
        box.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        box.setGravity(Gravity.CENTER);
        int color = (which == tab) ? Ui.accent : Ui.muted;
        TextView t = Ui.t(this, label, 12.5f, color, which == tab);
        box.addView(t);
        box.setClickable(true);
        box.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (which <= 1) {
                    tab = which;
                    buildBottomBar();
                    render();
                } else if (which == 2) {
                    startActivity(new Intent(MainActivity.this, ReportsActivity.class));
                } else {
                    startActivity(new Intent(MainActivity.this, SettingsActivity.class));
                }
            }
        });
        return box;
    }

    private View addButton() {
        FrameLayout holder = new FrameLayout(this);
        holder.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 66), ViewGroup.LayoutParams.MATCH_PARENT));
        TextView plus = Ui.t(this, "+", 30f, Ui.dark ? 0xFF06231C : 0xFFFFFFFF, true);
        plus.setGravity(Gravity.CENTER);
        plus.setBackground(Ui.round(this, Ui.accent, 28));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Ui.dp(this, 56), Ui.dp(this, 56), Gravity.CENTER);
        plus.setLayoutParams(lp);
        plus.setElevation(Ui.dp(this, 6));
        plus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, AddEntryActivity.class));
            }
        });
        holder.addView(plus);
        return holder;
    }

    // ------------------------------------------------------------ الشاشة

    private void render() {
        renderHeader();
        content.removeAllViews();
        if (tab == TAB_TODAY) renderToday();
        else renderMonth();
        scroll.scrollTo(0, 0);
    }

    private void renderHeader() {
        FrameLayout host = findViewById(R.id.header);
        host.removeAllViews();
        host.setBackgroundColor(Ui.bg);
        LinearLayout row = Ui.h(this);
        row.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 6));

        LinearLayout titles = Ui.v(this);
        titles.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        titles.addView(Ui.t(this, "مصاريفي", 21f, Ui.text, true));
        long ps = DateUtil.periodStart(System.currentTimeMillis(), prefs.firstDay());
        titles.addView(Ui.t(this, DateUtil.periodLabel(ps), 12f, Ui.muted, false));
        row.addView(titles);

        TextView eye = Ui.t(this, prefs.hideAmounts() ? "🙈" : "👁", 17f, Ui.muted, false);
        eye.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(Ui.dp(this, 42), Ui.dp(this, 42));
        eye.setLayoutParams(elp);
        eye.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.setHideAmounts(!prefs.hideAmounts());
                render();
            }
        });
        row.addView(eye);

        TextView gear = Ui.t(this, "⚙", 18f, Ui.muted, false);
        gear.setGravity(Gravity.CENTER);
        gear.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 42), Ui.dp(this, 42)));
        gear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
        row.addView(gear);

        host.addView(row);
    }

    // ------------------------------------------------------------ النهاردة

    private void renderToday() {
        long now = System.currentTimeMillis();
        long todayStart = DateUtil.startOfDay(now);
        long todayEnd = todayStart + 86400000L;
        long todaySpent = repo.expenseTotal(todayStart, todayEnd);
        int todayCount = repo.count(todayStart, todayEnd);

        long ps = DateUtil.periodStart(now, prefs.firstDay());
        long pe = DateUtil.periodEnd(ps);
        long monthSpent = repo.expenseTotal(ps, pe);
        long budget = repo.effectiveBudget(ps);
        int daysLeft = Math.max(DateUtil.daysLeftInPeriod(ps, now), 1);

        boolean hide = prefs.hideAmounts();

        LinearLayout hero = Ui.card(this);
        hero.addView(Ui.t(this, "صرفت النهاردة", 12.5f, Ui.muted, false));
        TextView amount = Ui.t(this, hide ? "••••" : Money.fmt(todaySpent), 32f, Ui.text, true);
        amount.setPadding(0, Ui.dp(this, 6), 0, 0);
        hero.addView(amount);

        if (budget > 0) {
            long leftTotal = budget - monthSpent;
            long perDay = leftTotal > 0 ? leftTotal / daysLeft : 0;
            LinearLayout row = Ui.h(this);
            row.setPadding(0, Ui.dp(this, 12), 0, 0);
            row.addView(Ui.statBlock(this, "فاضلك للنهاردة",
                    hide ? "••••" : Money.fmt(perDay), leftTotal > 0 ? Ui.text : Ui.danger));
            row.addView(Ui.statBlock(this, "فاضل من الشهر",
                    hide ? "••••" : Money.fmt(leftTotal), leftTotal > 0 ? Ui.text : Ui.danger));
            hero.addView(row);
            Ui.progressBar(this, hero, monthSpent, budget,
                    monthSpent > budget ? Ui.danger : (monthSpent * 100 / budget >= 90 ? Ui.warn : Ui.accent));
        } else {
            LinearLayout row = Ui.h(this);
            row.setPadding(0, Ui.dp(this, 12), 0, 0);
            row.addView(Ui.statBlock(this, "عدد الحركات", String.valueOf(todayCount), Ui.text));
            row.addView(Ui.statBlock(this, "مصاريف الشهر", hide ? "••••" : Money.fmt(monthSpent), Ui.text));
            hero.addView(row);

            TextView setBudget = Ui.smallButton(this, "حدد ميزانية الشهر", Ui.accent);
            setBudget.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.topMargin = Ui.dp(this, 12);
            setBudget.setLayoutParams(slp);
            setBudget.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(MainActivity.this, BudgetActivity.class));
                }
            });
            hero.addView(setBudget);
        }
        content.addView(hero);
        addUpdateCard(content);

        // تنبيه الميزانية
        if (budget > 0) {
            int pct = (int) (monthSpent * 100 / budget);
            if (pct >= 75) {
                LinearLayout warnCard = Ui.card(this);
                warnCard.setBackground(Ui.roundStroke(this, Ui.withAlpha(Ui.warn, Ui.dark ? 0x22 : 0x12), 18, Ui.warn, 1));
                warnCard.addView(Ui.t(this, pct >= 100 ? "تعديت ميزانية الشهر" : "قربت من سقف الميزانية", 14f, Ui.warn, true));
                warnCard.addView(Ui.t(this, "صرفت " + pct + "% من " + Money.fmt(budget) + " · فاضل " + Money.fmt(budget - monthSpent),
                        12f, Ui.muted, false));
                content.addView(warnCard);
            }
        }

        // المستحق قريب
        List<Object[]> up = repo.upcoming(5);
        if (!up.isEmpty()) {
            LinearLayout upCard = Ui.card(this);
            upCard.addView(Ui.t(this, "مستحق قريب", 13.5f, Ui.text, true));
            int shown = 0;
            for (Object[] o : up) {
                if (shown++ >= 4) break;
                String name = o[0] instanceof Models.Recurring ? ((Models.Recurring) o[0]).name : ((Models.Installment) o[0]).name;
                long amountV = o[0] instanceof Models.Recurring ? ((Models.Recurring) o[0]).amount : ((Models.Installment) o[0]).monthly;
                int inDays = (Integer) o[2];
                String when = inDays <= 0 ? "النهاردة" : (inDays == 1 ? "بكرة" : "بعد " + inDays + " يوم");
                upCard.addView(Ui.listRow(this, "⏰", Ui.warn, name, when,
                        hide ? "••••" : Money.fmt(amountV), Ui.text, false));
            }
            upCard.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(MainActivity.this, RecurringActivity.class));
                }
            });
            content.addView(upCard);
        }

        // آخر الحركات
        LinearLayout headerRow = Ui.h(this);
        headerRow.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 2));
        TextView title = Ui.t(this, "آخر الحركات", 14.5f, Ui.text, true);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        headerRow.addView(title);
        TextView all = Ui.t(this, "الكل ›", 12.5f, Ui.accent, true);
        all.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SearchActivity.class));
            }
        });
        headerRow.addView(all);
        content.addView(headerRow);

        List<Models.Entry> recent = repo.recent(8);
        if (recent.isEmpty()) {
            LinearLayout box = Ui.card(this);
            Ui.empty(box, this, "🧾", "لسه مفيش حركات",
                    "اضغط + وسجّل أول مصروف، وخد ثانية تحدد ميزانية الشهر.");
            content.addView(box);
        } else {
            LinearLayout listCard = Ui.card(this);
            listCard.setPadding(Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 6));
            for (int i = 0; i < recent.size(); i++) {
                final Models.Entry e = recent.get(i);
                Models.Category cat = repo.category(e.categoryId);
                String icon = cat == null ? "•" : cat.icon;
                int color = cat == null ? Ui.accent : cat.color;
                String sub = e.note != null && !e.note.isEmpty() ? e.note : DateUtil.relativeDay(e.ts) + " · " + DateUtil.timeLabel(e.ts);
                if (e.type == Models.TYPE_INCOME) sub = "دخل · " + sub;
                String amt = (e.type == Models.TYPE_INCOME ? "+" : "-") + (hide ? "••••" : Money.plain(e.amount));
                LinearLayout row = Ui.listRow(this, icon, color,
                        cat == null ? "بدون تصنيف" : cat.name, sub, amt, Ui.accentFor(e.type), true);
                row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent i = new Intent(MainActivity.this, AddEntryActivity.class);
                        i.putExtra("entry_id", e.id);
                        startActivity(i);
                    }
                });
                listCard.addView(row);
                if (i < recent.size() - 1) listCard.addView(Ui.line(this));
            }
            content.addView(listCard);
        }
    }

    // ------------------------------------------------------------ الشهر

    private void renderMonth() {
        long now = System.currentTimeMillis();
        long ps = DateUtil.periodStart(now, prefs.firstDay());
        long pe = DateUtil.periodEnd(ps);
        long spent = repo.expenseTotal(ps, pe);
        long income = repo.incomeTotal(ps, pe);
        long budget = repo.effectiveBudget(ps);
        int count = repo.count(ps, pe);
        int days = Math.max(DateUtil.daysInPeriod(ps), 1);
        boolean hide = prefs.hideAmounts();

        LinearLayout hero = Ui.card(this);
        hero.addView(Ui.t(this, "مصاريف " + DateUtil.periodLabel(ps), 12.5f, Ui.muted, false));
        TextView amount = Ui.t(this, hide ? "••••" : Money.fmt(spent), 32f, Ui.text, true);
        amount.setPadding(0, Ui.dp(this, 6), 0, 0);
        hero.addView(amount);

        LinearLayout row = Ui.h(this);
        row.setPadding(0, Ui.dp(this, 14), 0, 0);
        row.addView(Ui.statBlock(this, "الدخل", hide ? "••••" : Money.fmt(income), Ui.income));
        row.addView(Ui.statBlock(this, "الفاضل", hide ? "••••" : Money.fmt(income - spent),
                income - spent >= 0 ? Ui.text : Ui.danger));
        hero.addView(row);

        LinearLayout row2 = Ui.h(this);
        row2.setPadding(0, Ui.dp(this, 12), 0, 0);
        row2.addView(Ui.statBlock(this, "عدد الحركات", String.valueOf(count), Ui.text));
        row2.addView(Ui.statBlock(this, "متوسط اليوم", hide ? "••••" : Money.fmt(spent / days), Ui.text));
        hero.addView(row2);

        if (budget > 0) {
            LinearLayout brow = Ui.h(this);
            brow.setPadding(0, Ui.dp(this, 14), 0, 0);
            brow.addView(Ui.label(this, "الميزانية: " + (hide ? "••••" : Money.fmt(budget))));
            brow.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
            brow.addView(Ui.t(this, (spent * 100 / budget) + "%", 12.5f,
                    spent > budget ? Ui.danger : Ui.accent, true));
            hero.addView(brow);
            Ui.progressBar(this, hero, spent, budget,
                    spent > budget ? Ui.danger : (spent * 100 / budget >= 90 ? Ui.warn : Ui.accent));
            long carry = repo.carryOver(ps);
            if (carry > 0) {
                hero.addView(Ui.t(this, "منها " + (hide ? "••••" : Money.fmt(carry)) + " مرحّل من الشهر اللي فات",
                        11.5f, Ui.muted, false));
            }
        } else {
            TextView setBudget = Ui.smallButton(this, "حدد ميزانية الشهر", Ui.accent);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.topMargin = Ui.dp(this, 14);
            setBudget.setLayoutParams(slp);
            setBudget.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(MainActivity.this, BudgetActivity.class));
                }
            });
            hero.addView(setBudget);
        }
        content.addView(hero);
        addUpdateCard(content);

        // دايرة التصنيفات
        LinkedHashMap<Long, Long> byCat = repo.byCategory(ps, pe, Models.TYPE_EXPENSE);
        LinearLayout catCard = Ui.card(this);
        catCard.addView(Ui.t(this, "المصاريف بالتصنيف", 13.5f, Ui.text, true));
        if (byCat.isEmpty()) {
            Ui.empty(catCard, this, "📊", "مفيش مصاريف الشهر ده", "أول ما تسجل حاجة هتلاقي التقسيمة هنا.");
            content.addView(catCard);
        } else {
            java.util.List<Charts.Slice> slices = new java.util.ArrayList<>();
            int limit = 0;
            for (Map.Entry<Long, Long> en : byCat.entrySet()) {
                if (limit++ >= 7) break;
                Models.Category cat = repo.category(en.getKey());
                slices.add(new Charts.Slice(cat == null ? "أخرى" : cat.name, en.getValue(),
                        cat == null ? Ui.accent : cat.color));
            }
            Charts.PieView pie = new Charts.PieView(this);
            pie.setData(slices, hide ? "••••" : Money.shortFmt(spent), "مصاريف الشهر");
            catCard.addView(pie);

            long total = spent == 0 ? 1 : spent;
            int shown = 0;
            for (Map.Entry<Long, Long> en : byCat.entrySet()) {
                if (shown++ >= 7) break;
                Models.Category cat = repo.category(en.getKey());
                long v = en.getValue();
                int pct = (int) Math.round(v * 100.0 / total);
                LinearLayout r = Ui.listRow(this,
                        cat == null ? "•" : cat.icon,
                        cat == null ? Ui.accent : cat.color,
                        cat == null ? "بدون تصنيف" : cat.name,
                        pct + "% من الشهر",
                        hide ? "••••" : Money.plain(v),
                        Ui.text, false);
                catCard.addView(r);
            }
            content.addView(catCard);
        }

        // مقارنة بالشهر اللي فات
        long prevStart = DateUtil.addMonths(ps, -1);
        long prevEnd = DateUtil.periodEnd(prevStart);
        long prevSpent = repo.expenseTotal(prevStart, prevEnd);
        LinearLayout comp = Ui.card(this);
        comp.addView(Ui.t(this, "مقارنة بـ" + DateUtil.periodLabel(prevStart), 13.5f, Ui.text, true));
        if (prevSpent == 0) {
            comp.addView(Ui.t(this, "مفيش بيانات للشهر اللي فات للمقارنة.", 12f, Ui.muted, false));
        } else {
            long diff = spent - prevSpent;
            int pct = (int) Math.round(diff * 100.0 / prevSpent);
            String line = diff > 0
                    ? "صرفت أكتر بـ" + Money.plain(diff) + " (" + pct + "%)"
                    : diff < 0
                    ? "صرفت أقل بـ" + Money.plain(-diff) + " (" + Math.abs(pct) + "%)"
                    : "صرفت نفس المبلغ";
            comp.addView(Ui.t(this, line, 13f, diff > 0 ? Ui.danger : Ui.text, true));
            comp.addView(Ui.t(this, "الشهر اللي فات: " + (hide ? "••••" : Money.fmt(prevSpent)), 12f, Ui.muted, false));
        }
        content.addView(comp);

        // أكبر مصروف
        Models.Entry biggest = repo.biggestExpense(ps, pe);
        if (biggest != null) {
            LinearLayout b = Ui.card(this);
            b.addView(Ui.t(this, "أكبر مصروف في الشهر", 13.5f, Ui.text, true));
            b.addView(Ui.listRow(this, Ui.categoryIcon(this, biggest.categoryId),
                    Ui.categoryColor(this, biggest.categoryId),
                    Ui.categoryName(this, biggest.categoryId),
                    DateUtil.relativeDay(biggest.ts) + (biggest.note.isEmpty() ? "" : " · " + biggest.note),
                    hide ? "••••" : Money.fmt(biggest.amount), Ui.danger, false));
            content.addView(b);
        }

        // اختصارات
        content.addView(Ui.sectionTitle(this, "أقسام تانية"));
        LinearLayout links = Ui.card(this);
        links.addView(linkRow("🎯", "الميزانية والسقوف", BudgetActivity.class));
        links.addView(linkRow("🔁", "الالتزامات الثابتة", RecurringActivity.class));
        links.addView(linkRow("🧮", "الأقساط", InstallmentsActivity.class));
        links.addView(linkRow("👛", "المحافظ والحسابات", AccountsActivity.class));
        links.addView(linkRow("🗂", "التصنيفات", CategoriesActivity.class));
        links.addView(linkRow("🔍", "بحث وفلترة", SearchActivity.class));
        links.addView(linkRow("💾", "النسخ الاحتياطي", BackupActivity.class));
        content.addView(links);
    }

    private LinearLayout linkRow(String icon, String label, final Class<?> target) {
        LinearLayout row = Ui.listRow(this, icon, Ui.accent, label, null, "›", Ui.muted, true);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, target));
            }
        });
        return row;
    }
}
