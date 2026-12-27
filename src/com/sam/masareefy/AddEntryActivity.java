package com.sam.masareefy;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Calendar;
import java.util.List;

public class AddEntryActivity extends BaseActivity {

    private static final int REQ_PHOTO = 301;

    private int type = Models.TYPE_EXPENSE;
    private String amountText = "";
    private long categoryId = 0;
    private long accountId = 0;
    private long ts = 0;
    private String photo = null;
    private boolean makeRecurring = false;
    private long editingId = 0;

    private TextView amountDisplay;
    private LinearLayout categoriesBox;
    private LinearLayout accountsBox;
    private LinearLayout optionsBox;
    private LinearLayout typeRow;
    private EditText noteInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add);
        setRtl();

        editingId = getIntent().getLongExtra("entry_id", 0);
        ts = System.currentTimeMillis();

        List<Models.Account> accounts = repo.accounts(false);
        if (!accounts.isEmpty()) accountId = accounts.get(0).id;

        if (editingId > 0) {
            Models.Entry e = repo.entry(editingId);
            if (e != null) {
                type = e.type == Models.TYPE_INCOME ? Models.TYPE_INCOME : Models.TYPE_EXPENSE;
                amountText = Money.plain(e.amount).replace(",", "");
                categoryId = e.categoryId;
                accountId = e.accountId;
                ts = e.ts;
                photo = e.photo;
            }
        }

        if (savedInstanceState != null) {
            amountText = savedInstanceState.getString("amount", amountText);
            categoryId = savedInstanceState.getLong("category", categoryId);
            accountId = savedInstanceState.getLong("account", accountId);
            ts = savedInstanceState.getLong("ts", ts);
            type = savedInstanceState.getInt("type", type);
            photo = savedInstanceState.getString("photo", photo);
            makeRecurring = savedInstanceState.getBoolean("recurring", makeRecurring);
        }

        Ui.header(this, editingId > 0 ? "تعديل حركة" : "حركة جديدة", null);

        amountDisplay = findViewById(R.id.amount_display);
        categoriesBox = findViewById(R.id.categories_container);
        accountsBox = findViewById(R.id.accounts_container);
        optionsBox = findViewById(R.id.options_container);
        typeRow = findViewById(R.id.type_row);

        noteInput = new EditText(this);
        noteInput.setHint("ملاحظة (اختياري)");
        noteInput.setTextColor(Ui.text);
        noteInput.setHintTextColor(Ui.muted);
        noteInput.setTypeface(Ui.font(false));
        noteInput.setTextSize(13.5f);
        noteInput.setInputType(InputType.TYPE_CLASS_TEXT);
        noteInput.setBackground(Ui.round(this, Ui.chip, 12));
        noteInput.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = Ui.dp(this, 10);
        noteInput.setLayoutParams(nlp);

        if (editingId > 0) {
            Models.Entry e = repo.entry(editingId);
            if (e != null && e.note != null) noteInput.setText(e.note);
        }

        buildTypeRow();
        buildKeypad();
        refresh();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("amount", amountText);
        out.putLong("category", categoryId);
        out.putLong("account", accountId);
        out.putLong("ts", ts);
        out.putInt("type", type);
        out.putString("photo", photo);
        out.putBoolean("recurring", makeRecurring);
    }

    // --------------------------------------------------------- نوع الحركة

    private void buildTypeRow() {
        typeRow.removeAllViews();
        typeRow.addView(typeChip("مصروف", Models.TYPE_EXPENSE));
        View gap = new View(this);
        gap.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 8), 1));
        typeRow.addView(gap);
        typeRow.addView(typeChip("دخل", Models.TYPE_INCOME));
    }

    private TextView typeChip(final String label, final int t) {
        boolean on = type == t;
        TextView v = Ui.t(this, label, 13f, on ? (Ui.dark ? 0xFF06231C : 0xFFFFFFFF) : Ui.muted, true);
        v.setGravity(Gravity.CENTER);
        v.setBackground(on ? Ui.round(this, t == Models.TYPE_EXPENSE ? Ui.danger : Ui.income, 14)
                : Ui.round(this, Ui.chip, 14));
        v.setPadding(Ui.dp(this, 22), Ui.dp(this, 8), Ui.dp(this, 22), Ui.dp(this, 8));
        v.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                type = t;
                categoryId = 0;
                buildTypeRow();
                refresh();
            }
        });
        return v;
    }

    // --------------------------------------------------------- لوحة الأرقام

    private void buildKeypad() {
        GridLayout pad = findViewById(R.id.keypad);
        pad.removeAllViews();
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", ".", "0", "⌫"};
        for (final String k : keys) {
            TextView b = Ui.t(this, k, 22f, Ui.text, k.equals("⌫"));
            b.setGravity(Gravity.CENTER);
            b.setBackground(Ui.round(this, k.equals("⌫") ? Ui.chip : Ui.card, 14));
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.height = Ui.dp(this, 52);
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            lp.setMargins(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
            b.setLayoutParams(lp);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (k.equals("⌫")) amountText = Money.keypadBack(amountText);
                    else amountText = Money.keypadAppend(amountText, k);
                    updateAmount();
                }
            });
            pad.addView(b);
        }

        TextView save = Ui.button(this, editingId > 0 ? "احفظ التعديل" : "سجّل الحركة", true, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
            }
        });
        GridLayout.LayoutParams slp = new GridLayout.LayoutParams();
        slp.width = 0;
        slp.height = Ui.dp(this, 54);
        slp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 3, 1f);
        slp.setMargins(Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 4));
        save.setLayoutParams(slp);
        pad.addView(save);

        if (editingId > 0) {
            TextView del = Ui.smallButton(this, "امسح الحركة", Ui.danger);
            GridLayout.LayoutParams dlp = new GridLayout.LayoutParams();
            dlp.width = 0;
            dlp.height = Ui.dp(this, 46);
            dlp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 3, 1f);
            dlp.setMargins(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 8));
            del.setLayoutParams(dlp);
            del.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    confirmDelete();
                }
            });
            pad.addView(del);
        }
    }

    private void updateAmount() {
        String shown = amountText.isEmpty() ? "0" : amountText;
        amountDisplay.setText(shown);
        amountDisplay.setTextColor(type == Models.TYPE_INCOME ? Ui.income : Ui.text);
    }

    // --------------------------------------------------------- التصنيفات والحسابات

    private void refresh() {
        updateAmount();
        buildCategories();
        buildAccounts();
        buildOptions();
    }

    private void buildCategories() {
        categoriesBox.removeAllViews();
        List<Models.Category> cats = repo.categories(type, false);
        if (cats.isEmpty()) {
            categoriesBox.addView(Ui.t(this, "مفيش تصنيفات. ضيف تصنيف من الإعدادات.", 12f, Ui.muted, false));
            return;
        }
        if (categoryId == 0) categoryId = cats.get(0).id;

        categoriesBox.addView(Ui.t(this, "التصنيف", 12f, Ui.muted, false));

        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = Ui.h(this);
        chips.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 4));
        for (final Models.Category c : cats) {
            boolean on = c.id == categoryId;
            TextView chip = Ui.t(this, c.icon + "  " + c.name, 12.5f,
                    on ? Ui.withAlpha(c.color, 0xFF) : Ui.text, on);
            chip.setBackground(on
                    ? Ui.roundStroke(this, Ui.withAlpha(c.color, Ui.dark ? 0x33 : 0x1F), 14, c.color, 1.4f)
                    : Ui.round(this, Ui.chip, 14));
            chip.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Ui.dp(this, 8));
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    categoryId = c.id;
                    buildCategories();
                }
            });
            chips.addView(chip);
        }
        hsv.addView(chips);
        categoriesBox.addView(hsv);
    }

    private void buildAccounts() {
        accountsBox.removeAllViews();
        List<Models.Account> accounts = repo.accounts(false);
        if (accounts.isEmpty()) return;
        boolean found = false;
        for (Models.Account a : accounts) if (a.id == accountId) found = true;
        if (!found) accountId = accounts.get(0).id;

        LinearLayout wrap = Ui.v(this);
        wrap.addView(Ui.t(this, "دفعت من", 12f, Ui.muted, false));
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = Ui.h(this);
        chips.setPadding(0, Ui.dp(this, 8), 0, 0);
        for (final Models.Account a : accounts) {
            boolean on = a.id == accountId;
            TextView chip = Ui.t(this, accountIcon(a.kind) + "  " + a.name, 12f,
                    on ? Ui.accent : Ui.muted, on);
            chip.setBackground(on ? Ui.roundStroke(this, Ui.accentSoft, 12, Ui.accent, 1.2f) : Ui.round(this, Ui.chip, 12));
            chip.setPadding(Ui.dp(this, 12), Ui.dp(this, 7), Ui.dp(this, 12), Ui.dp(this, 7));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Ui.dp(this, 8));
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    accountId = a.id;
                    buildAccounts();
                }
            });
            chips.addView(chip);
        }
        hsv.addView(chips);
        wrap.addView(hsv);
        accountsBox.addView(wrap);
    }

    private String accountIcon(int kind) {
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

    private void buildOptions() {
        optionsBox.removeAllViews();

        LinearLayout dateRow = Ui.h(this);
        dateRow.setPadding(0, Ui.dp(this, 12), 0, 0);
        dateRow.addView(Ui.t(this, "التاريخ", 12f, Ui.muted, false));
        TextView dv = Ui.t(this, "  " + DateUtil.relativeDay(ts) + " " + DateUtil.timeLabel(ts), 12.5f, Ui.accent, true);
        dateRow.addView(dv);
        dateRow.setClickable(true);
        dateRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickDate();
            }
        });
        optionsBox.addView(dateRow);

        optionsBox.addView(noteInput);

        // صورة
        LinearLayout photoRow = Ui.h(this);
        photoRow.setPadding(0, Ui.dp(this, 10), 0, 0);
        TextView pick = Ui.smallButton(this, photo == null ? "📷  صورة الفاتورة" : "✓ صورة مرفقة - تغيير", Ui.muted);
        pick.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("image/*");
                startActivityForResult(i, REQ_PHOTO);
            }
        });
        photoRow.addView(pick);
        if (photo != null) {
            TextView clear = Ui.t(this, "  امسح", 12f, Ui.danger, true);
            clear.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    photo = null;
                    buildOptions();
                }
            });
            photoRow.addView(clear);
        }
        optionsBox.addView(photoRow);

        // تكرار شهري
        LinearLayout recRow = Ui.h(this);
        recRow.setPadding(0, Ui.dp(this, 14), 0, 0);
        final TextView box = Ui.t(this, makeRecurring ? "☑" : "☐", 16f, Ui.accent, false);
        recRow.addView(box);
        TextView recLabel = Ui.t(this, "  خليها تتكرر كل شهر في نفس اليوم", 12.5f, Ui.muted, false);
        recRow.addView(recLabel);
        recRow.setClickable(true);
        recRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                makeRecurring = !makeRecurring;
                box.setText(makeRecurring ? "☑" : "☐");
            }
        });
        optionsBox.addView(recRow);
    }

    private void pickDate() {
        Calendar c = DateUtil.cal(ts);
        DatePickerDialog d = new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker view, int year, int month, int day) {
                Calendar old = DateUtil.cal(ts);
                ts = DateUtil.at(year, month, day, old.get(Calendar.HOUR_OF_DAY), old.get(Calendar.MINUTE));
                buildOptions();
            }
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        d.show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PHOTO && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Throwable ignored) {
            }
            photo = uri.toString();
            buildOptions();
        }
    }

    // --------------------------------------------------------- الحفظ

    private void save() {
        long amount = Money.parse(amountText);
        if (amount <= 0) {
            toast("اكتب المبلغ الأول");
            return;
        }
        if (categoryId == 0) {
            toast("اختار تصنيف");
            return;
        }
        if (accountId == 0) {
            List<Models.Account> accounts = repo.accounts(false);
            if (accounts.isEmpty()) {
                toast("مفيش حساب. ضيف حساب من المحافظ.");
                return;
            }
            accountId = accounts.get(0).id;
        }

        Models.Entry e = new Models.Entry();
        e.type = type;
        e.amount = amount;
        e.categoryId = categoryId;
        e.accountId = accountId;
        e.ts = ts;
        e.note = noteInput.getText().toString().trim();
        e.photo = photo;

        if (editingId > 0) {
            e.id = editingId;
            repo.updateEntry(e);
            toast("اتعدّلت");
        } else {
            repo.addEntry(e);
            if (makeRecurring) {
                Models.Recurring r = new Models.Recurring();
                r.name = e.note.isEmpty() ? Ui.categoryName(this, categoryId) : e.note;
                r.amount = amount;
                r.type = type;
                r.categoryId = categoryId;
                r.accountId = accountId;
                r.day = DateUtil.cal(ts).get(Calendar.DAY_OF_MONTH);
                r.autoAdd = true;
                r.active = true;
                repo.addRecurring(r);
            }
            toast("اتسجلت");
        }
        dataChanged();
        finish();
    }

    private void confirmDelete() {
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("تمسح الحركة؟");
        b.setMessage("مش هتقدر ترجعها تاني.");
        b.setPositiveButton("امسح", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface d, int w) {
                repo.deleteEntry(editingId);
                dataChanged();
                toast("اتمسحت");
                finish();
            }
        });
        b.setNegativeButton("إلغاء", null);
        b.show();
    }
}
