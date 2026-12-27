package com.sam.masareefy;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

public class AccountsActivity extends BaseActivity {

    private LinearLayout content;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list);
        setRtl();
        content = findViewById(R.id.content);
        Ui.header(this, "المحافظ والحسابات", "كاش، محفظة، بنك، فيزا");
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        content.removeAllViews();
        List<Models.Account> accounts = repo.accounts(false);

        LinearLayout hero = Ui.card(this);
        hero.addView(Ui.t(this, "إجمالي اللي معاك", 12.5f, Ui.muted, false));
        TextView amount = Ui.t(this, Money.fmt(repo.totalBalance()), 26f, Ui.text, true);
        amount.setPadding(0, Ui.dp(this, 6), 0, 0);
        hero.addView(amount);
        content.addView(hero);

        LinearLayout card = Ui.card(this);
        card.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
        if (accounts.isEmpty()) Ui.empty(card, this, "👛", "مفيش حسابات", "ضيف كاش أو محفظة.");
        for (int i = 0; i < accounts.size(); i++) {
            final Models.Account a = accounts.get(i);
            long bal = repo.accountBalance(a.id);
            LinearLayout row = Ui.listRow(this, icon(a.kind), Ui.accent, a.name,
                    kindName(a.kind) + (a.opening > 0 ? " · بداية " + Money.fmt(a.opening) : ""),
                    Money.fmt(bal), bal >= 0 ? Ui.text : Ui.danger, true);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    edit(a);
                }
            });
            card.addView(row);
            if (i < accounts.size() - 1) card.addView(Ui.line(this));
        }
        content.addView(card);

        LinearLayout buttons = Ui.h(this);
        TextView add = Ui.button(this, "＋ حساب جديد", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                edit(null);
            }
        });
        add.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        buttons.addView(add);
        TextView transfer = Ui.smallButton(this, "⇄ تحويل", Ui.accent);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.setMarginStart(Ui.dp(this, 8));
        transfer.setLayoutParams(tlp);
        transfer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                transfer();
            }
        });
        buttons.addView(transfer);
        content.addView(buttons);
    }

    private String icon(int kind) {
        switch (kind) {
            case Models.ACC_WALLET:
                return "📱";
            case Models.ACC_BANK:
                return "🏦";
            case Models.ACC_CARD:
                return "💳";
            default:
                return "💵";
        }
    }

    private String kindName(int kind) {
        switch (kind) {
            case Models.ACC_WALLET:
                return "محفظة موبايل";
            case Models.ACC_BANK:
                return "حساب بنك";
            case Models.ACC_CARD:
                return "فيزا";
            default:
                return "كاش";
        }
    }

    private void edit(final Models.Account existing) {
        final Models.Account a = existing == null ? new Models.Account() : existing;
        LinearLayout box = Ui.v(this);
        box.setPadding(Ui.dp(this, 18), Ui.dp(this, 10), Ui.dp(this, 18), 0);

        final android.widget.EditText name = new android.widget.EditText(this);
        name.setHint("اسم الحساب");
        name.setText(a.name);
        name.setTextColor(Ui.text);
        name.setTypeface(Ui.font(false));
        box.addView(name);

        final android.widget.EditText opening = new android.widget.EditText(this);
        opening.setHint("الرصيد اللي بدأت بيه (اختياري)");
        opening.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if (a.opening != 0) opening.setText(Money.plain(a.opening).replace(",", ""));
        opening.setTextColor(Ui.text);
        opening.setTypeface(Ui.font(false));
        box.addView(opening);

        final int[] kind = {a.kind};
        final TextView kindBtn = Ui.smallButton(this, kindName(a.kind), Ui.accent);
        kindBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Dialogs.choice(AccountsActivity.this, "النوع", new String[]{"كاش", "محفظة موبايل", "حساب بنك", "فيزا"},
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int which) {
                                kind[0] = which;
                                kindBtn.setText(kindName(which));
                            }
                        });
            }
        });
        box.addView(kindBtn);

        android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(this);
        b.setTitle(existing == null ? "حساب جديد" : "تعديل حساب");
        b.setView(box);
        b.setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface d, int w) {
                String n = name.getText().toString().trim();
                if (n.isEmpty()) {
                    toast("اكتب اسم الحساب");
                    return;
                }
                a.name = n;
                long op = Money.parse(opening.getText().toString());
                a.opening = op > 0 ? op : 0;
                a.kind = kind[0];
                if (existing == null) repo.addAccount(a);
                else repo.updateAccount(a);
                dataChanged();
                render();
            }
        });
        b.setNegativeButton("إلغاء", null);
        b.show();
    }

    private void transfer() {
        final List<Models.Account> accounts = repo.accounts(false);
        if (accounts.size() < 2) {
            toast("محتاج حسابين على الأقل");
            return;
        }
        LinearLayout box = Ui.v(this);
        box.setPadding(Ui.dp(this, 18), Ui.dp(this, 10), Ui.dp(this, 18), 0);

        final int[] from = {0};
        final int[] to = {1};
        final TextView fromBtn = Ui.smallButton(this, "من: " + accounts.get(0).name, Ui.accent);
        final TextView toBtn = Ui.smallButton(this, "إلى: " + accounts.get(1).name, Ui.accent);
        final android.widget.EditText amount = new android.widget.EditText(this);
        amount.setHint("المبلغ");
        amount.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        amount.setTextColor(Ui.text);
        amount.setTypeface(Ui.font(false));

        fromBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Dialogs.choice(AccountsActivity.this, "من حساب", names(accounts), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        from[0] = which;
                        fromBtn.setText("من: " + accounts.get(which).name);
                    }
                });
            }
        });
        toBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Dialogs.choice(AccountsActivity.this, "إلى حساب", names(accounts), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        to[0] = which;
                        toBtn.setText("إلى: " + accounts.get(which).name);
                    }
                });
            }
        });

        box.addView(fromBtn);
        box.addView(toBtn);
        box.addView(amount);

        new android.app.AlertDialog.Builder(this)
                .setTitle("تحويل بين حسابين")
                .setView(box)
                .setPositiveButton("حوّل", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        long v = Money.parse(amount.getText().toString());
                        if (v <= 0) {
                            toast("اكتب مبلغ صحيح");
                            return;
                        }
                        if (from[0] == to[0]) {
                            toast("اختار حسابين مختلفين");
                            return;
                        }
                        long now = System.currentTimeMillis();
                        Models.Entry out = new Models.Entry();
                        out.type = Models.TYPE_TRANSFER_OUT;
                        out.amount = v;
                        out.accountId = accounts.get(from[0]).id;
                        out.ts = now;
                        out.note = "تحويل إلى " + accounts.get(to[0]).name;
                        repo.addEntry(out);

                        Models.Entry in = new Models.Entry();
                        in.type = Models.TYPE_TRANSFER_IN;
                        in.amount = v;
                        in.accountId = accounts.get(to[0]).id;
                        in.ts = now;
                        in.note = "تحويل من " + accounts.get(from[0]).name;
                        repo.addEntry(in);

                        dataChanged();
                        toast("اتحوّل");
                        render();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private String[] names(List<Models.Account> accounts) {
        String[] out = new String[accounts.size()];
        for (int i = 0; i < accounts.size(); i++) out[i] = accounts.get(i).name;
        return out;
    }
}
