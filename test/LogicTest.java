import com.sam.masareefy.Money;
import com.sam.masareefy.DateUtil;
import java.util.Calendar;

public class LogicTest {
    static int pass = 0, fail = 0;
    static void eq(String what, Object a, Object b) {
        if (String.valueOf(a).equals(String.valueOf(b))) { pass++; }
        else { fail++; System.out.println("FAIL " + what + " => got " + a + " want " + b); }
    }
    public static void main(String[] a) {
        // ---- المبالغ
        eq("parse 12.5", Money.parse("12.5"), 1250L);
        eq("parse 12", Money.parse("12"), 1200L);
        eq("parse 1,234.56", Money.parse("1,234.56"), 123456L);
        eq("parse arabic digits", Money.parse("١٢٣"), 12300L);
        eq("parse .5", Money.parse("0.5"), 50L);
        eq("parse empty", Money.parse(""), -1L);
        eq("parse junk", Money.parse("abc"), -1L);
        eq("parse 1.2.3", Money.parse("1.2.3"), -1L);
        eq("plain", Money.plain(123456), "1,234.56");
        eq("plain neg", Money.plain(-500), "-5.00");
        eq("shortFmt", Money.shortFmt(120000), "1,200");
        eq("shortFmt cents", Money.shortFmt(120050), "1,200.50");
        eq("fmt currency", Money.fmt(10050), "100.50 ج.م");
        eq("keypad append", Money.keypadAppend("0","5"), "5");
        eq("keypad dot twice", Money.keypadAppend("1.","."), "1.");
        eq("keypad back", Money.keypadBack("12"), "1");

        // ---- الفترات
        long jan10 = DateUtil.at(2026, Calendar.JANUARY, 10, 12, 0);
        long ps25 = DateUtil.periodStart(jan10, 25);
        Calendar c = DateUtil.cal(ps25);
        eq("period start day", c.get(Calendar.DAY_OF_MONTH), 25);
        eq("period start month", c.get(Calendar.MONTH), Calendar.DECEMBER);
        eq("period start year", c.get(Calendar.YEAR), 2025);
        eq("period key", DateUtil.periodKey(ps25), "2025-12");
        eq("days in period", DateUtil.daysInPeriod(ps25), 31);
        eq("period end month", DateUtil.cal(DateUtil.periodEnd(ps25)).get(Calendar.MONTH), Calendar.JANUARY);

        long ps1 = DateUtil.periodStart(jan10, 1);
        eq("firstDay1 key", DateUtil.periodKey(ps1), "2026-01");
        eq("firstDay1 days", DateUtil.daysInPeriod(ps1), 31);

        // فبراير
        long feb15 = DateUtil.at(2026, Calendar.FEBRUARY, 15, 9, 0);
        eq("feb days", DateUtil.daysInPeriod(DateUtil.periodStart(feb15, 1)), 28);
        eq("leap feb 2028", DateUtil.daysInPeriod(DateUtil.periodStart(DateUtil.at(2028, Calendar.FEBRUARY, 3, 9, 0), 1)), 29);

        // أول يوم 31 (بيتقص لآخر الشهر)
        eq("clamp firstDay", DateUtil.clampFirstDay(31), 28);

        // addMonths عبر السنة
        long dec = DateUtil.at(2025, Calendar.DECEMBER, 15, 0, 0);
        eq("add month year", DateUtil.cal(DateUtil.addMonths(dec, 1)).get(Calendar.YEAR), 2026);
        eq("add month month", DateUtil.cal(DateUtil.addMonths(dec, 1)).get(Calendar.MONTH), Calendar.JANUARY);

        // أيام فاضلة
        long now = DateUtil.at(2026, Calendar.JANUARY, 30, 10, 0);
        eq("days left jan", DateUtil.daysLeftInPeriod(DateUtil.periodStart(now, 1), now), 2);

        // بداية اليوم
        eq("startOfDay", DateUtil.cal(DateUtil.startOfDay(now)).get(Calendar.HOUR_OF_DAY), 0);
        eq("dayKey", DateUtil.dayKey(now), "2026-01-30");
        eq("daysBetween", DateUtil.daysBetween(DateUtil.at(2026,0,1,0,0), DateUtil.at(2026,0,31,0,0)), 30);
        eq("periodLabel", DateUtil.periodLabel(DateUtil.periodStart(now, 1)), "يناير 2026");

        System.out.println("PASS=" + pass + " FAIL=" + fail);
        if (fail > 0) System.exit(1);
    }
}
