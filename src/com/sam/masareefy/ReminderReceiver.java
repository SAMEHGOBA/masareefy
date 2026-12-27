package com.sam.masareefy;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** بيشتغل كل يوم في الوقت اللي المستخدم اختاره: بيضيف المستحق، ويفكّره، ويشوف الميزانية. */
public class ReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            Repo repo = new Repo(context);
            long now = System.currentTimeMillis();
            repo.postDue(now);

            int firstDay = Prefs.get(context).firstDay();
            long ps = DateUtil.periodStart(now, firstDay);
            long pe = DateUtil.periodEnd(ps);

            long todaySpent = repo.expenseTotal(DateUtil.startOfDay(now), DateUtil.startOfDay(now) + 86400000L);
            long monthSpent = repo.expenseTotal(ps, pe);
            long budget = repo.budgetFor(DateUtil.periodKey(ps));

            StringBuilder body = new StringBuilder();
            if (todaySpent == 0) {
                body.append("لسه مسجلتش حاجة النهاردة. خد دقيقة وسجّل مصاريفك.");
            } else {
                body.append("صرفت النهاردة ").append(Money.fmt(todaySpent)).append(".");
            }
            if (budget > 0) {
                long left = budget - monthSpent;
                body.append(" فاضل من ميزانية الشهر ").append(Money.fmt(left)).append(".");
            }
            java.util.List<Object[]> up = repo.upcoming(2);
            if (!up.isEmpty()) {
                Object[] first = up.get(0);
                String name = first[0] instanceof Models.Recurring
                        ? ((Models.Recurring) first[0]).name : ((Models.Installment) first[0]).name;
                int inDays = (Integer) first[2];
                body.append(" ومستحق ").append(name)
                        .append(inDays <= 0 ? " النهاردة." : " بعد " + inDays + " يوم.");
            }
            Notifier.showReminder(context, "مصاريفي - تذكير اليوم", body.toString());

            if (budget > 0 && Prefs.get(context).budgetAlerts()) {
                int pct = (int) (monthSpent * 100 / budget);
                int[] marks = {100, 90, 75};
                for (int m : marks) {
                    if (pct >= m) {
                        String key = "alerted_" + DateUtil.periodKey(ps) + "_" + m;
                        if (repo.meta(key) == null) {
                            repo.setMeta(key, "1");
                            Notifier.showBudget(context,
                                    m >= 100 ? "خلصت ميزانية الشهر" : "قربت من سقف الميزانية",
                                    m >= 100
                                            ? "صرفت " + Money.fmt(monthSpent) + " من " + Money.fmt(budget) + ". أي صرف جديد بقى فوق الميزانية."
                                            : "صرفت " + pct + "% من ميزانية الشهر. فاضلك " + Money.fmt(budget - monthSpent) + ".");
                        }
                        break;
                    }
                }
            }
        } catch (Throwable t) {
            try {
                CrashLog.write(context, t);
            } catch (Throwable ignored) {
            }
        }
        Notifier.scheduleDaily(context);
    }
}
