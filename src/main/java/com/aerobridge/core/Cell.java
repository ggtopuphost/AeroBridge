package com.aerobridge.core;

public record Cell(int x, int y, int z) {
    public Cell add(int dx, int dy, int dz) { return new Cell(x + dx, y + dy, z + dz); }
    public boolean faceAdjacent(Cell o) {
        return Math.abs(x - o.x) + Math.abs(y - o.y) + Math.abs(z - o.z) == 1;
    }
}
