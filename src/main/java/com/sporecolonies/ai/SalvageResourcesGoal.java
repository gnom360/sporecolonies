package com.sporecolonies.ai;

import com.sporecolonies.entity.HumanNpcEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.EnumSet;

/** Разбирает реальные блоки поблизости (дерево, камень, землю) вместо того чтобы брать их из ниоткуда. */
public class SalvageResourcesGoal extends Goal {
    private final HumanNpcEntity npc;
    private BlockPos targetBlock = null;
    private int mineTicks = 0;

    public SalvageResourcesGoal(HumanNpcEntity npc) {
        this.npc = npc;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (npc.getTarget() != null) return false;
        if (npc.getWoodStock() >= 16 && npc.getStoneStock() >= 16) return false;
        targetBlock = findNeededBlock();
        return targetBlock != null;
    }

    @Override
    public boolean canContinueToUse() {
        return targetBlock != null && npc.getTarget() == null && !npc.level().getBlockState(targetBlock).isAir();
    }

    private BlockPos findNeededBlock() {
        Level level = npc.level();
        BlockPos origin = npc.blockPosition();
        boolean needWood = npc.getWoodStock() < 16;

        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-10, -2, -10), origin.offset(10, 4, 10))) {
            BlockState s = level.getBlockState(pos);
            if (needWood && (s.is(BlockTags.LOGS) || s.is(BlockTags.PLANKS))) {
                return pos.immutable();
            }
            if (!needWood && (s.is(Blocks.STONE) || s.is(Blocks.COBBLESTONE) || s.is(Blocks.DIRT))) {
                return pos.immutable();
            }
        }
        return null;
    }

    @Override
    public void tick() {
        if (targetBlock == null) return;
        npc.getNavigation().moveTo(targetBlock.getX(), targetBlock.getY(), targetBlock.getZ(), 1.05D);
        npc.getLookControl().setLookAt(targetBlock.getX() + 0.5, targetBlock.getY() + 0.5, targetBlock.getZ() + 0.5);

        if (npc.blockPosition().closerThan(targetBlock, 3.2D)) {
            mineTicks++;
            int neededTicks = (npc.hasAxe() || npc.hasPickaxe()) ? 18 : 35;
            if (mineTicks >= neededTicks) {
                BlockState state = npc.level().getBlockState(targetBlock);
                if (state.is(BlockTags.LOGS) || state.is(BlockTags.PLANKS)) {
                    npc.addWood(2);
                } else if (state.is(Blocks.STONE) || state.is(Blocks.COBBLESTONE)) {
                    npc.addStone(2);
                } else if (state.is(Blocks.DIRT)) {
                    npc.addDirt(2);
                }
                npc.level().destroyBlock(targetBlock, false);
                mineTicks = 0;
                targetBlock = null;
            }
        }
    }
}
