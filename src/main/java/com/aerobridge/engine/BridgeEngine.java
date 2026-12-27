package com.aerobridge.engine;

import com.aerobridge.core.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public final class BridgeEngine {
    private final MovementEngine movement = new MovementEngine();
    private PathPlanner path;
    private BridgeMode mode;
    private Object level;
    private int walk, cooldown, pendingTicks, pendingIndex, rejects, idle;
    private boolean guardEdge;
    public String state = "Idle";

    public boolean running() { return path != null; }

    /** Returns null on success, otherwise why it could not start. */
    public String start(Minecraft mc, Settings s, BridgeMode m) {
        String why = SafetyEngine.blocker(mc, s);
        if (why == null && !s.mode(m).enabled) why = m.label + " is disabled";
        if (why == null && !mc.player.onGround()) why = "Stand on a block first";
        if (why == null && !InventoryEngine.select(mc, s)) why = "No suitable blocks in hotbar";
        if (why != null) return why;
        var p = mc.player;
        BlockPos under = BlockPos.containing(p.getX(), p.getY() - 0.2, p.getZ());
        if (mc.level.getBlockState(under).canBeReplaced()) return "Stand nearer the middle of a block";
        path = new PathPlanner(new Cell(under.getX(), under.getY(), under.getZ()),
            p.getYRot() + s.mode(m).direction, m.pattern(s.mode(m)));
        mode = m;
        level = mc.level;
        walk = cooldown = pendingTicks = rejects = idle = 0;
        guardEdge = false;
        state = "Starting";
        return null;
    }

    public void stop(Minecraft mc, String reason) {
        boolean wasRunning = running();
        path = null;
        state = reason;
        movement.release(mc);
        if (wasRunning && mc.player != null && mc.player.isAlive() && mc.level == level) {
            movement.holdSneak(mc);
            guardEdge = true;
        }
    }

    public void tick(Minecraft mc, Settings s) {
        if (!running()) { guard(mc); return; }
        String why = SafetyEngine.blocker(mc, s);
        if (why == null && mc.level != level) why = "World changed";
        if (why != null) { stop(mc, why); return; }
        var p = mc.player;
        var cfg = s.mode(mode);
        if (cooldown > 0) cooldown--;

        // A placed block counts only if it survives confirmTicks without a server rollback.
        if (pendingTicks > 0 && --pendingTicks == 0 && PlacementEngine.empty(mc, path.cell(pendingIndex))) {
            if (++rejects >= 3) { stop(mc, "Server rejected placements"); return; }
            walk = Math.min(walk, Math.max(0, pendingIndex - 1));
        }

        int next = 1;
        while (next <= s.maxLength && !PlacementEngine.empty(mc, path.cell(next))
            && !(pendingTicks > 0 && next == pendingIndex)) next++;
        if (next > s.maxLength) { stop(mc, "Reached maximum length"); return; }
        Cell target = path.cell(next);

        Cell at = path.cell(walk);
        if (s.voidProtection && p.getY() < at.y() - 0.5) { stop(mc, "Fell off the path"); return; }
        double ax = at.x() + 0.5, az = at.z() + 0.5;
        boolean arrived = Math.hypot(p.getX() - ax, p.getZ() - az) < 0.35 && p.getY() > at.y() + 0.8;
        int stand = walk + 1;
        while (stand < next && path.covered(stand)) stand++;
        if (arrived && stand < next) {
            walk = stand;
            at = path.cell(walk);
            ax = at.x() + 0.5;
            az = at.z() + 0.5;
            idle = 0;
        }

        boolean onPath = p.getY() > at.y() + 0.8;
        boolean jump = !onPath && p.onGround();
        double tx = ax, tz = az;
        // Edge out toward the next cell (sneaking stops us at the lip) unless it is at foot level.
        if (onPath && walk == next - 1 && target.y() <= at.y()) { tx = target.x() + 0.5; tz = target.z() + 0.5; }

        boolean pending = pendingTicks > 0;
        // Do not walk onto a block the server may still roll back.
        if (pending && onPath && walk == next - 1) { tx = p.getX(); tz = p.getZ(); }
        if (!pending) {
            if (PlacementEngine.occupiedByPlayer(mc, target)) {
                tx = p.getX() + (p.getX() - (target.x() + 0.5));
                tz = p.getZ() + (p.getZ() - (target.z() + 0.5));
                state = "Making room";
            } else {
                if (!InventoryEngine.select(mc, s)) { stop(mc, "Out of blocks"); return; }
                var aim = PlacementEngine.find(mc, target);
                if (aim == null) {
                    state = "Looking for a reachable face";
                } else if (PlacementEngine.rotateAndPlace(mc, aim, s.turnDegreesPerTick, cooldown == 0)) {
                    cooldown = Speed.delayTicks(cfg);
                    pendingTicks = s.confirmTicks;
                    pendingIndex = next;
                    idle = 0;
                    state = "Placed";
                } else {
                    state = "Aiming";
                }
            }
        } else {
            state = "Confirming";
        }

        if (++idle > 100) { stop(mc, "Stuck: no reachable placement"); return; }
        boolean sneak = !cfg.sneakOnlyAtEdge || nearEdge(mc);
        movement.drive(mc, tx, tz, jump, sneak);
    }

    private static boolean nearEdge(Minecraft mc) {
        var p = mc.player;
        for (int dx = -1; dx <= 1; dx += 2) for (int dz = -1; dz <= 1; dz += 2) {
            BlockPos pos = BlockPos.containing(p.getX() + dx * 0.45, p.getY() - 0.2, p.getZ() + dz * 0.45);
            if (mc.level.getBlockState(pos).canBeReplaced()) return true;
        }
        return false;
    }

    private void guard(Minecraft mc) {
        if (!guardEdge) return;
        var o = mc.options;
        boolean takenOver = mc.player == null || mc.level != level || !mc.player.isAlive()
            || (mc.gui.screen() == null && (o.keyUp.isDown() || o.keyDown.isDown() || o.keyLeft.isDown()
                || o.keyRight.isDown() || o.keyJump.isDown()))
            || !nearEdge(mc);
        if (takenOver) { guardEdge = false; movement.release(mc); }
        else movement.holdSneak(mc);
    }
}
