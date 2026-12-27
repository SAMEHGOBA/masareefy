package com.sam.masareefy;

import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TimePicker;

import java.util.Calendar;

public class SettingsActivity extends BaseActivity {

    private LinearLayout content;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scroll);
        setRtl();
        content = findViewById(R.id.content);
        Ui.header(this, "الإعدادات", null);
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        content.removeAllViews();

        content.addView(Ui.sectionTitle(this, "الشهر والمبالغ"));
        LinearLayout general = Ui.card(this);
        general.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), 0);
        general.addView(Dialogs.settingRow(this, "العملة", prefs.currency(), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Dialogs.choice(SettingsActivity.this, "العملة", new String[]{"ج.م", "ر.س", "د.إ", "USD", "EUR"},
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int which) {
                                String[] c = {"ج.م", "ر.س", "د.إ", "USD", "EUR"};
                                prefs.setCurrency(c[which]);
                                render();
                            }
                        });
            }
        }));
        general.addView(Ui.line(this));
        general.addView(Dialogs.settingRow(this, "أول يوم في الشهر", String.valueOf(prefs.firstDay()), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Dialogs.number(SettingsActivity.this, "أول يوم في الشهر", "من 1 لـ28 (لو مرتبك يوم 25 اكتب 25)", prefs.firstDay(), new Dialogs.IntCb() {
                    @Override
                    public void ok(int value) {
                        prefs.setFirstDay(value);
                        render();
                    }
                });
            }
        }));
        general.addView(Ui.line(this));
        general.addView(Dialogs.settingRow(this, "الميزانية والسقوف", "›", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, BudgetActivity.class));
            }
        }));
        general.addView(Ui.line(this));
        general.addView(Dialogs.settingRow(this, "التصنيفات", "›", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, CategoriesActivity.class));
            }
        }));
        content.addView(general);

        content.addView(Ui.sectionTitle(this, "الشكل والخصوصية"));
        LinearLayout look = Ui.card(this);
        look.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), 0);
        String[] themes = {"حسب النظام", "فاتح", "غامق"};
        look.addView(Dialogs.settingRow(this, "المظهر", themes[prefs.theme()], new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Dialogs.choice(SettingsActivity.this, "المظهر", new String[]{"حسب النظام", "فاتح", "غامق"},
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int which) {
                                prefs.setTheme(which);
                                recreate();
                            }
                        });
            }
        }));
        look.addView(Ui.line(this));
        look.addView(Dialogs.settingRow(this, "إخفاء المبالغ", prefs.hideAmounts() ? "مفعّل" : "مقفول", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.setHideAmounts(!prefs.hideAmounts());
                render();
            }
        }));
        look.addView(Ui.line(this));
        look.addView(Dialogs.settingRow(this, "قفل بـPIN", prefs.pinHash() == null ? "مقفول" : "مفعّل", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pinDialog();
            }
        }));
        content.addView(look);

        content.addView(Ui.sectionTitle(this, "التذكيرات"));
        LinearLayout rem = Ui.card(this);
        rem.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), 0);
        rem.addView(Dialogs.settingRow(this, "تذكير يومي", prefs.reminderEnabled() ? "مفعّل" : "مقفول", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.setReminderEnabled(!prefs.reminderEnabled());
                Notifier.scheduleDaily(SettingsActivity.this);
                render();
            }
        }));
        rem.addView(Ui.line(this));
        int min = prefs.reminderMinute();
        String time = String.format(java.util.Locale.US, "%02d:%02d", min / 60, min % 60);
        rem.addView(Dialogs.settingRow(this, "وقت التذكير", time, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Calendar c = Calendar.getInstance();
                c.set(Calendar.HOUR_OF_DAY, prefs.reminderMinute() / 60);
                c.set(Calendar.MINUTE, prefs.reminderMinute() % 60);
                new TimePickerDialog(SettingsActivity.this, new TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(TimePicker view, int hourOfDay, int minute) {
                        prefs.setReminderMinute(hourOfDay * 60 + minute);
                        Notifier.scheduleDaily(SettingsActivity.this);
                        render();
                    }
                }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), false).show();
            }
        }));
        rem.addView(Ui.line(this));
        rem.addView(Dialogs.settingRow(this, "تنبيهات الميزانية", prefs.budgetAlerts() ? "مفعّل" : "مقفول", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.setBudgetAlerts(!prefs.budgetAlerts());
                render();
            }
        }));
        if (!Notifier.canNotify(this)) {
            rem.addView(Ui.line(this));
            LinearLayout warn = Ui.v(this);
            warn.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 12));
            warn.addView(Ui.t(this, "الإشعارات مقفولة — التذكير مش هيوصلك", 12.5f, Ui.danger, true));
            android.widget.TextView open = Ui.smallButton(this, "افتح إعدادات الإشعارات", Ui.danger);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(this, 8);
            open.setLayoutParams(lp);
            open.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    try {
                        Intent i = new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                        i.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName());
                        startActivity(i);
                    } catch (Throwable t) {
                        toast("افتح إعدادات الموبايل واسمح بالإشعارات");
                    }
                }
            });
            warn.addView(open);
            rem.addView(warn);
        }
        content.addView(rem);

        content.addView(Ui.sectionTitle(this, "البيانات"));
        LinearLayout data = Ui.card(this);
        data.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), 0);
        data.addView(Dialogs.settingRow(this, "النسخ الاحتياطي والاستعادة", "›", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, BackupActivity.class));
            }
        }));
        data.addView(Ui.line(this));
        data.addView(Dialogs.settingRow(this, "تسجيل الالتزامات تلقائيًا", prefs.autoPostRecurring() ? "مفعّل" : "مقفول", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.setAutoPostRecurring(!prefs.autoPostRecurring());
                render();
            }
        }));
        content.addView(data);

        content.addView(Ui.sectionTitle(this, "التطبيق"));
        LinearLayout about = Ui.card(this);
        about.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), 0);
        about.addView(Dialogs.settingRow(this, "عن التطبيق والتحديث", "v" + Updater.currentVersion(this), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, AboutActivity.class));
            }
        }));
        content.addView(about);
    }

    private void pinDialog() {
        if (prefs.pinHash() != null) {
            Dialogs.confirm(this, "تقفل الـPIN؟", "هيتم إلغاء القفل.", "الغِ القفل", new Runnable() {
                @Override
                public void run() {
                    prefs.setPinHash(null);
                    render();
                }
            });
            return;
        }
        Dialogs.text(this, "حدد رقم سري", "4 أرقام على الأقل", "", new Dialogs.TextCb() {
            @Override
            public void ok(String value) {
                if (value.length() < 4) {
                    toast("الرقم قصير");
                    return;
                }
                prefs.setPinHash(BaseActivity.sha256(value));
                toast("اتقفل");
                render();
            }
        });
    }
}
