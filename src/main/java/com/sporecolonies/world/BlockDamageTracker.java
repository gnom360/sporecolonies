package com.sporecolonies.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;

/** Tracks cumulative gunfire damage on blocks, renders cracks, and breaks walls over time. */
public class BlockDamageTracker {
    private static final Map<BlockPos, Integer> DAMAGE = new HashMap<>();

    public static int getMaxHealth(BlockState state) {
        if (state.is(Blocks.GLASS) || state.is(Blocks.GLASS_PANE)) return 1;
        if (state.is(Blocks.OAK_PLANKS) || state.is(Blocks.SPRUCE_PLANKS) || state.is(Blocks.BIRCH_PLANKS)
                || state.is(Blocks.OAK_LOG) || state.is(Blocks.SPRUCE_LOG) || state.is(Blocks.DIRT)) {
            return 4;
        }
        if (state.is(Blocks.COBBLESTONE) || state.is(Blocks.STONE)) return 8;
        if (state.is(Blocks.BRICKS) || state.is(Blocks.STONE_BRICKS)) return 12;
        if (state.is(Blocks.IRON_DOOR) || state.is(Blocks.IRON_BLOCK)) return 18;
        return 6;
    }

    /** Returns bullet penetration cost when passing through this block. */
    public static int getPenetrationCost(BlockState state) {
        if (state.is(Blocks.GLASS) || state.is(Blocks.GLASS_PANE)) return 1;
        if (state.is(Blocks.OAK_PLANKS) || state.is(Blocks.SPRUCE_PLANKS) || state.is(Blocks.BIRCH_PLANKS)
                || state.is(Blocks.OAK_LOG)) {
            return 1; // easily pierced by rifle/pistol
        }
        if (state.is(Blocks.COBBLESTONE) || state.is(Blocks.STONE)) return 2;
        if (state.is(Blocks.BRICKS) || state.is(Blocks.STONE_BRICKS)) return 3;
        if (state.is(Blocks.DIRT)) return 2;
        if (state.is(Blocks.IRON_DOOR) || state.is(Blocks.IRON_BLOCK)) return 10;
        return 2;
    }

    public static void damageBlock(ServerLevel level, BlockPos pos, int amount) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(level, pos) < 0) return;

        BlockPos key = pos.immutable();
        int maxHp = getMaxHealth(state);
        int current = DAMAGE.getOrDefault(key, 0) + amount;

        if (current >= maxHp) {
            DAMAGE.remove(key);
            level.destroyBlockProgress(key.hashCode(), key, -1);
            level.destroyBlock(key, false);
        } else {
            DAMAGE.put(key, current);
            int stage = Math.min(9, (int) ((current / (float) maxHp) * 10.0F));
            level.destroyBlockProgress(key.hashCode(), key, stage);
        }
    }
}
