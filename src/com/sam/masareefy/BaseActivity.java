package com.sam.masareefy;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.res.Configuration;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;

import java.security.MessageDigest;

public abstract class BaseActivity extends Activity {

    protected Repo repo;
    protected Prefs prefs;
    private static boolean sessionUnlocked = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        prefs = Prefs.get(this);
        repo = new Repo(this);
        Ui.applyTheme(this, resolveDark());
        super.onCreate(savedInstanceState);
        paintWindow();
    }

    protected boolean resolveDark() {
        int t = prefs.theme();
        if (t == Prefs.THEME_DARK) return true;
        if (t == Prefs.THEME_LIGHT) return false;
        int mode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES;
    }

    protected void paintWindow() {
        Window w = getWindow();
        w.setBackgroundDrawable(new ColorDrawable(Ui.bg));
        if (Build.VERSION.SDK_INT >= 21) {
            w.setStatusBarColor(Ui.bg);
            w.setNavigationBarColor(Ui.card);
        }
        View decor = w.getDecorView();
        int flags = decor.getSystemUiVisibility();
        if (Ui.dark) {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        } else {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        }
        decor.setSystemUiVisibility(flags);
        decor.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    }

    protected void setRtl() {
        View root = findViewById(R.id.root);
        if (root != null) root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (prefs.pinHash() != null && !sessionUnlocked) {
            askPin();
        }
    }

    private void askPin() {
        LinearLayout box = Ui.v(this);
        box.setPadding(Ui.dp(this, 20), Ui.dp(this, 10), Ui.dp(this, 20), 0);
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setHint("الرقم السري");
        box.addView(input);

        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("مصاريفي مقفول");
        b.setView(box);
        b.setCancelable(false);
        b.setPositiveButton("فتح", null);
        b.setNegativeButton("خروج", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface d, int w) {
                finish();
            }
        });
        final AlertDialog d = b.create();
        d.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface dialog) {
                d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String h = sha256(input.getText().toString());
                        if (h != null && h.equals(prefs.pinHash())) {
                            sessionUnlocked = true;
                            d.dismiss();
                        } else {
                            input.setError("الرقم غلط");
                        }
                    }
                });
            }
        });
        d.show();
    }

    public static void lockNow() {
        sessionUnlocked = false;
    }

    public static String sha256(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(s.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte x : d) sb.append(String.format("%02x", x));
            return sb.toString();
        } catch (Throwable t) {
            return null;
        }
    }

    /** أي تغيير في البيانات: ترحيل المستحق + نسخة احتياطية مؤجلة. */
    protected void dataChanged() {
        try {
            repo.postDue(System.currentTimeMillis());
        } catch (Throwable ignored) {
        }
        Backup.scheduleAuto(this);
    }

    protected void toast(String s) {
        Ui.toast(this, s);
    }
}
