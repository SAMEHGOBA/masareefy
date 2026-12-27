package com.sam.masareefy;

import android.app.Activity;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** الاستعادة لازم تكون آمنة: ملف غريب أو مقطوع ميمسحش حاجة، والمفاتيح الغريبة تتعد. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class RestoreTest {

    private Repo seed(Activity a) {
        Repo repo = new Repo(a);
        long cat = repo.categories(Models.TYPE_EXPENSE, false).get(0).id;
        long acc = repo.accounts(false).get(0).id;
        Models.Entry e = new Models.Entry();
        e.type = Models.TYPE_EXPENSE;
        e.amount = 5000;
        e.categoryId = cat;
        e.accountId = acc;
        e.ts = System.currentTimeMillis();
        e.note = "قبل الاستعادة";
        repo.addEntry(e);
        return repo;
    }

    private long count(Repo repo) {
        return repo.recent(1000).size();
    }

    @Test
    public void foreignFileIsRefusedAndNothingIsLost() {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Repo repo = seed(a);
        long before = count(repo);
        try {
            Backup.restore(a, "{\"app\":\"another-app\",\"schema\":1,\"categories\":[],\"accounts\":[],\"entries\":[]}");
            fail("الملف الغريب اتقبل");
        } catch (Exception expected) {
        }
        assertEquals("البيانات اتغيرت بعد ملف مرفوض", before, count(repo));
    }

    @Test
    public void truncatedFileIsRefusedAndNothingIsLost() {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Repo repo = seed(a);
        long before = count(repo);
        try {
            Backup.restore(a, "{\"app\":\"masareefy\",\"schema\":1,\"categories\":[{\"id\":1,");
            fail("ملف مقطوع اتقبل");
        } catch (Exception expected) {
        }
        assertEquals(before, count(repo));
    }

    @Test
    public void emptyFileIsRefused() {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Repo repo = seed(a);
        long before = count(repo);
        try {
            Backup.restore(a, "{\"app\":\"masareefy\",\"schema\":1,\"categories\":[],\"accounts\":[],\"entries\":[]}");
            fail("ملف فاضي اتقبل");
        } catch (Exception expected) {
        }
        assertEquals(before, count(repo));
    }

    @Test
    public void unknownKeysAreCountedNotApplied() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Repo repo = seed(a);
        String json = Backup.toJson(a);
        // نضيف مفتاح غريب في الجذر وفي حركة
        String tampered = json.replaceFirst("\\{", "{\"evil\":\"x\",")
                .replaceFirst("\"entries\":\\[\\{", "\"entries\":[{\"evil2\":1,");
        Backup.Stats st = Backup.restore(a, tampered);
        assertTrue("المفاتيح الغريبة ما اتعدتش", st.unknownKeys >= 2);
        assertTrue("الحركات ما رجعتش", st.entries >= 1);
    }

    @Test
    public void danglingCategoryIsRepairedNotCrashing() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Repo repo = seed(a);
        String json = Backup.toJson(a);
        String tampered = json.replaceFirst("\"category_id\":\\d+", "\"category_id\":999999");
        Backup.Stats st = Backup.restore(a, tampered);
        assertTrue("الربط الغلط ما اتصححش", st.repairedRefs >= 1);
        boolean foundZero = false;
        for (Models.Entry e : repo.recent(100)) if (e.categoryId == 0) foundZero = true;
        assertTrue("الحركة ما اتربطتش بـبدون تصنيف", foundZero);
    }

    @Test
    public void roundTripKeepsTotals() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Repo repo = seed(a);
        long ps = DateUtil.periodStart(System.currentTimeMillis(), Prefs.get(a).firstDay());
        long before = repo.expenseTotal(ps, DateUtil.periodEnd(ps));
        String json = Backup.toJson(a);
        Backup.restore(a, json);
        assertEquals(before, repo.expenseTotal(ps, DateUtil.periodEnd(ps)));
    }

    @Test
    public void photosTravelInsideTheZip() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Repo repo = seed(a);
        // صورة فاتورة حقيقية على القرص
        byte[] fakeJpeg = new byte[]{(byte) 0xFF, (byte) 0xD8, 1, 2, 3, 4, 5, (byte) 0xFF, (byte) 0xD9};
        String name = Backup.savePhoto(a, new java.io.ByteArrayInputStream(fakeJpeg));
        Models.Entry e = repo.recent(1).get(0);
        e.photo = name;
        repo.updateEntry(e);

        byte[] zip = Backup.toZip(a);
        assertTrue("النسخة مش ZIP", zip.length > 2 && zip[0] == 'P' && zip[1] == 'K');

        // نمسح الصورة والبيانات، وبعدين نسترجع
        Backup.photoFile(a, name).delete();
        repo.deleteEntry(e.id);
        Backup.Stats st = Backup.restore(a, zip);
        assertTrue("الصورة ما رجعتش", st.photosIncluded >= 1);
        assertTrue("ملف الصورة مش موجود بعد الاستعادة", Backup.photoFile(a, name).exists());
        assertEquals(fakeJpeg.length, Backup.photoFile(a, name).length());
    }

    @Test
    public void jsonBackupSaysPhotosAreMissing() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Repo repo = seed(a);
        String name = Backup.savePhoto(a, new java.io.ByteArrayInputStream(new byte[]{1, 2, 3}));
        Models.Entry e = repo.recent(1).get(0);
        e.photo = name;
        repo.updateEntry(e);

        String json = Backup.toJson(a);          // JSON من غير صور
        Backup.photoFile(a, name).delete();      // الصورة مش موجودة على الجهاز
        Backup.Stats st = Backup.restore(a, json);
        assertTrue("النسخة من غير صور ما اتبلّغتش", st.photosMissing >= 1);
    }
}
