package com.sam.masareefy;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

public class SearchActivity extends BaseActivity {

    private LinearLayout content;
    private EditText query;
    private long from = 0;
    private long to = 0;
    private int period = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list);
        setRtl();
        content = findViewById(R.id.content);
        Ui.header(this, "بحث", "دور في حركاتك");
        buildSearchBar();
        applyPeriod(0);
        render();
    }

    private void buildSearchBar() {
        android.widget.FrameLayout area = findViewById(R.id.search_area);
        area.removeAllViews();
        LinearLayout wrap = Ui.v(this);
        wrap.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), Ui.dp(this, 6));

        query = new EditText(this);
        query.setHint("اكتب كلمة من الملاحظة...");
        query.setTextColor(Ui.text);
        query.setHintTextColor(Ui.muted);
        query.setTypeface(Ui.font(false));
        query.setTextSize(13f);
        query.setBackground(Ui.round(this, Ui.chip, 12));
        query.setPadding(Ui.dp(this, 12), Ui.dp(this, 9), Ui.dp(this, 12), Ui.dp(this, 9));
        query.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                render();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        wrap.addView(query);

        LinearLayout chips = Ui.h(this);
        chips.setPadding(0, Ui.dp(this, 8), 0, 0);
        String[] labels = {"الشهر ده", "الشهر اللي فات", "آخر 3 شهور", "الكل"};
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            boolean on = period == i;
            TextView c = Ui.t(this, labels[i], 12f, on ? Ui.accent : Ui.muted, on);
            c.setBackground(on ? Ui.roundStroke(this, Ui.accentSoft, 12, Ui.accent, 1.2f) : Ui.round(this, Ui.chip, 12));
            c.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Ui.dp(this, 6));
            c.setLayoutParams(lp);
            c.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    applyPeriod(idx);
                    buildSearchBar();
                    render();
                }
            });
            chips.addView(c);
        }
        wrap.addView(chips);
        area.addView(wrap);
    }

    private void applyPeriod(int idx) {
        period = idx;
        long now = System.currentTimeMillis();
        int fd = prefs.firstDay();
        long ps = DateUtil.periodStart(now, fd);
        switch (idx) {
            case 0:
                from = ps;
                to = DateUtil.periodEnd(ps);
                break;
            case 1:
                from = DateUtil.addMonths(ps, -1);
                to = ps;
                break;
            case 2:
                from = DateUtil.addMonths(ps, -2);
                to = DateUtil.periodEnd(ps);
                break;
            default:
                from = 0;
                to = Long.MAX_VALUE / 2;
        }
    }

    private void render() {
        if (content == null || query == null) return;
        content.removeAllViews();
        List<Models.Entry> results = repo.search(query.getText().toString(), from, to, 0, 0, 0, 0);

        long total = 0;
        for (Models.Entry e : results) {
            if (e.type == Models.TYPE_EXPENSE) total += e.amount;
            else total -= e.amount;
        }

        LinearLayout hero = Ui.card(this);
        hero.addView(Ui.t(this, "نتايج البحث: " + results.size() + " حركة", 12.5f, Ui.muted, false));
        hero.addView(Ui.t(this, Money.fmt(total), 24f, total >= 0 ? Ui.text : Ui.danger, true));
        content.addView(hero);

        if (results.isEmpty()) {
            LinearLayout empty = Ui.card(this);
            Ui.empty(empty, this, "🔍", "مفيش نتايج", "جرب كلمة تانية أو وسّع الفترة.");
            content.addView(empty);
            return;
        }

        String lastDay = "";
        LinearLayout card = null;
        for (int i = 0; i < results.size(); i++) {
            Models.Entry e = results.get(i);
            String day = DateUtil.dayKey(e.ts);
            if (!day.equals(lastDay)) {
                lastDay = day;
                card = Ui.card(this);
                card.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 6));
                card.addView(Ui.t(this, DateUtil.dayLabel(e.ts), 12.5f, Ui.muted, true));
                content.addView(card);
            }
            Models.Category cat = repo.category(e.categoryId);
            final Models.Entry fe = e;
            LinearLayout row = Ui.listRow(this, cat == null ? "•" : cat.icon,
                    cat == null ? Ui.accent : cat.color,
                    cat == null ? "بدون تصنيف" : cat.name,
                    (e.note == null || e.note.isEmpty() ? DateUtil.timeLabel(e.ts) : e.note),
                    (e.type == Models.TYPE_INCOME ? "+" : "-") + Money.plain(e.amount),
                    Ui.accentFor(e.type), true);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent i = new Intent(SearchActivity.this, AddEntryActivity.class);
                    i.putExtra("entry_id", fe.id);
                    startActivity(i);
                }
            });
            if (card != null) card.addView(row);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }
}
