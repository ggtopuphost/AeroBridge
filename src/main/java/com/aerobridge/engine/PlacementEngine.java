package com.aerobridge.engine;

import com.aerobridge.core.Cell;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Places only against a face the player can really see and is really looking at. */
public final class PlacementEngine {
    public record Aim(BlockPos neighbor, Direction face, Vec3 point) {}

    private static final double[][] OFFSETS = {{0, 0}, {0.3, 0}, {-0.3, 0}, {0, 0.3}, {0, -0.3}, {0.4, 0.4}, {-0.4, -0.4}};

    public static BlockPos pos(Cell c) { return new BlockPos(c.x(), c.y(), c.z()); }

    public static boolean empty(Minecraft mc, Cell c) { return mc.level.getBlockState(pos(c)).canBeReplaced(); }

    public static boolean occupiedByPlayer(Minecraft mc, Cell c) {
        return mc.player.getBoundingBox().intersects(new AABB(pos(c)));
    }

    private static BlockHitResult clip(Minecraft mc, Vec3 from, Vec3 to) {
        return mc.level.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
    }

    private static boolean matches(BlockHitResult hit, Aim aim) {
        return hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(aim.neighbor())
            && hit.getDirection() == aim.face();
    }

    public static Aim find(Minecraft mc, Cell target) {
        Vec3 eye = mc.player.getEyePosition();
        BlockPos t = pos(target);
        for (Direction side : Direction.values()) {
            BlockPos neighbor = t.relative(side);
            if (mc.level.getBlockState(neighbor).canBeReplaced()) continue;
            Direction face = side.getOpposite();
            for (double[] o : OFFSETS) {
                double x = neighbor.getX() + 0.5 + face.getStepX() * 0.5;
                double y = neighbor.getY() + 0.5 + face.getStepY() * 0.5;
                double z = neighbor.getZ() + 0.5 + face.getStepZ() * 0.5;
                if (face.getStepX() != 0) { y += o[0]; z += o[1]; }
                else if (face.getStepY() != 0) { x += o[0]; z += o[1]; }
                else { x += o[0]; y += o[1]; }
                Vec3 point = new Vec3(x, y, z);
                if (eye.distanceTo(point) > mc.player.blockInteractionRange()) continue;
                Vec3 past = point.add(point.subtract(eye).normalize().scale(0.05));
                Aim aim = new Aim(neighbor, face, point);
                if (matches(clip(mc, eye, past), aim)) return aim;
            }
        }
        return null;
    }

    /** Turns toward the aim point, then clicks once the crosshair is actually on that face. */
    public static boolean rotateAndPlace(Minecraft mc, Aim aim, int maxDegrees, boolean ready) {
        var p = mc.player;
        Vec3 d = aim.point().subtract(p.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        p.setYRot(p.getYRot() + Mth.clamp(Mth.wrapDegrees(yaw - p.getYRot()), -maxDegrees, maxDegrees));
        p.setXRot(p.getXRot() + Mth.clamp(pitch - p.getXRot(), -maxDegrees, maxDegrees));
        if (!ready) return false;
        Vec3 eye = p.getEyePosition();
        BlockHitResult hit = clip(mc, eye, eye.add(p.getViewVector(1f).scale(p.blockInteractionRange())));
        if (!matches(hit, aim)) return false;
        if (!mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, hit).consumesAction()) return false;
        p.swing(InteractionHand.MAIN_HAND);
        return true;
    }
}
