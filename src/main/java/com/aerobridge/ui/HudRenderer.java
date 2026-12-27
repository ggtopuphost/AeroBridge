package com.aerobridge.ui;

import com.aerobridge.client.BridgeController;
import com.aerobridge.core.Speed;
import com.aerobridge.engine.InventoryEngine;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class HudRenderer {
    private final BridgeController c;

    public HudRenderer(BridgeController c) { this.c = c; }

    public void render(GuiGraphicsExtractor g, DeltaTracker delta) {
        var mc = Minecraft.getInstance();
        var s = c.config.get();
        if (!s.hud || mc.player == null || mc.level == null) return;
        var active = c.activation.active();
        var shown = active != null ? active : s.selected;
        var cfg = s.mode(shown);
        var held = mc.player.getMainHandItem();
        String[] lines = {
            "AeroBridge: " + shown.label,
            "Status: " + (c.engine.running() ? "ON" : "OFF"),
            "Speed: " + cfg.speed + " (" + Speed.delayTicks(cfg) + " ticks)",
            "Block: " + (InventoryEngine.usable(mc, held) ? held.getHoverName().getString() : "none"),
            "Remaining: " + InventoryEngine.remaining(mc),
            "Activation: " + (active != null ? c.activation.type() : cfg.activation),
            "State: " + c.engine.state
        };
        int w = 0;
        for (String line : lines) w = Math.max(w, mc.font.width(line));
        g.pose().pushMatrix();
        g.pose().translate(s.hudX, s.hudY);
        g.pose().scale(s.hudScalePercent / 100f);
        g.fill(0, 0, w + 8, lines.length * 10 + 6, (s.hudOpacity * 255 / 100) << 24);
        for (int i = 0; i < lines.length; i++) g.text(mc.font, lines[i], 4, 4 + i * 10, 0xFF000000 | s.hudColor);
        g.pose().popMatrix();
    }
}
