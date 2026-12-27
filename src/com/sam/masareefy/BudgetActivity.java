package com.sam.masareefy;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

public class BudgetActivity extends BaseActivity {

    private LinearLayout content;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scroll);
        setRtl();
        content = findViewById(R.id.content);
        Ui.header(this, "الميزانية", "حدد سقف الشهر وسقف كل تصنيف");
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        content.removeAllViews();
        long now = System.currentTimeMillis();
        long ps = DateUtil.periodStart(now, prefs.firstDay());
        long pe = DateUtil.periodEnd(ps);
        long spent = repo.expenseTotal(ps, pe);
        long budget = repo.effectiveBudget(ps);

        LinearLayout hero = Ui.card(this);
        hero.addView(Ui.t(this, "ميزانية " + DateUtil.periodLabel(ps), 12.5f, Ui.muted, false));
        TextView amount = Ui.t(this, budget > 0 ? Money.fmt(budget) : "مش محددة", 28f, Ui.text, true);
        amount.setPadding(0, Ui.dp(this, 6), 0, 0);
        hero.addView(amount);

        if (budget > 0) {
            long left = budget - spent;
            LinearLayout row = Ui.h(this);
            row.setPadding(0, Ui.dp(this, 12), 0, 0);
            row.addView(Ui.statBlock(this, "صرفت", Money.fmt(spent), Ui.text));
            row.addView(Ui.statBlock(this, "فاضل", Money.fmt(left), left >= 0 ? Ui.accent : Ui.danger));
            row.addView(Ui.statBlock(this, "في اليوم", Money.fmt(Math.max(left, 0) / Math.max(DateUtil.daysLeftInPeriod(ps, now), 1)), Ui.muted));
            hero.addView(row);
            Ui.progressBar(this, hero, spent, budget, spent > budget ? Ui.danger : Ui.accent);
            long carry = repo.carryOver(ps);
            if (carry > 0) {
                hero.addView(Ui.t(this, "منها " + Money.fmt(carry) + " مرحّل من الشهر اللي فات", 11.5f, Ui.muted, false));
            }
        }

        TextView set = Ui.button(this, budget > 0 ? "تعديل ميزانية الشهر" : "حدد ميزانية الشهر", budget <= 0, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Dialogs.money(BudgetActivity.this, "ميزانية الشهر", "المبلغ بالجنيه", repo.budgetFor(DateUtil.periodKey(DateUtil.periodStart(System.currentTimeMillis(), prefs.firstDay()))), new Dialogs.MoneyCb() {
                    @Override
                    public void ok(long piastres) {
                        long ps2 = DateUtil.periodStart(System.currentTimeMillis(), prefs.firstDay());
                        repo.setBudgetFor(DateUtil.periodKey(ps2), piastres);
                        prefs.setMonthBudget(piastres);
                        dataChanged();
                        render();
                    }
                });
            }
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(this, 12);
        set.setLayoutParams(slp);
        hero.addView(set);
        content.addView(hero);

        LinearLayout roll = Ui.card(this);
        roll.addView(Dialogs.settingRow(this, "ترحيل الفاضل للشهر اللي بعده",
                prefs.budgetRolloverEnabled() ? "مفعّل" : "مقفول", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        prefs.setBudgetRolloverEnabled(!prefs.budgetRolloverEnabled());
                        render();
                    }
                }));
        content.addView(roll);

        content.addView(Ui.sectionTitle(this, "سقف كل تصنيف"));
        List<Models.Category> cats = repo.categories(Models.TYPE_EXPENSE, false);
        LinearLayout card = Ui.card(this);
        card.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 8));
        for (int i = 0; i < cats.size(); i++) {
            final Models.Category c = cats.get(i);
            long catSpent = repo.categorySpend(c.id, ps, pe);
            LinearLayout row = Ui.h(this);
            row.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 9));
            TextView ic = Ui.t(this, c.icon, 15f, c.color, false);
            ic.setGravity(android.view.Gravity.CENTER);
            ic.setBackground(Ui.round(this, Ui.withAlpha(c.color, Ui.dark ? 0x33 : 0x1F), 13));
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36));
            ilp.setMarginEnd(Ui.dp(this, 10));
            ic.setLayoutParams(ilp);
            row.addView(ic);

            LinearLayout mid = Ui.v(this);
            mid.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            mid.addView(Ui.t(this, c.name, 13f, Ui.text, true));
            String sub = c.cap > 0 ? Money.fmt(catSpent) + " من " + Money.fmt(c.cap) : Money.fmt(catSpent) + " · بدون سقف";
            mid.addView(Ui.t(this, sub, 11.5f, c.cap > 0 && catSpent > c.cap ? Ui.danger : Ui.muted, false));
            if (c.cap > 0) Ui.progressBar(this, mid, catSpent, c.cap, catSpent > c.cap ? Ui.danger : c.color);
            row.addView(mid);

            row.setClickable(true);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Dialogs.money(BudgetActivity.this, "سقف " + c.name, "صفر يعني بدون سقف", c.cap, new Dialogs.MoneyCb() {
                        @Override
                        public void ok(long piastres) {
                            c.cap = piastres;
                            repo.updateCategory(c);
                            dataChanged();
                            render();
                        }
                    });
                }
            });
            card.addView(row);
            if (i < cats.size() - 1) card.addView(Ui.line(this));
        }
        content.addView(card);
    }
}
