package com.aerobridge.core;

/** Each mode is a repeating list of moves: F B L R (flat), U (stack on top), V (forward and down). */
public enum BridgeMode {
    STRAIGHT("Straight"), DIAGONAL("Diagonal"), ZIGZAG("Zigzag"), UP("Up"), DOWN("Down"),
    STAIR("Stair"), LEFT("Left"), RIGHT("Right"), NINJA("Ninja"), CUSTOM("Custom");

    public final String label;
    BridgeMode(String label) { this.label = label; }

    public String pattern(Settings.Mode m) {
        return switch (this) {
            case STRAIGHT, NINJA -> "F";
            case DIAGONAL -> m.mirror ? "FL" : "FR";
            case ZIGZAG -> {
                String f = "F".repeat(m.segment), a = (m.mirror ? "L" : "R").repeat(m.width);
                String b = (m.mirror ? "R" : "L").repeat(m.width);
                yield f + a + f + b;
            }
            case UP -> "F".repeat(m.segment) + "U";
            case STAIR -> "FU";
            case DOWN -> "F".repeat(m.segment - 1) + "V";
            case LEFT -> "L";
            case RIGHT -> "R";
            case CUSTOM -> m.pattern;
        };
    }
}
