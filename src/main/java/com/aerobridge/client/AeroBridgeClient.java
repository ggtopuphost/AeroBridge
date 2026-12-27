package com.aerobridge.client;

import com.aerobridge.AeroBridge;
import com.aerobridge.core.ConfigManager;
import com.aerobridge.ui.HudRenderer;
import java.io.IOException;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

public final class AeroBridgeClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        var config = new ConfigManager(FabricLoader.getInstance().getConfigDir().resolve("aerobridge.json"));
        try {
            config.load();
        } catch (IOException e) {
            AeroBridge.LOGGER.error("Could not load config, using defaults", e);
        }
        var controller = new BridgeController(config, new KeybindManager());
        ClientTickEvents.END_CLIENT_TICK.register(controller::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) ->
            mc.execute(() -> controller.halt(mc, "Disconnected")));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("aerobridge", "hud"),
            new HudRenderer(controller)::render);
    }
}
