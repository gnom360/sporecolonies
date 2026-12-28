package com.sporecolonies.ai;

import com.sporecolonies.entity.MarauderEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

/** Мародёры находят сундук, проверяют метку владельца (свой/чужой) и захватывают его. */
public class RaidForeignChestGoal extends Goal {
    public static final String OWNER_KEY = "SporeColoniesOwnerFaction";
    private final MarauderEntity marauder;
    private final int radius;
    private BlockPos targetChest;

    public RaidForeignChestGoal(MarauderEntity marauder, int radius) {
        this.marauder = marauder;
        this.radius = radius;
    }

    @Override
    public boolean canUse() {
        if (marauder.getTarget() != null) return false;
        BlockPos center = marauder.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -3, -radius), center.offset(radius, 3, radius))) {
            BlockEntity be = marauder.level().getBlockEntity(pos);
            if (be instanceof ChestBlockEntity) {
                CompoundTag data = be.getPersistentData();
                String owner = data.getString(OWNER_KEY);
                if (!marauder.getFaction().getId().equals(owner)) {
                    targetChest = pos.immutable();
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void tick() {
        if (targetChest == null) return;
        marauder.getNavigation().moveTo(targetChest.getX(), targetChest.getY(), targetChest.getZ(), 1.1D);
        if (marauder.blockPosition().closerThan(targetChest, 2.5D)) {
            BlockEntity be = marauder.level().getBlockEntity(targetChest);
            if (be instanceof ChestBlockEntity chest) {
                chest.getPersistentData().putString(OWNER_KEY, marauder.getFaction().getId());
                chest.setChanged();
                marauder.sayNearbyBottom(18.0D, "sporecolonies.dialogue.marauder_chest");
            }
            targetChest = null;
        }
    }
}
