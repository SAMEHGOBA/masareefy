package com.sam.masareefy;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

public class InstallmentsActivity extends BaseActivity {

    private LinearLayout content;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list);
        setRtl();
        content = findViewById(R.id.content);
        Ui.header(this, "الأقساط", "كل قسط: المدفوع والفاضل والقسط الشهري");
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        content.removeAllViews();
        List<Models.Installment> list = repo.installments();

        long remaining = 0;
        long monthly = 0;
        for (Models.Installment in : list) {
            if (!in.active) continue;
            remaining += in.remaining();
            monthly += in.monthly;
        }

        LinearLayout hero = Ui.card(this);
        hero.addView(Ui.t(this, "إجمالي الفاضل عليك", 12.5f, Ui.muted, false));
        TextView amount = Ui.t(this, Money.fmt(remaining), 26f, Ui.text, true);
        amount.setPadding(0, Ui.dp(this, 6), 0, 0);
        hero.addView(amount);
        LinearLayout row = Ui.h(this);
        row.setPadding(0, Ui.dp(this, 12), 0, 0);
        row.addView(Ui.statBlock(this, "بتدفع في الشهر", Money.fmt(monthly), Ui.text));
        row.addView(Ui.statBlock(this, "عدد الأقساط", String.valueOf(list.size()), Ui.text));
        hero.addView(row);
        content.addView(hero);

        LinearLayout card = Ui.card(this);
        card.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        if (list.isEmpty()) {
            Ui.empty(card, this, "🧮", "مفيش أقساط مسجلة", "ضيف قسط وهتلاقي شريط تقدّم لكل واحد.");
        }
        for (int i = 0; i < list.size(); i++) {
            final Models.Installment in = list.get(i);
            LinearLayout box = Ui.v(this);
            box.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));

            LinearLayout top = Ui.h(this);
            top.addView(Ui.t(this, in.name, 13.5f, Ui.text, true), new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            top.addView(Ui.t(this, Money.fmt(in.monthly) + " / شهر", 12f, Ui.muted, true));
            box.addView(top);

            box.addView(Ui.t(this, "دفعت " + in.paidMonths + " من " + in.months + " · فاضل " + Money.fmt(in.remaining()),
                    11.5f, in.active ? Ui.muted : Ui.accent, false));
            Ui.progressBar(this, box, in.paidMonths, in.months, in.active ? Ui.accent : Ui.muted);

            box.setClickable(true);
            box.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    edit(in);
                }
            });
            card.addView(box);
            if (i < list.size() - 1) card.addView(Ui.line(this));
        }
        content.addView(card);

        TextView add = Ui.button(this, "＋ قسط جديد", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                edit(null);
            }
        });
        content.addView(add);
    }

    private void edit(final Models.Installment existing) {
        final Models.Installment in = existing == null ? new Models.Installment() : existing;
        if (existing == null) {
            List<Models.Account> acc = repo.accounts(false);
            if (!acc.isEmpty()) in.accountId = acc.get(0).id;
            List<Models.Category> cats = repo.categories(Models.TYPE_EXPENSE, false);
            if (!cats.isEmpty()) in.categoryId = cats.get(0).id;
        }

        LinearLayout box = Ui.v(this);
        box.setPadding(Ui.dp(this, 18), Ui.dp(this, 10), Ui.dp(this, 18), 0);

        final android.widget.EditText name = new android.widget.EditText(this);
        name.setHint("اسم القسط (تليفون، ثلاجة...)");
        name.setText(in.name);
        name.setTextColor(Ui.text);
        name.setTypeface(Ui.font(false));
        box.addView(name);

        final android.widget.EditText total = numField(box, "المبلغ الكلي", in.total);
        final android.widget.EditText monthly = numField(box, "القسط الشهري", in.monthly);
        final android.widget.EditText months = numField(box, "عدد الشهور", in.months);
        final android.widget.EditText paid = numField(box, "عدد الأقساط المدفوعة", in.paidMonths);
        final android.widget.EditText day = numField(box, "يوم الاستحقاق (1-28)", in.day);

        android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(this);
        b.setTitle(existing == null ? "قسط جديد" : "تعديل قسط");
        b.setView(box);
        b.setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface d, int w) {
                in.name = name.getText().toString().trim();
                in.total = Money.parse(total.getText().toString());
                in.monthly = Money.parse(monthly.getText().toString());
                in.months = parseInt(months.getText().toString(), 1);
                in.paidMonths = parseInt(paid.getText().toString(), 0);
                in.day = Math.min(Math.max(parseInt(day.getText().toString(), 1), 1), 28);
                if (in.name.isEmpty() || in.monthly <= 0 || in.months <= 0) {
                    toast("اكتب الاسم والقسط وعدد الشهور");
                    return;
                }
                if (in.total <= 0) in.total = in.monthly * in.months;
                in.active = in.paidMonths < in.months;
                if (existing == null) {
                    in.startPeriod = DateUtil.periodKey(DateUtil.periodStart(System.currentTimeMillis(), prefs.firstDay()));
                    repo.addInstallment(in);
                } else {
                    repo.updateInstallment(in);
                }
                dataChanged();
                render();
            }
        });
        b.setNegativeButton("إلغاء", null);
        if (existing != null) {
            b.setNeutralButton("امسح", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int w) {
                    repo.deleteInstallment(in.id);
                    dataChanged();
                    render();
                }
            });
        }
        b.show();
    }

    private android.widget.EditText numField(LinearLayout box, String hint, long value) {
        android.widget.EditText e = new android.widget.EditText(this);
        e.setHint(hint);
        if (value > 0) e.setText(Money.plain(value).replace(",", ""));
        e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setTextColor(Ui.text);
        e.setTypeface(Ui.font(false));
        box.addView(e);
        return e;
    }

    private int parseInt(String s, int def) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Throwable t) {
            return def;
        }
    }
}
