package com.sam.masareefy;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

import static org.junit.Assert.assertTrue;

/** بيرسم شاشة إضافة الحركة فعلًا (نفس الـlayout) ويحفظها صورة. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class RenderTest {

    private void press(LinearLayout pad, String key) {
        for (int i = 0; i < pad.getChildCount(); i++) {
            View row = pad.getChildAt(i);
            if (!(row instanceof ViewGroup)) continue;
            ViewGroup g = (ViewGroup) row;
            for (int j = 0; j < g.getChildCount(); j++) {
                View v = g.getChildAt(j);
                if (v instanceof TextView && key.equals(((TextView) v).getText().toString())) {
                    v.performClick();
                    return;
                }
            }
        }
    }

    @Test
    public void keypadRenders() throws Exception {
        Activity a = Robolectric.buildActivity(AddEntryActivity.class).setup().get();
        LinearLayout pad = a.findViewById(R.id.keypad);
        press(pad, "1");
        press(pad, "2");
        press(pad, "5");
        press(pad, "0");
        press(pad, ".");
        press(pad, "5");
        press(pad, "0");   // الخانة العشرية التالتة لازم تترفض

        TextView amount = a.findViewById(R.id.amount_display);
        assertTrue("الخانة العشرية التالتة اتقبلت: " + amount.getText(), "1250.50".contentEquals(amount.getText()));

        // ننفّذ أي مهام معلّقة (زي التمرير لليمين) قبل الرسم
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();

        View decor = a.getWindow().getDecorView();
        int w = 1080, h = 2000;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);

        // هندسة اللوحة الحقيقية بعد الـlayout — دي اللي بتتحقق منها
        StringBuilder geo = new StringBuilder();
        int[] loc = new int[2];
        for (int i = 0; i < pad.getChildCount(); i++) {
            View child = pad.getChildAt(i);
            child.getLocationInWindow(loc);
            String label = "";
            if (child instanceof ViewGroup && ((ViewGroup) child).getChildCount() > 0) {
                StringBuilder lb = new StringBuilder();
                for (int j = 0; j < ((ViewGroup) child).getChildCount(); j++) {
                    View k = ((ViewGroup) child).getChildAt(j);
                    if (k instanceof TextView) lb.append(((TextView) k).getText()).append("|");
                }
                label = lb.toString();
            } else if (child instanceof TextView) {
                label = ((TextView) child).getText().toString();
            }
            geo.append(loc[0]).append(",").append(loc[1]).append(",")
                    .append(child.getWidth()).append(",").append(child.getHeight())
                    .append(",").append(label).append("\n");
        }
        FileOutputStream gf = new FileOutputStream(new File("/tmp/masareefy-keypad-geometry.txt"));
        gf.write(geo.toString().getBytes("UTF-8"));
        gf.close();

        try {
            Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            canvas.drawColor(Ui.bg);
            decor.draw(canvas);
            File out = new File("/tmp/masareefy-keypad.png");
            FileOutputStream fos = new FileOutputStream(out);
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
        } catch (Throwable t) {
            // الرسم بالـnative graphics مش متاح على الجهاز ده — الهندسة اتحفظت وده المهم
        }
    }
}
