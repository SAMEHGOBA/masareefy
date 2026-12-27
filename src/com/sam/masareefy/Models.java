package com.sam.masareefy;

/** كل الكيانات. المبالغ بالقرش (long) والتواريخ epoch millis. */
public final class Models {

    public static final int TYPE_EXPENSE = 0;
    public static final int TYPE_INCOME = 1;
    public static final int TYPE_TRANSFER_OUT = 2;
    public static final int TYPE_TRANSFER_IN = 3;

    public static final int ACC_CASH = 0;
    public static final int ACC_WALLET = 1;
    public static final int ACC_BANK = 2;
    public static final int ACC_CARD = 3;

    public static final class Category {
        public long id;
        public String name = "";
        public String icon = "•";
        public int color = 0xFF0E7C66;
        public int type = TYPE_EXPENSE;
        public long cap = 0;
        public boolean archived = false;
        public int sort = 0;

        public Category() {}

        public Category(long id, String name, String icon, int color, int type) {
            this.id = id;
            this.name = name;
            this.icon = icon;
            this.color = color;
            this.type = type;
        }
    }

    public static final class Account {
        public long id;
        public String name = "";
        public int kind = ACC_CASH;
        public long opening = 0;
        public boolean archived = false;

        public Account() {}

        public Account(long id, String name, int kind, long opening) {
            this.id = id;
            this.name = name;
            this.kind = kind;
            this.opening = opening;
        }
    }

    public static final class Entry {
        public long id;
        public int type = TYPE_EXPENSE;
        public long amount = 0;
        public long categoryId = 0;
        public long accountId = 0;
        public long ts = 0;
        public String note = "";
        public String photo = null;
        public long recurringId = 0;
        public long installmentId = 0;
        public long createdTs = 0;

        public Entry() {}
    }

    public static final class Recurring {
        public long id;
        public String name = "";
        public long amount = 0;
        public int type = TYPE_EXPENSE;
        public long categoryId = 0;
        public long accountId = 0;
        public int day = 1;
        public boolean autoAdd = true;
        public int remindDays = 1;
        public boolean active = true;
        public String lastPeriod = null;

        public Recurring() {}
    }

    public static final class Installment {
        public long id;
        public String name = "";
        public long total = 0;
        public long monthly = 0;
        public int paidMonths = 0;
        public int months = 1;
        public long categoryId = 0;
        public long accountId = 0;
        public int day = 1;
        public boolean active = true;
        public String startPeriod = null;

        public Installment() {}

        public long remaining() {
            long r = total - monthly * paidMonths;
            return r < 0 ? 0 : r;
        }
    }

    private Models() {}
}
