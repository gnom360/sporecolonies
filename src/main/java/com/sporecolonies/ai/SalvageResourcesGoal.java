package com.sporecolonies.ai;

import com.sporecolonies.entity.HumanNpcEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.EnumSet;

/** Добывает реальные блоки как человек: НЕ копает под своими ногами и НЕ ломает свой захваченный дом. */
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
        if (npc.getWoodStock() >= 18 && npc.getStoneStock() >= 18) return false;
        // Если паразит прямо рядом (5 блоков) — приоритет отойти
        if (npc.getTarget() != null && npc.distanceToSqr(npc.getTarget()) < 25.0D) return false;
        targetBlock = findNeededBlock();
        return targetBlock != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (targetBlock == null || npc.level().getBlockState(targetBlock).isAir()) return false;
        if (npc.getTarget() != null && npc.distanceToSqr(npc.getTarget()) < 25.0D) return false;
        return true;
    }

    private BlockPos findNeededBlock() {
        Level level = npc.level();
        BlockPos origin = npc.blockPosition();
        BlockPos home = npc.getClaimedHousePos();
        boolean needWood = npc.getWoodStock() < 18;

        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;

        // Ищем ТОЛЬКО на уровне тела и выше (pos.getY() >= origin.getY()), никогда не под ногами!
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-14, 0, -14), origin.offset(14, 4, 14))) {
            if (home != null && pos.closerThan(home, 6.0D)) {
                continue; // Не разбираем собственный дом!
            }
            BlockState s = level.getBlockState(pos);
            boolean match = needWood
                    ? (s.is(BlockTags.LOGS) || s.is(BlockTags.PLANKS))
                    : (s.is(Blocks.STONE) || s.is(Blocks.COBBLESTONE) || s.is(Blocks.DIRT));
            if (match) {
                double d = pos.distSqr(origin);
                if (d < bestDist) {
                    bestDist = d;
                    best = pos.immutable();
                }
            }
        }
        return best;
    }

    @Override
    public void tick() {
        if (targetBlock == null) return;
        npc.getNavigation().moveTo(targetBlock.getX() + 0.5, targetBlock.getY(), targetBlock.getZ() + 0.5, 1.1D);
        npc.getLookControl().setLookAt(targetBlock.getX() + 0.5, targetBlock.getY() + 0.5, targetBlock.getZ() + 0.5);

        if (npc.blockPosition().closerThan(targetBlock, 3.2D)) {
            npc.getNavigation().stop();
            mineTicks++;
            if (mineTicks % 8 == 0) {
                npc.swing(InteractionHand.MAIN_HAND);
            }
            int neededTicks = (npc.hasAxe() || npc.hasPickaxe()) ? 20 : 36;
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
