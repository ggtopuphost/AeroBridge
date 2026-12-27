package com.aerobridge.core;

public enum Speed {
    SLOW(8), MEDIUM(5), FAST(3), ULTRA(2), CUSTOM(4);

    /** Hard floor: never more than one placement every 2 ticks. */
    public static final int MIN_TICKS = 2;
    public final int ticks;
    Speed(int ticks) { this.ticks = ticks; }

    public static int delayTicks(Settings.Mode m) {
        int base = m.speed == CUSTOM ? m.customTicks : m.speed.ticks;
        int fromMs = (m.delayMs + 49) / 50;
        return Math.max(MIN_TICKS, Math.max(base, fromMs));
    }
}
