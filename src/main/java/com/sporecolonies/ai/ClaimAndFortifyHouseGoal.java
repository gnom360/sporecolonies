package com.sporecolonies.ai;

import com.sporecolonies.entity.HumanNpcEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/** Сначала находит и захватывает дом жителя, потом укрепляет его булыжником, кирпичами, железной дверью и кнопкой. */
public class ClaimAndFortifyHouseGoal extends Goal {
    private final HumanNpcEntity npc;
    private final List<BlockPos> workQueue = new ArrayList<>();
    private int scanCooldown = 5;

    public ClaimAndFortifyHouseGoal(HumanNpcEntity npc) {
        this.npc = npc;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        // Уходим только если паразит совсем вплотную (5 блоков)
        if (npc.getTarget() != null && npc.distanceToSqr(npc.getTarget()) < 25.0D) return false;

        // Шаг 1: сначала найти и занять дом (даже без ресурсов!)
        if (npc.getClaimedHousePos() == null) {
            if (scanCooldown-- > 0) return false;
            scanCooldown = 40;
            BlockPos door = findNearbyDoor();
            if (door != null) {
                npc.setClaimedHousePos(door);
                npc.setBaseCenter(door);
                npc.sayNearbyBottom(20.0D, "sporecolonies.dialogue.house_claimed", npc.getDisplayName().getString());
                queueHousePlan(door);
                return true;
            }
            return false;
        }

        // Шаг 2: если дом уже занят и есть ресурсы — укрепляем
        if (npc.getWoodStock() < 1 && npc.getStoneStock() < 1 && npc.getBrickStock() < 1) return false;
        if (workQueue.isEmpty()) queueHousePlan(npc.getClaimedHousePos());
        return !workQueue.isEmpty();
    }

    @Override
    public boolean canContinueToUse() {
        if (npc.getTarget() != null && npc.distanceToSqr(npc.getTarget()) < 25.0D) return false;
        return !workQueue.isEmpty();
    }

    private BlockPos findNearbyDoor() {
        Level level = npc.level();
        BlockPos origin = npc.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-18, -3, -18), origin.offset(18, 4, 18))) {
            BlockState s = level.getBlockState(pos);
            if (s.is(BlockTags.WOODEN_DOORS)) {
                double d = pos.distSqr(origin);
                if (d < bestDist) {
                    bestDist = d;
                    best = pos.immutable();
                }
            }
        }
        return best;
    }

    private void queueHousePlan(BlockPos center) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean isWall = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                if (isWall) {
                    workQueue.add(center.offset(dx, 0, dz));
                    workQueue.add(center.offset(dx, 1, dz));
                    workQueue.add(center.offset(dx, 2, dz));
                } else {
                    workQueue.add(center.offset(dx, 3, dz));
                }
            }
        }
    }

    @Override
    public void tick() {
        if (workQueue.isEmpty()) return;
        BlockPos pos = workQueue.get(0);
        Level level = npc.level();
        npc.getNavigation().moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 1.1D);

        if (!npc.blockPosition().closerThan(pos, 4.5D)) return;
        workQueue.remove(0);

        BlockState existing = level.getBlockState(pos);
        if (existing.is(BlockTags.WOODEN_DOORS) && existing.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER) {
            level.setBlockAndUpdate(pos, Blocks.IRON_DOOR.defaultBlockState()
                    .setValue(DoorBlock.FACING, existing.getValue(DoorBlock.FACING))
                    .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
            level.setBlockAndUpdate(pos.above(), Blocks.IRON_DOOR.defaultBlockState()
                    .setValue(DoorBlock.FACING, existing.getValue(DoorBlock.FACING))
                    .setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
            BlockPos btnPos = pos.above().relative(existing.getValue(DoorBlock.FACING).getClockWise());
            if (level.getBlockState(btnPos).isAir()) {
                level.setBlockAndUpdate(btnPos, Blocks.STONE_BUTTON.defaultBlockState()
                        .setValue(ButtonBlock.FACING, existing.getValue(DoorBlock.FACING)));
            }
            npc.swing(InteractionHand.MAIN_HAND);
            return;
        }

        if (existing.isAir() || existing.is(BlockTags.PLANKS)) {
            if (npc.consumeBrick(1)) {
                level.setBlockAndUpdate(pos, Blocks.BRICKS.defaultBlockState());
                npc.swing(InteractionHand.MAIN_HAND);
            } else if (npc.consumeStone(1)) {
                level.setBlockAndUpdate(pos, Blocks.COBBLESTONE.defaultBlockState());
                npc.swing(InteractionHand.MAIN_HAND);
            } else if (npc.consumeWood(1)) {
                level.setBlockAndUpdate(pos, Blocks.OAK_PLANKS.defaultBlockState());
                npc.swing(InteractionHand.MAIN_HAND);
            }
        }
    }
}
