package com.sam.masareefy;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;

public class AboutActivity extends BaseActivity {

    private LinearLayout content;
    private TextView updateState;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scroll);
        setRtl();
        content = findViewById(R.id.content);
        Ui.header(this, "عن التطبيق", "مصاريفي");
        render();
    }

    private void render() {
        content.removeAllViews();

        LinearLayout hero = Ui.card(this);
        hero.addView(Ui.t(this, "مصاريفي", 22f, Ui.text, true));
        hero.addView(Ui.t(this, "الإصدار " + Updater.currentVersion(this), 12.5f, Ui.muted, false));
        hero.addView(Ui.t(this, "كل حاجة عن مصاريفك في مكان واحد. بياناتك على تليفونك.",
                12.5f, Ui.muted, false));
        content.addView(hero);

        LinearLayout update = Ui.card(this);
        update.addView(Ui.t(this, "التحديث", 13.5f, Ui.text, true));
        updateState = Ui.t(this, "اضغط عشان تتأكد إن فيه إصدار أحدث.", 12f, Ui.muted, false);
        update.addView(updateState);
        TextView check = Ui.button(this, "شوف التحديثات", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                checkUpdate();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 10);
        check.setLayoutParams(lp);
        update.addView(check);
        content.addView(update);

        LinearLayout crash = Ui.card(this);
        crash.addView(Ui.t(this, "لو التطبيق وقع", 13.5f, Ui.text, true));
        int crashes = CrashLog.count(this);
        crash.addView(Ui.t(this, crashes == 0 ? "مفيش أي مشكلة متسجلة." : "فيه " + crashes + " تقرير مشكلة متسجل.",
                12f, crashes == 0 ? Ui.muted : Ui.warn, false));
        if (crashes > 0) {
            TextView send = Ui.smallButton(this, "ابعت تقرير المشكلة", Ui.danger);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            slp.topMargin = Ui.dp(this, 10);
            send.setLayoutParams(slp);
            send.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    File f = CrashLog.latest(AboutActivity.this);
                    if (f == null) toast("مفيش تقرير");
                    else CrashLog.share(AboutActivity.this, f);
                }
            });
            crash.addView(send);
        }
        content.addView(crash);

        LinearLayout other = Ui.card(this);
        other.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), 0);
        other.addView(Dialogs.settingRow(this, "النسخ الاحتياطي", "›", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new android.content.Intent(AboutActivity.this, BackupActivity.class));
            }
        }));
        other.addView(Ui.line(this));
        other.addView(Dialogs.settingRow(this, "الإعدادات", "›", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        }));
        content.addView(other);
    }

    private void checkUpdate() {
        updateState.setText("بيسأل...");
        Updater.checkAsync(this, new Updater.Callback() {
            @Override
            public void done(final Updater.Result r) {
                if (!r.error.isEmpty()) {
                    updateState.setText("مش قادر يوصل للتحديثات: " + r.error);
                    return;
                }
                if (!r.hasUpdate) {
                    updateState.setText("انت على آخر إصدار (" + Updater.currentVersion(AboutActivity.this) + ").");
                    return;
                }
                updateState.setText("فيه إصدار " + r.version + " متاح.");
                Dialogs.confirm(AboutActivity.this, "تحديث " + r.version,
                        r.notes.isEmpty() ? "نزّل الإصدار الجديد؟" : r.notes, "نزّل", new Runnable() {
                            @Override
                            public void run() {
                                Updater.downloadAndInstall(AboutActivity.this, r.apkUrl, r.sha256, r.version);
                            }
                        });
            }
        });
    }
}
