package com.aerobridge.core;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Everything that is persisted. Key bindings are saved by Minecraft itself in options.txt. */
public final class Settings {
    public static final class Mode {
        public boolean enabled = true;
        public ActivationMode activation = ActivationMode.TOGGLE;
        public Speed speed = Speed.MEDIUM;
        public int customTicks = 4;
        public int delayMs = 0;
        public int segment = 2;
        public int width = 1;
        public boolean mirror = false;
        /** Degrees added to the facing direction at activation: 0, 90, 180 or 270. */
        public int direction = 0;
        public boolean sneakOnlyAtEdge = false;
        public String pattern = "FFR";
    }

    public EnumMap<BridgeMode, Mode> modes = new EnumMap<>(BridgeMode.class);
    public BridgeMode selected = BridgeMode.STRAIGHT;
    public boolean autoSelectBlock = true;
    public int reserveBlocks = 0;
    public int maxLength = 64;
    public int turnDegreesPerTick = 45;
    public int confirmTicks = 4;
    public boolean voidProtection = true;
    public boolean hud = true;
    public int hudX = 5, hudY = 5, hudScalePercent = 100, hudOpacity = 50, hudColor = 0xFFFFFF;
    public List<String> allowedServers = new ArrayList<>();
    public Map<String, Map<BridgeMode, Mode>> profiles = new LinkedHashMap<>();

    public Settings() { validate(); }

    public Mode mode(BridgeMode m) { return modes.get(m); }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }

    /** Repairs missing or out-of-range values, e.g. after hand-editing the JSON. */
    public Settings validate() {
        if (modes == null) modes = new EnumMap<>(BridgeMode.class);
        for (BridgeMode b : BridgeMode.values()) {
            Mode m = modes.get(b);
            if (m == null) {
                m = new Mode();
                if (b == BridgeMode.NINJA) m.sneakOnlyAtEdge = true;
                modes.put(b, m);
            }
            if (m.activation == null) m.activation = ActivationMode.TOGGLE;
            if (m.speed == null) m.speed = Speed.MEDIUM;
            m.customTicks = clamp(m.customTicks, Speed.MIN_TICKS, 40);
            m.delayMs = clamp(m.delayMs, 0, 5000);
            m.segment = clamp(m.segment, 1, 16);
            m.width = clamp(m.width, 1, 8);
            m.direction = Math.floorMod(m.direction / 90 * 90, 360);
            if (!PathPlanner.valid(m.pattern)) m.pattern = "FFR";
        }
        if (selected == null) selected = BridgeMode.STRAIGHT;
        reserveBlocks = clamp(reserveBlocks, 0, 64);
        maxLength = clamp(maxLength, 1, 256);
        turnDegreesPerTick = clamp(turnDegreesPerTick, 10, 180);
        confirmTicks = clamp(confirmTicks, 1, 40);
        hudX = clamp(hudX, 0, 4000);
        hudY = clamp(hudY, 0, 4000);
        hudScalePercent = clamp(hudScalePercent, 50, 200);
        hudOpacity = clamp(hudOpacity, 0, 100);
        hudColor &= 0xFFFFFF;
        if (allowedServers == null) allowedServers = new ArrayList<>();
        if (profiles == null) profiles = new LinkedHashMap<>();
        return this;
    }
}
