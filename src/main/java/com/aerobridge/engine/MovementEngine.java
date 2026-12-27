package com.aerobridge.engine;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Drives the vanilla movement keys, so normal physics and server checks apply. */
public final class MovementEngine {
    private boolean driving;

    public void drive(Minecraft mc, double targetX, double targetZ, boolean jump, boolean sneak) {
        var p = mc.player;
        var o = mc.options;
        double dx = targetX - p.getX(), dz = targetZ - p.getZ();
        double yaw = Math.toRadians(p.getYRot());
        double forward = -dx * Math.sin(yaw) + dz * Math.cos(yaw);
        double right = -dx * Math.cos(yaw) - dz * Math.sin(yaw);
        double dead = 0.12;
        o.keyUp.setDown(forward > dead);
        o.keyDown.setDown(forward < -dead);
        o.keyRight.setDown(right > dead);
        o.keyLeft.setDown(right < -dead);
        o.keyJump.setDown(jump);
        o.keyShift.setDown(sneak);
        driving = true;
    }

    /** Gives the keys back to whatever the user is physically holding. */
    public void release(Minecraft mc) {
        if (!driving) return;
        var o = mc.options;
        for (KeyMapping k : new KeyMapping[] {o.keyUp, o.keyDown, o.keyLeft, o.keyRight, o.keyJump, o.keyShift}) {
            k.setDown(false);
        }
        KeyMapping.setAll();
        driving = false;
    }

    /** After a stop near a drop, stay crouched until the user takes over. */
    public void holdSneak(Minecraft mc) { mc.options.keyShift.setDown(true); driving = true; }
}
