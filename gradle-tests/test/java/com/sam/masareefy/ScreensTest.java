package com.sam.masareefy;

import android.app.Activity;
import android.graphics.Paint;
import android.graphics.Typeface;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ScreensTest {

    private void launch(Class<? extends Activity> k) {
        ActivityController<? extends Activity> c = Robolectric.buildActivity(k);
        Activity a = c.setup().get();
        assertNotNull("شاشة فاضية: " + k.getSimpleName(), a.findViewById(android.R.id.content));
        c.pause().stop().destroy();
    }

    @Test
    public void allScreensOpen() {
        launch(MainActivity.class);
        launch(AddEntryActivity.class);
        launch(CategoriesActivity.class);
        launch(BudgetActivity.class);
        launch(RecurringActivity.class);
        launch(InstallmentsActivity.class);
        launch(ReportsActivity.class);
        launch(SearchActivity.class);
        launch(AccountsActivity.class);
        launch(BackupActivity.class);
        launch(SettingsActivity.class);
        launch(AboutActivity.class);
    }

    @Test
    public void attachedFontIsActuallyUsed() {
        Robolectric.buildActivity(MainActivity.class).setup().get();
        assertTrue("خط الواجهة ما اتحمّلش من الـassets (رجع لخط النظام)", Ui.fontsLoadedFromAssets);
        assertTrue("خط العريض ما اتحمّلش من الـassets", Ui.boldLoadedFromAssets);
    }

    @Test
    public void firstRunHasData() {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Repo repo = new Repo(a);
        assertTrue("التصنيفات الافتراضية", repo.categories(Models.TYPE_EXPENSE, false).size() >= 12);
        assertTrue("الحسابات الافتراضية", repo.accounts(false).size() >= 1);
    }

    @Test
    public void addEntryAndTotals() {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Repo repo = new Repo(a);
        long now = System.currentTimeMillis();
        long cat = repo.categories(Models.TYPE_EXPENSE, false).get(0).id;
        long acc = repo.accounts(false).get(0).id;
        Models.Entry e = new Models.Entry();
        e.type = Models.TYPE_EXPENSE; e.amount = 2550; e.categoryId = cat; e.accountId = acc; e.ts = now; e.note = "اختبار";
        assertTrue(repo.addEntry(e) > 0);
        long ps = DateUtil.periodStart(now, Prefs.get(a).firstDay());
        assertTrue(repo.expenseTotal(ps, DateUtil.periodEnd(ps)) >= 2550);
        assertTrue(repo.categorySpend(cat, ps, DateUtil.periodEnd(ps)) >= 2550);
    }

    @Test
    public void backupRoundTrip() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Repo repo = new Repo(a);
        long now = System.currentTimeMillis();
        long cat = repo.categories(Models.TYPE_EXPENSE, false).get(0).id;
        long acc = repo.accounts(false).get(0).id;
        for (int i = 0; i < 3; i++) {
            Models.Entry e = new Models.Entry();
            e.type = Models.TYPE_EXPENSE; e.amount = 1000 + i; e.categoryId = cat; e.accountId = acc;
            e.ts = now - i * 3600000L; e.note = "حركة " + i;
            repo.addEntry(e);
        }
        long ps = DateUtil.periodStart(now, Prefs.get(a).firstDay());
        long before = repo.expenseTotal(ps, DateUtil.periodEnd(ps));
        String json = Backup.toJson(a);
        repo.deleteEntry(repo.recent(1).get(0).id);
        Backup.Stats st = Backup.restore(a, json);
        assertTrue(st.entries >= 3);
        assertTrue("المجموع زي ما كان", before == repo.expenseTotal(ps, DateUtil.periodEnd(ps)));
    }

    @Test
    public void rolloverAddsLastMonthLeftover() {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Repo repo = new Repo(a);
        Prefs p = Prefs.get(a);
        p.setBudgetRolloverEnabled(true);
        int fd = p.firstDay();
        long ps = DateUtil.periodStart(System.currentTimeMillis(), fd);
        long prev = DateUtil.addMonths(ps, -1);
        repo.setBudgetFor(DateUtil.periodKey(prev), 100000);
        long cat = repo.categories(Models.TYPE_EXPENSE, false).get(0).id;
        long acc = repo.accounts(false).get(0).id;
        Models.Entry e = new Models.Entry();
        e.type = Models.TYPE_EXPENSE; e.amount = 40000; e.categoryId = cat; e.accountId = acc;
        e.ts = DateUtil.periodStart(prev, fd) + 3600000L;
        repo.addEntry(e);
        repo.setBudgetFor(DateUtil.periodKey(ps), 200000);
        assertTrue("المرحّل", repo.carryOver(ps) == 60000);
        assertTrue("الفعلية", repo.effectiveBudget(ps) == 260000);
        p.setBudgetRolloverEnabled(false);
        assertTrue("من غير ترحيل", repo.effectiveBudget(ps) == 200000);
    }

    @Test
    public void pdfReportIsProduced() throws Exception {
        Activity a = Robolectric.buildActivity(ReportsActivity.class).setup().get();
        long ps = DateUtil.periodStart(System.currentTimeMillis(), Prefs.get(a).firstDay());
        java.io.File f;
        try {
            f = PdfReport.build(a, ps);
        } catch (IllegalStateException e) {
            // Robolectric مبيعملش PdfDocument حقيقي، فالتوليد نفسه لازم يتجرب على جهاز
            org.junit.Assume.assumeTrue("PdfDocument مش مدعوم في Robolectric: " + e.getMessage(), false);
            return;
        }
        assertTrue("ملف التقرير مش موجود", f.exists());
        assertTrue("التقرير فاضي", f.length() > 1000);
    }

    @Test
    public void recurringGetsPostedOncePerPeriod() {
        Activity a = Robolectric.buildActivity(RecurringActivity.class).setup().get();
        Repo repo = new Repo(a);
        long cat = repo.categories(Models.TYPE_EXPENSE, false).get(0).id;
        long acc = repo.accounts(false).get(0).id;
        Models.Recurring r = new Models.Recurring();
        r.name = "إيجار"; r.amount = 300000; r.categoryId = cat; r.accountId = acc; r.day = 1; r.autoAdd = true; r.active = true;
        repo.addRecurring(r);

        long now = System.currentTimeMillis();
        int first = repo.postDue(now);
        assertTrue("اتضافت حركة مستحقة", first >= 1);
        int second = repo.postDue(now);
        assertTrue("اتضافت مرتين في نفس الشهر", second == 0);

        long ps = DateUtil.periodStart(now, Prefs.get(a).firstDay());
        assertTrue("مبلغ الالتزام في الشهر", repo.expenseTotal(ps, DateUtil.periodEnd(ps)) >= 300000);
    }
}
