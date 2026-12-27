package com.sam.masareefy;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** مربعات الحوار اللي بتتكرر في كل الشاشات. */
public final class Dialogs {

    public interface TextCb {
        void ok(String value);
    }

    public interface MoneyCb {
        void ok(long piastres);
    }

    public interface IntCb {
        void ok(int value);
    }

    private Dialogs() {}

    public static void text(Activity a, String title, String hint, String initial, final TextCb cb) {
        final EditText in = input(a, hint, initial, InputType.TYPE_CLASS_TEXT);
        new AlertDialog.Builder(a)
                .setTitle(title)
                .setView(wrap(a, in))
                .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        cb.ok(in.getText().toString().trim());
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    public static void money(Activity a, String title, String hint, long initial, final MoneyCb cb) {
        String init = initial > 0 ? Money.plain(initial).replace(",", "") : "";
        final EditText in = input(a, hint, init, InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        new AlertDialog.Builder(a)
                .setTitle(title)
                .setView(wrap(a, in))
                .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        long v = Money.parse(in.getText().toString());
                        if (v < 0) {
                            Ui.toast(a, "المبلغ مش مفهوم");
                            return;
                        }
                        cb.ok(v);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    public static void number(Activity a, String title, String hint, int initial, final IntCb cb) {
        final EditText in = input(a, hint, initial > 0 ? String.valueOf(initial) : "",
                InputType.TYPE_CLASS_NUMBER);
        new AlertDialog.Builder(a)
                .setTitle(title)
                .setView(wrap(a, in))
                .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        try {
                            cb.ok(Integer.parseInt(in.getText().toString().trim()));
                        } catch (Throwable t) {
                            Ui.toast(a, "اكتب رقم صحيح");
                        }
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    public static void choice(Activity a, String title, String[] items, DialogInterface.OnClickListener cb) {
        new AlertDialog.Builder(a).setTitle(title).setItems(items, cb)
                .setNegativeButton("إلغاء", null).show();
    }

    public static void confirm(Activity a, String title, String message, String positive, final Runnable ok) {
        new AlertDialog.Builder(a)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(positive, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        ok.run();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private static EditText input(Activity a, String hint, String initial, int type) {
        EditText in = new EditText(a);
        in.setHint(hint);
        in.setInputType(type);
        in.setText(initial);
        in.setTextColor(Ui.text);
        in.setHintTextColor(Ui.muted);
        in.setTypeface(Ui.font(false));
        return in;
    }

    private static View wrap(Activity a, View child) {
        LinearLayout box = Ui.v(a);
        box.setPadding(Ui.dp(a, 18), Ui.dp(a, 8), Ui.dp(a, 18), 0);
        box.addView(child, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return box;
    }

    /** سطر بسيط داخل أي شاشة: عنوان + قيمة + سهم */
    public static LinearLayout settingRow(Activity a, String title, String value, View.OnClickListener click) {
        LinearLayout row = Ui.h(a);
        row.setPadding(0, Ui.dp(a, 13), 0, Ui.dp(a, 13));
        TextView t = Ui.t(a, title, 13.5f, Ui.text, false);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(t);
        if (value != null) {
            TextView v = Ui.t(a, value, 12.5f, Ui.muted, true);
            v.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(v);
        }
        if (click != null) {
            row.setClickable(true);
            row.setOnClickListener(click);
        }
        return row;
    }
}
