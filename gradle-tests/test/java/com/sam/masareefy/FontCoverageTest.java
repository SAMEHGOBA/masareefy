package com.sam.masareefy;

import android.content.Context;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertTrue;

/** بيتأكد إن الخط اللي جوه التطبيق فيه كل الحروف اللي الواجهة بترسمها فعلًا. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class FontCoverageTest {

    private static Set<Integer> cmap(String asset) throws Exception {
        Context ctx = RuntimeEnvironment.getApplication();
        InputStream is = ctx.getAssets().open(asset);
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
        is.close();
        byte[] b = bos.toByteArray();

        int numTables = u16(b, 4);
        int cmapOff = -1;
        for (int i = 0; i < numTables; i++) {
            int rec = 12 + i * 16;
            if (u32(b, rec) == 0x636D6170L) cmapOff = (int) u32(b, rec + 8);
        }
        if (cmapOff < 0) throw new IllegalStateException("مفيش cmap في " + asset);

        int numSub = u16(b, cmapOff + 2);
        int best = -1;
        int bestScore = -1;
        for (int i = 0; i < numSub; i++) {
            int rec = cmapOff + 4 + i * 8;
            int plat = u16(b, rec);
            int enc = u16(b, rec + 2);
            int off = cmapOff + (int) u32(b, rec + 4);
            int fmt = u16(b, off);
            int score = (plat == 3 && enc == 10) ? 4 : (plat == 3 && enc == 1) ? 3 : (plat == 0) ? 2 : 0;
            if (fmt != 4 && fmt != 12) score = 0;
            if (score > 0 && score > bestScore) {
                bestScore = score;
                best = off;
            }
        }
        if (best < 0) throw new IllegalStateException("مفيش جدول يونيكود في " + asset);

        Set<Integer> out = new HashSet<>();
        int format = u16(b, best);
        if (format == 4) {
            int segX2 = u16(b, best + 6);
            int segs = segX2 / 2;
            int endBase = best + 14;
            int startBase = endBase + segX2 + 2;
            int deltaBase = startBase + segX2;
            int rangeBase = deltaBase + segX2;
            for (int s = 0; s < segs; s++) {
                int end = u16(b, endBase + s * 2);
                int start = u16(b, startBase + s * 2);
                int delta = (short) u16(b, deltaBase + s * 2);
                int rangeOff = u16(b, rangeBase + s * 2);
                if (start == 0xFFFF || end == 0xFFFF) continue;
                for (int c = start; c <= end; c++) {
                    int g;
                    if (rangeOff == 0) {
                        g = (c + delta) & 0xFFFF;
                    } else {
                        int gi = rangeBase + s * 2 + rangeOff + (c - start) * 2;
                        if (gi + 1 >= b.length) continue;
                        g = u16(b, gi);
                        if (g != 0) g = (g + delta) & 0xFFFF;
                    }
                    if (g != 0) out.add(c);
                }
            }
        } else {
            long nGroups = u32(b, best + 12);
            for (int g = 0; g < nGroups; g++) {
                int rec = best + 16 + g * 12;
                long start = u32(b, rec);
                long end = u32(b, rec + 4);
                for (long c = start; c <= end && c < 0x10000; c++) out.add((int) c);
            }
        }
        return out;
    }

    private static int u16(byte[] b, int i) {
        return ((b[i] & 0xFF) << 8) | (b[i + 1] & 0xFF);
    }

    private static long u32(byte[] b, int i) {
        return ((long) (b[i] & 0xFF) << 24) | ((b[i + 1] & 0xFF) << 16) | ((b[i + 2] & 0xFF) << 8) | (b[i + 3] & 0xFF);
    }

    private void check(String asset, String text) throws Exception {
        Set<Integer> cov = cmap(asset);
        StringBuilder bad = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == ' ' || c == '\n') continue;
            if (!cov.contains((int) c)) bad.append(c).append("(U+").append(Integer.toHexString(c)).append(") ");
        }
        assertTrue(asset + " ناقصه: " + bad, bad.length() == 0);
    }

    @Test
    public void uiFontCoversEveryCharacterTheUiDraws() throws Exception {
        // كل الحروف والأرقام والرموز اللي بتظهر في الشاشات
        check("fonts/Almarai-Regular.ttf", "مصاريفي النهاردة الشهر التقارير الإعدادات آخر الحركات أكل وشرب مواصلات فواتير");
        check("fonts/Almarai-Regular.ttf", "0123456789.,%-+()·/ :ج.م PDF CSV");
        check("fonts/Almarai-Bold.ttf", "0123456789.,%-+()·/ :ج.م PDF CSV");
        check("fonts/Almarai-Bold.ttf", "مصاريفي ميزانية الشهر فاضل الدخل الأقساط الالتزامات");
    }

    @Test
    public void appAssetsContainTheFonts() throws Exception {
        Context ctx = RuntimeEnvironment.getApplication();
        String[] files = ctx.getAssets().list("fonts");
        StringBuilder sb = new StringBuilder();
        if (files != null) for (String f : files) sb.append(f).append(" ");
        assertTrue("مفيش خطوط في الـassets: " + sb, sb.toString().contains("Almarai-Regular.ttf") && sb.toString().contains("Almarai-Bold.ttf"));
    }
}
