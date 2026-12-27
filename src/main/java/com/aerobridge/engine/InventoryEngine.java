package com.aerobridge.engine;

import com.aerobridge.core.Settings;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FallingBlock;

/** Hotbar only. Never moves items around the inventory. */
public final class InventoryEngine {
    public static boolean usable(Minecraft mc, ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem item)) return false;
        var block = item.getBlock();
        if (block instanceof FallingBlock || block instanceof EntityBlock) return false;
        return block.defaultBlockState().isCollisionShapeFullBlock(mc.level, BlockPos.ZERO);
    }

    public static int remaining(Minecraft mc) {
        var inv = mc.player.getInventory();
        int total = 0;
        for (int i = 0; i < 9; i++) if (usable(mc, inv.getItem(i))) total += inv.getItem(i).getCount();
        return total;
    }

    /** Makes a usable block the held item. False when there is none to use. */
    public static boolean select(Minecraft mc, Settings s) {
        if (remaining(mc) <= s.reserveBlocks) return false;
        var inv = mc.player.getInventory();
        if (usable(mc, inv.getItem(inv.getSelectedSlot()))) return true;
        if (!s.autoSelectBlock) return false;
        for (int i = 0; i < 9; i++) {
            if (usable(mc, inv.getItem(i))) { inv.setSelectedSlot(i); return true; }
        }
        return false;
    }
}
