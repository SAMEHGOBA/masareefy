package com.sam.masareefy;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

public class RecurringActivity extends BaseActivity {

    private LinearLayout content;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list);
        setRtl();
        content = findViewById(R.id.content);
        Ui.header(this, "الالتزامات الثابتة", "إيجار، اشتراكات، فواتير ثابتة");
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        content.removeAllViews();
        List<Models.Recurring> list = repo.recurring();

        long monthlyTotal = 0;
        for (Models.Recurring r : list) if (r.active) monthlyTotal += r.amount;

        LinearLayout hero = Ui.card(this);
        hero.addView(Ui.t(this, "إجمالي الالتزامات الشهرية", 12.5f, Ui.muted, false));
        TextView amount = Ui.t(this, Money.fmt(monthlyTotal), 26f, Ui.text, true);
        amount.setPadding(0, Ui.dp(this, 6), 0, 0);
        hero.addView(amount);
        content.addView(hero);

        LinearLayout card = Ui.card(this);
        card.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
        if (list.isEmpty()) {
            Ui.empty(card, this, "🔁", "مفيش التزامات ثابتة", "ضيف الإيجار أو الاشتراك مرة واحدة وهيتسجل لوحده كل شهر.");
        }
        for (int i = 0; i < list.size(); i++) {
            final Models.Recurring r = list.get(i);
            String sub = "يوم " + r.day + " من الشهر · " + Ui.categoryName(this, r.categoryId)
                    + (r.autoAdd ? "" : " · بدون تسجيل تلقائي");
            if (!r.active) sub = "موقوف · " + sub;
            LinearLayout row = Ui.listRow(this, "🔁", Ui.warn, r.name, sub,
                    Money.fmt(r.amount), r.active ? Ui.text : Ui.muted, true);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    edit(r);
                }
            });
            card.addView(row);
            if (i < list.size() - 1) card.addView(Ui.line(this));
        }
        content.addView(card);

        TextView add = Ui.button(this, "＋ التزام جديد", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                edit(null);
            }
        });
        content.addView(add);
    }

    private void edit(final Models.Recurring existing) {
        final Models.Recurring r = existing == null ? new Models.Recurring() : existing;
        if (existing == null) {
            List<Models.Account> acc = repo.accounts(false);
            if (!acc.isEmpty()) r.accountId = acc.get(0).id;
            List<Models.Category> cats = repo.categories(Models.TYPE_EXPENSE, false);
            if (!cats.isEmpty()) r.categoryId = cats.get(0).id;
        }

        LinearLayout box = Ui.v(this);
        box.setPadding(Ui.dp(this, 18), Ui.dp(this, 10), Ui.dp(this, 18), 0);

        final android.widget.EditText name = new android.widget.EditText(this);
        name.setHint("الاسم (إيجار، نت، اشتراك...)");
        name.setText(r.name);
        name.setTextColor(Ui.text);
        name.setTypeface(Ui.font(false));
        box.addView(name);

        final android.widget.EditText amount = new android.widget.EditText(this);
        amount.setHint("المبلغ");
        amount.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if (r.amount > 0) amount.setText(Money.plain(r.amount).replace(",", ""));
        amount.setTextColor(Ui.text);
        amount.setTypeface(Ui.font(false));
        box.addView(amount);

        final android.widget.EditText day = new android.widget.EditText(this);
        day.setHint("يوم الاستحقاق في الشهر (1-28)");
        day.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        day.setText(String.valueOf(r.day));
        day.setTextColor(Ui.text);
        day.setTypeface(Ui.font(false));
        box.addView(day);

        box.addView(Ui.t(this, "التصنيف", 12f, Ui.muted, false));
        final List<Models.Category> cats = repo.categories(Models.TYPE_EXPENSE, false);
        String[] catNames = new String[cats.size()];
        int sel = 0;
        for (int i = 0; i < cats.size(); i++) {
            catNames[i] = cats.get(i).icon + "  " + cats.get(i).name;
            if (cats.get(i).id == r.categoryId) sel = i;
        }
        final int[] chosen = {sel};
        TextView catBtn = Ui.smallButton(this, cats.isEmpty() ? "بدون تصنيف" : catNames[sel], Ui.accent);
        catBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Dialogs.choice(RecurringActivity.this, "التصنيف", catNames, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        chosen[0] = which;
                        r.categoryId = cats.get(which).id;
                        toast(cats.get(which).name);
                    }
                });
            }
        });
        box.addView(catBtn);

        android.widget.CheckBox auto = new android.widget.CheckBox(this);
        auto.setText("سجّلها لوحدها أول ما يجي الميعاد");
        auto.setChecked(r.autoAdd);
        auto.setTextColor(Ui.text);
        auto.setTypeface(Ui.font(false));
        box.addView(auto);

        android.widget.CheckBox active = new android.widget.CheckBox(this);
        active.setText("شغّالة");
        active.setChecked(r.active);
        active.setTextColor(Ui.text);
        active.setTypeface(Ui.font(false));
        box.addView(active);

        android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(this);
        b.setTitle(existing == null ? "التزام جديد" : "تعديل التزام");
        b.setView(box);
        b.setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface d, int w) {
                String n = name.getText().toString().trim();
                long amt = Money.parse(amount.getText().toString());
                if (n.isEmpty()) {
                    toast("اكتب الاسم");
                    return;
                }
                if (amt <= 0) {
                    toast("اكتب مبلغ صحيح");
                    return;
                }
                int dayV;
                try {
                    dayV = Integer.parseInt(day.getText().toString().trim());
                } catch (Throwable t) {
                    dayV = 1;
                }
                r.name = n;
                r.amount = amt;
                r.day = Math.min(Math.max(dayV, 1), 28);
                r.autoAdd = auto.isChecked();
                r.active = active.isChecked();
                if (existing == null) repo.addRecurring(r);
                else repo.updateRecurring(r);
                dataChanged();
                render();
            }
        });
        b.setNegativeButton("إلغاء", null);
        if (existing != null) {
            b.setNeutralButton("امسح", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int w) {
                    repo.deleteRecurring(r.id);
                    dataChanged();
                    render();
                }
            });
        }
        b.show();
    }
}
