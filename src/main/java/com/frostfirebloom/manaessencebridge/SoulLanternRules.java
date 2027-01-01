package com.frostfirebloom.manaessencebridge;

import java.time.LocalDate;
import java.time.Month;

public final class SoulLanternRules {
    public static final int CAPACITY = 100;
    static final int RITUAL_MANA = 10_000_000;
    static final int STEP_TICKS = 100;
    static final int STEP_COOLDOWN = 1200;
    static final int GUARD_TICKS = 300;
    static final int GUARD_COOLDOWN = 900;

    private SoulLanternRules() {}

    private static final int[] OFFERINGS = {1, 4, 4, 1, 1};

    static int[] offerings() { return OFFERINGS.clone(); }

    static boolean complete(int[] counts) {
        for (int i = 0; i < OFFERINGS.length; i++) if (counts[i] < OFFERINGS[i]) return false;
        return true;
    }

    static boolean fullPool(int mana, int capacity) {
        return capacity >= RITUAL_MANA && mana >= capacity;
    }

    public static boolean halloween(LocalDate date) {
        return date.getMonth() == Month.OCTOBER && date.getDayOfMonth() == 31;
    }

    static boolean midnight(long time) {
        long tick = Math.floorMod(time, 24000L);
        return tick >= 17500 && tick <= 18500;
    }

    static boolean night(long time) {
        long tick = Math.floorMod(time, 24000L);
        return tick >= 13000 && tick < 23000;
    }

    static int harvest(int souls, boolean boss, boolean elite, boolean holiday) {
        int gain = boss ? 20 : elite ? 5 : 1;
        return Math.min(CAPACITY, souls + gain * (holiday ? 2 : 1));
    }

    static int price(boolean step, boolean holiday) {
        return (step ? 50000 : 25000) / (holiday ? 2 : 1);
    }
}
