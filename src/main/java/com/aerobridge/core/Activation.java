package com.aerobridge.core;

/** Pure toggle / hold / combined state machine. At most one mode is ever active. */
public final class Activation {
    public static final int LONG_PRESS_TICKS = 6;

    /** One physical binding. id must be unique; forceHold is for the dedicated hold key. */
    public record Key(String id, BridgeMode mode, boolean forceHold) {}

    private Key owner;
    private ActivationMode type;
    private int heldTicks;
    private boolean latched;

    public BridgeMode active() { return owner == null ? null : owner.mode(); }
    public ActivationMode type() { return type; }

    public void stop() { owner = null; type = null; latched = false; heldTicks = 0; }

    /** Call once per tick for every binding. clicked = a new press since last tick. */
    public void update(Key key, boolean clicked, boolean down, ActivationMode configured) {
        ActivationMode mode = key.forceHold() ? ActivationMode.HOLD : configured;
        if (clicked) {
            if (owner != null && owner.mode() == key.mode() && latched) { stop(); return; }
            owner = key;
            type = mode;
            heldTicks = 0;
            latched = mode == ActivationMode.TOGGLE;
        }
        if (owner == null || !owner.id().equals(key.id()) || latched) return;
        if (down) { heldTicks++; return; }
        if (type == ActivationMode.COMBINED && heldTicks < LONG_PRESS_TICKS) latched = true;
        else stop();
    }
}
