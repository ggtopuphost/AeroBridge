package com.aerobridge.ui;

import com.aerobridge.AeroBridge;
import com.aerobridge.client.BridgeController;
import com.aerobridge.core.*;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.util.function.*;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public final class AeroBridgeScreen extends Screen {
    private enum Page { DASHBOARD, MODES, SPEED, KEYBINDS, INVENTORY, MOVEMENT, ROTATION, HUD, PROFILES, ABOUT }

    private final BridgeController c;
    private Page page = Page.DASHBOARD;
    private int row, scroll;
    private KeyMapping rebinding;

    public AeroBridgeScreen(BridgeController c) {
        super(Component.literal("AeroBridge"));
        this.c = c;
    }

    private Settings s() { return c.config.get(); }
    private Settings.Mode m() { return s().mode(s().selected); }

    private interface IoAction { void run() throws IOException; }

    private void io(IoAction action) {
        try { action.run(); } catch (IOException e) { AeroBridge.LOGGER.error("Config write failed", e); }
    }

    @Override
    protected void init() {
        row = 0;
        Page[] pages = Page.values();
        int tab = width / 5;
        for (int i = 0; i < pages.length; i++) {
            Page p = pages[i];
            Button b = addRenderableWidget(Button.builder(Component.literal(p.name()), x -> {
                page = p; scroll = 0; rebuildWidgets();
            }).bounds((i % 5) * tab + 1, 16 + (i / 5) * 18, tab - 2, 16).build());
            b.active = p != page;
        }
        switch (page) {
            case DASHBOARD -> {
                modePicker();
                toggle("Mode enabled", () -> m().enabled, v -> m().enabled = v);
                toggle("HUD", () -> s().hud, v -> s().hud = v);
                String ip = minecraft.getCurrentServer() == null ? null : minecraft.getCurrentServer().ip;
                if (ip != null && !minecraft.hasSingleplayerServer()) {
                    toggle("I have permission on " + ip, () -> s().allowedServers.contains(ip), v -> {
                        if (v) s().allowedServers.add(ip); else s().allowedServers.remove(ip);
                    });
                }
            }
            case MODES -> {
                modePicker();
                cycle("Activation", () -> m().activation.name(), () ->
                    m().activation = ActivationMode.values()[(m().activation.ordinal() + 1) % 3]);
                slider("Segment length", 1, 16, () -> m().segment, v -> m().segment = v);
                slider("Zigzag width", 1, 8, () -> m().width, v -> m().width = v);
                toggle("Mirror", () -> m().mirror, v -> m().mirror = v);
                text("Custom pattern (FBLRUV)", m().pattern, 128, v -> {
                    if (PathPlanner.valid(v.toUpperCase())) m().pattern = v.toUpperCase();
                });
            }
            case SPEED -> {
                modePicker();
                cycle("Preset", () -> m().speed.name(), () ->
                    m().speed = Speed.values()[(m().speed.ordinal() + 1) % Speed.values().length]);
                slider("Custom ticks", 2, 40, () -> m().customTicks, v -> m().customTicks = v);
                text("Minimum delay (ms)", "" + m().delayMs, 4, v -> {
                    if (v.matches("\\d{1,4}")) m().delayMs = Integer.parseInt(v);
                });
                slider("Confirm ticks", 1, 40, () -> s().confirmTicks, v -> s().confirmTicks = v);
            }
            case KEYBINDS -> {
                for (KeyMapping k : c.keys.all()) {
                    boolean clash = false;
                    for (KeyMapping o : minecraft.options.keyMappings) clash |= o != k && !k.isUnbound() && k.same(o);
                    String label = Component.translatable(k.getName()).getString() + ": "
                        + (rebinding == k ? "press a key..." : k.getTranslatedKeyMessage().getString())
                        + (clash ? "  (CONFLICT)" : "");
                    button(label, () -> rebinding = k);
                }
            }
            case INVENTORY -> {
                toggle("Auto-select block", () -> s().autoSelectBlock, v -> s().autoSelectBlock = v);
                slider("Blocks to keep in reserve", 0, 64, () -> s().reserveBlocks, v -> s().reserveBlocks = v);
            }
            case MOVEMENT -> {
                modePicker();
                cycle("Direction offset", () -> m().direction + " deg", () -> m().direction = (m().direction + 90) % 360);
                toggle("Sneak only at edge", () -> m().sneakOnlyAtEdge, v -> m().sneakOnlyAtEdge = v);
                toggle("Void protection", () -> s().voidProtection, v -> s().voidProtection = v);
                slider("Maximum length", 1, 256, () -> s().maxLength, v -> s().maxLength = v);
            }
            case ROTATION -> slider("Turn degrees per tick", 10, 180,
                () -> s().turnDegreesPerTick, v -> s().turnDegreesPerTick = v);
            case HUD -> {
                toggle("HUD", () -> s().hud, v -> s().hud = v);
                slider("X position", 0, width, () -> s().hudX, v -> s().hudX = v);
                slider("Y position", 0, height, () -> s().hudY, v -> s().hudY = v);
                slider("Scale %", 50, 200, () -> s().hudScalePercent, v -> s().hudScalePercent = v);
                slider("Background opacity %", 0, 100, () -> s().hudOpacity, v -> s().hudOpacity = v);
                text("Text colour (hex RRGGBB)", String.format("%06X", s().hudColor), 6, v -> {
                    if (v.matches("[0-9a-fA-F]{6}")) s().hudColor = Integer.parseInt(v, 16);
                });
            }
            case PROFILES -> {
                for (int i = 1; i <= 3; i++) {
                    String name = "Profile " + i;
                    button("Save " + name, () -> io(() -> c.config.saveProfile(name)));
                    if (s().profiles.containsKey(name)) button("Load " + name, () -> io(() -> c.config.loadProfile(name)));
                }
            }
            case ABOUT -> { }
        }
        addRenderableWidget(Button.builder(Component.literal("Save & close"), b -> onClose())
            .bounds(width / 2 - 154, height - 22, 150, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Reset all"), b -> {
            io(c.config::reset); rebuildWidgets();
        }).bounds(width / 2 + 4, height - 22, 150, 18).build());
    }

    /** y for the next row, or -1 when it is scrolled out of view. */
    private int nextRow() {
        int y = 56 + (row++ - scroll) * 20;
        return y < 56 || y > height - 44 ? -1 : y;
    }

    private void button(String label, Runnable action) {
        int y = nextRow();
        if (y < 0) return;
        addRenderableWidget(Button.builder(Component.literal(label), b -> { action.run(); rebuildWidgets(); })
            .bounds(width / 2 - 130, y, 260, 18).build());
    }

    private void cycle(String label, Supplier<String> value, Runnable next) { button(label + ": " + value.get(), next); }

    private void toggle(String label, BooleanSupplier get, Consumer<Boolean> set) {
        button(label + ": " + (get.getAsBoolean() ? "ON" : "OFF"), () -> set.accept(!get.getAsBoolean()));
    }

    private void modePicker() {
        cycle("Mode", () -> s().selected.label, () ->
            s().selected = BridgeMode.values()[(s().selected.ordinal() + 1) % BridgeMode.values().length]);
    }

    private void slider(String label, int min, int max, IntSupplier get, IntConsumer set) {
        int y = nextRow();
        if (y < 0) return;
        double start = Math.max(0, Math.min(1, (get.getAsInt() - min) / (double) Math.max(1, max - min)));
        var widget = new AbstractSliderButton(width / 2 - 130, y, 260, 18,
                Component.literal(label + ": " + get.getAsInt()), start) {
            @Override protected void updateMessage() { setMessage(Component.literal(label + ": " + get.getAsInt())); }
            @Override protected void applyValue() { set.accept(min + (int) Math.round(value * (max - min))); }
        };
        addRenderableWidget(widget);
    }

    private void text(String label, String initial, int max, Consumer<String> set) {
        int y = nextRow();
        if (y < 0) return;
        addRenderableWidget(Button.builder(Component.literal(label), b -> { })
            .bounds(width / 2 - 130, y, 160, 18).build()).active = false;
        var box = new EditBox(font, width / 2 + 34, y, 96, 18, Component.literal(label));
        box.setMaxLength(max);
        box.setValue(initial);
        box.setResponder(set);
        addRenderableWidget(box);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (rebinding == null) return super.keyPressed(event);
        rebinding.setKey(event.isEscape() ? InputConstants.UNKNOWN : InputConstants.getKey(event));
        KeyMapping.resetMapping();
        minecraft.options.save();
        rebinding = null;
        rebuildWidgets();
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        scroll = Math.max(0, Math.min(Math.max(0, row - 3), scroll - (int) Math.signum(dy)));
        rebuildWidgets();
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, "AeroBridge - " + c.engine.state, width / 2, 5, 0xFFFFFFFF);
        if (page == Page.ABOUT) {
            g.centeredText(font, "AeroBridge 1.0.0 - client-side bridging helper", width / 2, 70, 0xFFFFFFFF);
            g.centeredText(font, "Use only where the server rules allow automation.", width / 2, 84, 0xFFFFAA55);
        }
    }

    @Override
    public void onClose() {
        io(c.config::save);
        super.onClose();
    }
}
