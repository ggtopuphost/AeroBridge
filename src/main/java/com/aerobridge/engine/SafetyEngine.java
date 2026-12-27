package com.aerobridge.engine;

import com.aerobridge.core.Settings;
import net.minecraft.client.Minecraft;

public final class SafetyEngine {
    /** Returns null when automation is allowed, otherwise the reason it is not. */
    public static String blocker(Minecraft mc, Settings s) {
        var p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null) return "Not in a world";
        if (!p.isAlive()) return "Player died";
        if (mc.gui.screen() != null) return "Screen open";
        if (p.isSpectator() || p.getAbilities().flying || p.isFallFlying()) return "Flying or spectating";
        if (p.isPassenger() || p.isInWater() || p.isInLava() || p.onClimbable()) return "Riding, swimming or climbing";
        if (mc.options.toggleCrouch().get()) return "Set Sneak to 'Hold' in Controls";
        if (!mc.hasSingleplayerServer()) {
            var server = mc.getCurrentServer();
            if (server == null || !s.allowedServers.contains(server.ip)) return "Server not on your allowed list";
        }
        return null;
    }
}
