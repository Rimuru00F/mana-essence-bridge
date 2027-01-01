package com.frostfirebloom.manaessencebridge;

import java.time.LocalDate;

public final class SnowGlobeRules {
    static final int FREEZE_PERCENT = 15;
    static final int GIFT_PERCENT = 20;

    enum Rescue {
        NORMAL(500_000, 30), CHRISTMAS(250_000, 10);

        final int mana;
        final int minutes;

        Rescue(int mana, int minutes) {
            this.mana = mana;
            this.minutes = minutes;
        }
    }

    private SnowGlobeRules() {}

    public static boolean isChristmas() {
        return season(LocalDate.now()) != 0;
    }

    // January belongs to the preceding December's celebration.
    static int season(LocalDate date) {
        int day = date.getDayOfMonth();
        if (date.getMonthValue() == 12 && (day == 24 || day == 25)) {
            return date.getYear();
        }
        return date.getMonthValue() == 1 && day == 7 ? date.getYear() - 1 : 0;
    }

    static Rescue rescue(LocalDate date) {
        return season(date) == 0 ? Rescue.NORMAL : Rescue.CHRISTMAS;
    }

    static boolean canRollGift(long time, long lastDay) {
        return time >= 0 && time % 24_000 < 1_000 && time / 24_000 > lastDay;
    }
}
