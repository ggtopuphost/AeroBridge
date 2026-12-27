package com.aerobridge.client;

import com.aerobridge.core.*;
import com.aerobridge.engine.BridgeEngine;
import com.aerobridge.ui.AeroBridgeScreen;
import net.minecraft.client.Minecraft;

public final class BridgeController {
    public final ConfigManager config;
    public final KeybindManager keys;
    public final BridgeEngine engine = new BridgeEngine();
    public final Activation activation = new Activation();
    private BridgeMode running;

    BridgeController(ConfigManager config, KeybindManager keys) {
        this.config = config;
        this.keys = keys;
    }

    public void halt(Minecraft mc, String reason) {
        activation.stop();
        running = null;
        engine.stop(mc, reason);
    }

    void tick(Minecraft mc) {
        boolean stop = false;
        while (keys.emergency.consumeClick()) stop = true;
        boolean open = false;
        while (keys.gui.consumeClick()) open = true;
        if (stop || keys.emergency.isDown()) {
            for (var b : keys.modes) while (b.mapping().consumeClick()) { }
            halt(mc, "Emergency stop");
        } else if (mc.player != null && mc.gui.screen() == null) {
            Settings s = config.get();
            for (var b : keys.modes) {
                boolean clicked = false;
                while (b.mapping().consumeClick()) clicked = true;
                activation.update(b.key(), clicked, b.mapping().isDown(), s.mode(b.key().mode()).activation);
            }
        }
        if (open && mc.gui.screen() == null) {
            halt(mc, "Menu opened");
            mc.gui.setScreen(new AeroBridgeScreen(this));
            return;
        }
        BridgeMode wanted = activation.active();
        if (wanted != running) {
            if (running != null) engine.stop(mc, "Stopped");
            running = null;
            if (wanted != null) {
                String why = engine.start(mc, config.get(), wanted);
                if (why == null) running = wanted;
                else { activation.stop(); engine.state = why; }
            }
        }
        engine.tick(mc, config.get());
        if (running != null && !engine.running()) { activation.stop(); running = null; }
    }
}
