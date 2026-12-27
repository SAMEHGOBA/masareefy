package com.sam.masareefy;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;

public class BackupActivity extends BaseActivity {

    private static final int REQ_CREATE = 401;
    private static final int REQ_OPEN = 402;

    private LinearLayout content;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scroll);
        setRtl();
        content = findViewById(R.id.content);
        Ui.header(this, "النسخ الاحتياطي", "نسخة على Drive أو على الجهاز");
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        content.removeAllViews();

        LinearLayout state = Ui.card(this);
        long last = prefs.lastBackupAt();
        state.addView(Ui.t(this, "آخر نسخة", 12.5f, Ui.muted, false));
        state.addView(Ui.t(this, last == 0 ? "لسه مفيش نسخة" : DateUtil.fullDate(last) + " · " + DateUtil.timeLabel(last),
                15f, Ui.text, true));
        String s = prefs.lastBackupState();
        if (!s.isEmpty()) {
            state.addView(Ui.t(this, s, 12f, s.startsWith("فشلت") ? Ui.danger : Ui.income, false));
        }
        content.addView(state);

        LinearLayout drive = Ui.card(this);
        drive.addView(Ui.t(this, "نسخة على Google Drive", 13.5f, Ui.text, true));
        drive.addView(Ui.t(this, prefs.backupUri() == null
                        ? "اختار ملف مرة واحدة، والتطبيق يكتب فيه لوحده."
                        : "الملف مربوط ✓",
                12f, Ui.muted, false));
        TextView pick = Ui.button(this, prefs.backupUri() == null ? "اختار ملف على Drive" : "تغيير الملف", false,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                        i.addCategory(Intent.CATEGORY_OPENABLE);
                        i.setType("application/json");
                        i.putExtra(Intent.EXTRA_TITLE, "masareefy-backup.json");
                        startActivityForResult(i, REQ_CREATE);
                    }
                });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 10);
        pick.setLayoutParams(lp);
        drive.addView(pick);

        TextView auto = Ui.smallButton(this, prefs.autoBackup() ? "✓ النسخة التلقائية شغالة" : "شغّل النسخة التلقائية",
                prefs.autoBackup() ? Ui.income : Ui.accent);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        alp.topMargin = Ui.dp(this, 10);
        auto.setLayoutParams(alp);
        auto.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.setAutoBackup(!prefs.autoBackup());
                render();
            }
        });
        drive.addView(auto);

        TextView now = Ui.button(this, "اعمل نسخة دلوقتي", true, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean ok = Backup.autoBackupNow(BackupActivity.this);
                toast(ok ? "اتعملت النسخة" : "فشلت النسخة، شوف الرسالة فوق");
                render();
            }
        });
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = Ui.dp(this, 10);
        now.setLayoutParams(nlp);
        drive.addView(now);
        content.addView(drive);

        LinearLayout files = Ui.card(this);
        files.addView(Ui.t(this, "تصدير واستعادة", 13.5f, Ui.text, true));
        files.addView(Dialogs.settingRow(this, "صدّر نسخة JSON (كل حاجة)", "›", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                shareJson();
            }
        }));
        files.addView(Ui.line(this));
        files.addView(Dialogs.settingRow(this, "استعادة من ملف", "›", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("*/*");
                startActivityForResult(i, REQ_OPEN);
            }
        }));
        content.addView(files);

        LinearLayout note = Ui.card(this);
        note.addView(Ui.t(this, "نسخة محلية بتتعمل لوحدها", 13f, Ui.text, true));
        note.addView(Ui.t(this, "التطبيق بيحتفظ بنسخة على الجهاز قبل أي استعادة، وآخر 10 نسخ يومية.",
                12f, Ui.muted, false));
        content.addView(note);
    }

    private void shareJson() {
        try {
            String json = Backup.toJson(this);
            File dir = new File(getCacheDir(), "share");
            if (!dir.exists()) dir.mkdirs();
            File f = new File(dir, "masareefy-backup.json");
            java.io.FileOutputStream fos = new java.io.FileOutputStream(f);
            fos.write(json.getBytes("UTF-8"));
            fos.close();
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("application/json");
            i.putExtra(Intent.EXTRA_STREAM, FileProviderLite.uriFor(this, f));
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, "ابعت النسخة"));
        } catch (Throwable t) {
            toast("مش قادر يصدّر: " + t.getMessage());
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();

        if (requestCode == REQ_CREATE) {
            try {
                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            } catch (Throwable ignored) {
            }
            prefs.setBackupUri(uri.toString());
            boolean ok = Backup.autoBackupNow(this);
            toast(ok ? "الملف اتظبط واتكتبت أول نسخة" : "الملف اتظبط بس الكتابة فشلت");
            render();
        } else if (requestCode == REQ_OPEN) {
            try {
                final String json = Backup.readUri(this, uri);
                Dialogs.confirm(this, "استعادة من نسخة؟",
                        "ده هيستبدل كل البيانات الحالية باللي في الملف. في نسخة محلية هتتعمل الأول.",
                        "استعيد", new Runnable() {
                            @Override
                            public void run() {
                                doRestore(json);
                            }
                        });
            } catch (Throwable t) {
                toast("مش قادر يقرا الملف: " + t.getMessage());
            }
        }
    }

    private void doRestore(String json) {
        try {
            Backup.localCopy(this, Backup.toJson(this));
        } catch (Throwable ignored) {
        }
        try {
            Backup.Stats st = Backup.restore(this, json);
            StringBuilder msg = new StringBuilder("اترجعت: " + st.entries + " حركة و" + st.categories + " تصنيف");
            if (st.unknownKeys > 0) msg.append(" · اتجاهل ").append(st.unknownKeys).append(" مفتاح مش معروف");
            if (st.repairedRefs > 0) msg.append(" · ").append(st.repairedRefs).append(" ربط اتصحح");
            toast(msg.toString());
            dataChanged();
            render();
        } catch (Throwable t) {
            toast("الاستعادة فشلت: " + t.getMessage());
        }
    }
}
