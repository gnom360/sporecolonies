package com.sporecolonies.ai;

import com.sporecolonies.entity.HumanNpcEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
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

/** Находит и захватывает дом жителя (укрепляет булыжником, кирпичами, железной дверью и кнопкой), либо строит свой крепкий дом 5x5. */
public class ClaimAndFortifyHouseGoal extends Goal {
    private final HumanNpcEntity npc;
    private final List<BlockPos> workQueue = new ArrayList<>();
    private int scanCooldown = 40;

    public ClaimAndFortifyHouseGoal(HumanNpcEntity npc) {
        this.npc = npc;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (npc.getTarget() != null) return false;
        if (npc.getWoodStock() < 2 && npc.getStoneStock() < 2) return false;
        if (!workQueue.isEmpty()) return true;
        if (scanCooldown-- > 0) return false;
        scanCooldown = 100;

        BlockPos house = npc.getClaimedHousePos();
        if (house == null) {
            house = findNearbyDoor();
            if (house != null) {
                npc.setClaimedHousePos(house);
                npc.setBaseCenter(house);
                npc.sayNearbyBottom(18.0D, "sporecolonies.dialogue.house_claimed", npc.getDisplayName().getString());
            } else {
                house = npc.blockPosition();
                npc.setClaimedHousePos(house);
                npc.setBaseCenter(house);
            }
        }
        queueHousePlan(house);
        return !workQueue.isEmpty();
    }

    @Override
    public boolean canContinueToUse() {
        return !workQueue.isEmpty() && npc.getTarget() == null;
    }

    private BlockPos findNearbyDoor() {
        Level level = npc.level();
        BlockPos origin = npc.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-14, -3, -14), origin.offset(14, 4, 14))) {
            BlockState s = level.getBlockState(pos);
            if (s.is(BlockTags.WOODEN_DOORS)) {
                return pos.immutable();
            }
        }
        return null;
    }

    private void queueHousePlan(BlockPos center) {
        // Небольшой крепкий периметр 5x5 (внешние стены + пол/крыша)
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean isWall = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                if (isWall) {
                    workQueue.add(center.offset(dx, 0, dz));
                    workQueue.add(center.offset(dx, 1, dz));
                    workQueue.add(center.offset(dx, 2, dz));
                } else {
                    // Крыша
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
        npc.getNavigation().moveTo(pos.getX(), pos.getY(), pos.getZ(), 1.05D);

        if (!npc.blockPosition().closerThan(pos, 4.5D)) return;
        workQueue.remove(0);

        BlockState existing = level.getBlockState(pos);
        // Заменяем деревянную дверь на железную + ставим кнопку!
        if (existing.is(BlockTags.WOODEN_DOORS)) {
            if (existing.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER) {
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
            }
            return;
        }

        // Укрепляем стены: сначала булыжником/кирпичами, иначе деревом из реального запаса NPC
        if (existing.isAir() || existing.is(BlockTags.PLANKS)) {
            if (npc.consumeBrick(1)) {
                level.setBlockAndUpdate(pos, Blocks.BRICKS.defaultBlockState());
            } else if (npc.consumeStone(1)) {
                level.setBlockAndUpdate(pos, Blocks.COBBLESTONE.defaultBlockState());
            } else if (npc.consumeWood(1)) {
                level.setBlockAndUpdate(pos, Blocks.OAK_PLANKS.defaultBlockState());
            }
        }
    }
}
