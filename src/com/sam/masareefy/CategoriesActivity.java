package com.sam.masareefy;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

public class CategoriesActivity extends BaseActivity {

    private static final String[] ICONS = {"🍽", "🚕", "💡", "🏠", "💊", "📚", "👕", "🎬", "🎁", "📱", "🔧", "☕", "⛽", "🧾", "✈", "🎓", "🐾", "💼", "➕", "•"};
    private static final int[] COLORS = {0xFFE4572E, 0xFF2E86AB, 0xFFF2A541, 0xFF6A4C93, 0xFFE0486B,
            0xFF3B7DD8, 0xFFB5179E, 0xFF8E44AD, 0xFFD64545, 0xFF1B998B, 0xFF5C6B73, 0xFF1B8A5A};

    private int type = Models.TYPE_EXPENSE;
    private LinearLayout content;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list);
        setRtl();
        content = findViewById(R.id.content);
        Ui.header(this, "التصنيفات", "ضيف أو عدّل تصنيفاتك");
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        content.removeAllViews();

        LinearLayout tabs = Ui.h(this);
        tabs.setPadding(0, 0, 0, Ui.dp(this, 10));
        tabs.addView(tab("مصاريف", Models.TYPE_EXPENSE));
        View gap = new View(this);
        gap.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 8), 1));
        tabs.addView(gap);
        tabs.addView(tab("دخل", Models.TYPE_INCOME));
        content.addView(tabs);

        long ps = DateUtil.periodStart(System.currentTimeMillis(), prefs.firstDay());
        long pe = DateUtil.periodEnd(ps);

        List<Models.Category> cats = repo.categories(type, true);
        LinearLayout card = Ui.card(this);
        card.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
        boolean any = false;
        for (int i = 0; i < cats.size(); i++) {
            final Models.Category c = cats.get(i);
            long spent = type == Models.TYPE_EXPENSE ? repo.categorySpend(c.id, ps, pe) : repo.sum(ps, pe, Models.TYPE_INCOME);
            String sub = type == Models.TYPE_EXPENSE
                    ? "الشهر ده: " + Money.fmt(spent) + (c.cap > 0 ? " من " + Money.fmt(c.cap) : "")
                    : "تصنيف دخل";
            if (c.archived) sub = "مخفي · " + sub;
            LinearLayout row = Ui.listRow(this, c.icon, c.color, c.name, sub, null, Ui.text, true);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    edit(c);
                }
            });
            card.addView(row);
            if (i < cats.size() - 1) card.addView(Ui.line(this));
            any = true;
        }
        if (!any) Ui.empty(card, this, "🗂", "مفيش تصنيفات", "ضيف أول تصنيف.");
        content.addView(card);

        TextView add = Ui.button(this, "＋ تصنيف جديد", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                edit(null);
            }
        });
        content.addView(add);
    }

    private TextView tab(String label, final int t) {
        boolean on = type == t;
        TextView v = Ui.t(this, label, 13f, on ? (Ui.dark ? 0xFF06231C : 0xFFFFFFFF) : Ui.muted, true);
        v.setGravity(Gravity.CENTER);
        v.setBackground(on ? Ui.round(this, Ui.accent, 14) : Ui.round(this, Ui.chip, 14));
        v.setPadding(Ui.dp(this, 20), Ui.dp(this, 8), Ui.dp(this, 20), Ui.dp(this, 8));
        v.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                type = t;
                render();
            }
        });
        return v;
    }

    private void edit(final Models.Category existing) {
        final Models.Category c = existing == null ? new Models.Category() : existing;
        if (existing == null) {
            c.type = type;
            c.color = COLORS[0];
            c.icon = ICONS[0];
            c.sort = 99;
        }

        LinearLayout box = Ui.v(this);
        box.setPadding(Ui.dp(this, 18), Ui.dp(this, 10), Ui.dp(this, 18), 0);

        final android.widget.EditText name = new android.widget.EditText(this);
        name.setHint("اسم التصنيف");
        name.setText(c.name);
        name.setTextColor(Ui.text);
        name.setTypeface(Ui.font(false));
        box.addView(name);

        box.addView(Ui.t(this, "الأيقونة", 12f, Ui.muted, false));
        LinearLayout iconRow = Ui.h(this);
        final TextView[] iconViews = new TextView[ICONS.length];
        for (int i = 0; i < ICONS.length && i < 10; i++) {
            final String ic = ICONS[i];
            final TextView tv = Ui.t(this, ic, 16f, Ui.text, false);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));
            if (ic.equals(c.icon)) tv.setBackground(Ui.round(this, Ui.accentSoft, 10));
            tv.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    c.icon = ic;
                    for (TextView x : iconViews) if (x != null) x.setBackground(null);
                    tv.setBackground(Ui.round(CategoriesActivity.this, Ui.accentSoft, 10));
                }
            });
            iconViews[i] = tv;
            iconRow.addView(tv);
        }
        box.addView(iconRow);

        box.addView(Ui.t(this, "اللون", 12f, Ui.muted, false));
        LinearLayout colorRow = Ui.h(this);
        for (int i = 0; i < COLORS.length; i++) {
            final int col = COLORS[i];
            View dot = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24));
            lp.setMarginEnd(Ui.dp(this, 8));
            dot.setLayoutParams(lp);
            dot.setBackground(Ui.round(this, col, 12));
            dot.setAlpha(col == c.color ? 1f : 0.45f);
            dot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    c.color = col;
                    for (int j = 0; j < colorRow.getChildCount(); j++) {
                        View child = colorRow.getChildAt(j);
                        child.setAlpha(COLORS[j] == col ? 1f : 0.45f);
                    }
                }
            });
            colorRow.addView(dot);
        }
        box.addView(colorRow);

        final android.widget.EditText cap = new android.widget.EditText(this);
        cap.setHint("سقف شهري للتصنيف (اختياري)");
        if (c.cap > 0) cap.setText(Money.plain(c.cap).replace(",", ""));
        cap.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        cap.setTextColor(Ui.text);
        cap.setTypeface(Ui.font(false));
        box.addView(cap);

        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle(existing == null ? "تصنيف جديد" : "تعديل تصنيف");
        b.setView(box);
        b.setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface d, int w) {
                String n = name.getText().toString().trim();
                if (n.isEmpty()) {
                    toast("اكتب اسم التصنيف");
                    return;
                }
                c.name = n;
                long capV = Money.parse(cap.getText().toString());
                c.cap = capV > 0 ? capV : 0;
                if (existing == null) repo.addCategory(c);
                else repo.updateCategory(c);
                dataChanged();
                render();
            }
        });
        b.setNegativeButton("إلغاء", null);
        if (existing != null) {
            b.setNeutralButton(c.archived ? "إظهار" : "إخفاء", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int w) {
                    repo.archiveCategory(c.id, !c.archived);
                    render();
                }
            });
        }
        b.show();
    }
}
