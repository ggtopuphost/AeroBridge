package com.aerobridge.core;

import java.util.ArrayList;
import java.util.List;

/** Turns a move pattern into world cells. Index 0 is the existing block under the player. */
public final class PathPlanner {
    private final List<Cell> cells = new ArrayList<>();
    private final String pattern;
    private final int fx, fz;

    /** yaw uses Minecraft's convention: 0 = +Z, 90 = -X. It is snapped to a cardinal direction. */
    public PathPlanner(Cell origin, float yaw, String pattern) {
        if (!valid(pattern)) throw new IllegalArgumentException("Bad pattern: " + pattern);
        this.pattern = pattern;
        int q = Math.floorMod(Math.round(yaw / 90f), 4);
        this.fx = q == 1 ? -1 : q == 3 ? 1 : 0;
        this.fz = q == 0 ? 1 : q == 2 ? -1 : 0;
        cells.add(origin);
    }

    public static boolean valid(String p) {
        return p != null && !p.isEmpty() && p.length() <= 128 && p.matches("[FBLRUV]+")
            && p.matches(".*[FBLRV].*"); // pure "U" would tower inside the player
    }

    public Cell cell(int index) {
        while (cells.size() <= index) {
            Cell last = cells.get(cells.size() - 1);
            char c = pattern.charAt((cells.size() - 1) % pattern.length());
            cells.add(switch (c) {
                case 'F' -> last.add(fx, 0, fz);
                case 'B' -> last.add(-fx, 0, -fz);
                case 'R' -> last.add(-fz, 0, fx);
                case 'L' -> last.add(fz, 0, -fx);
                case 'U' -> last.add(0, 1, 0);
                default -> last.add(fx, -1, fz);
            });
        }
        return cells.get(index);
    }

    /** True when the next cell sits on top of this one, so the player cannot stand here. */
    public boolean covered(int index) { return cell(index + 1).equals(cell(index).add(0, 1, 0)); }
}
