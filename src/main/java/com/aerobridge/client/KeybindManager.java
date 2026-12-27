package com.aerobridge.client;

import com.aerobridge.core.Activation;
import com.aerobridge.core.BridgeMode;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class KeybindManager {
    public record Bound(Activation.Key key, KeyMapping mapping) {}

    public final List<Bound> modes = new ArrayList<>();
    public final KeyMapping gui, emergency;
    private final KeyMapping.Category category =
        KeyMapping.Category.register(Identifier.fromNamespaceAndPath("aerobridge", "main"));

    public KeybindManager() {
        mode("straight", BridgeMode.STRAIGHT, false, GLFW.GLFW_KEY_G);
        mode("straight_hold", BridgeMode.STRAIGHT, true, GLFW.GLFW_KEY_H);
        mode("zigzag", BridgeMode.ZIGZAG, false, GLFW.GLFW_KEY_J);
        mode("diagonal", BridgeMode.DIAGONAL, false, GLFW.GLFW_KEY_K);
        mode("stair", BridgeMode.STAIR, false, GLFW.GLFW_KEY_L);
        mode("up", BridgeMode.UP, false, GLFW.GLFW_KEY_U);
        mode("down", BridgeMode.DOWN, false, GLFW.GLFW_KEY_I);
        mode("ninja", BridgeMode.NINJA, false, GLFW.GLFW_KEY_O);
        mode("custom", BridgeMode.CUSTOM, false, GLFW.GLFW_KEY_P);
        mode("left", BridgeMode.LEFT, false, GLFW.GLFW_KEY_UNKNOWN);
        mode("right", BridgeMode.RIGHT, false, GLFW.GLFW_KEY_UNKNOWN);
        gui = register("gui", GLFW.GLFW_KEY_M);
        emergency = register("stop", GLFW.GLFW_KEY_BACKSLASH);
    }

    private KeyMapping register(String id, int code) {
        return KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.aerobridge." + id, InputConstants.Type.KEYSYM, code, category));
    }

    private void mode(String id, BridgeMode m, boolean hold, int code) {
        modes.add(new Bound(new Activation.Key(id, m, hold), register(id, code)));
    }

    public List<KeyMapping> all() {
        List<KeyMapping> out = new ArrayList<>();
        modes.forEach(b -> out.add(b.mapping()));
        out.add(gui);
        out.add(emergency);
        return out;
    }
}
