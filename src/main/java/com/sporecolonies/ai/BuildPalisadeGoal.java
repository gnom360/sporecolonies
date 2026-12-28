package com.sporecolonies.ai;

import com.sporecolonies.entity.HumanNpcEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/** Возводит частокол из дубовых брёвен по периметру базы/деревни. */
public class BuildPalisadeGoal extends Goal {
    private final HumanNpcEntity npc;
    private final int radius;
    private final List<BlockPos> queue = new ArrayList<>();
    private int cooldown = 40;

    public BuildPalisadeGoal(HumanNpcEntity npc, int radius) {
        this.npc = npc;
        this.radius = radius;
    }

    @Override
    public boolean canUse() {
        if (npc.getTarget() != null) return false;
        if (cooldown-- > 0) return false;
        cooldown = 120;
        if (queue.isEmpty()) populatePerimeter();
        return !queue.isEmpty();
    }

    private void populatePerimeter() {
        BlockPos center = npc.getBaseCenter();
        Level level = npc.level();
        for (int i = -radius; i <= radius; i++) {
            addIfOpen(level, center.offset(i, 0, -radius));
            addIfOpen(level, center.offset(i, 0, radius));
            addIfOpen(level, center.offset(-radius, 0, i));
            addIfOpen(level, center.offset(radius, 0, i));
        }
    }

    private void addIfOpen(Level level, BlockPos pos) {
        if (level.getBlockState(pos).isAir()) {
            queue.add(pos);
            queue.add(pos.above());
        }
    }

    @Override
    public void tick() {
        if (queue.isEmpty()) return;
        BlockPos next = queue.remove(0);
        if (npc.level().getBlockState(next).isAir()) {
            npc.getNavigation().moveTo(next.getX(), next.getY(), next.getZ(), 1.0D);
            npc.level().setBlockAndUpdate(next, Blocks.OAK_LOG.defaultBlockState());
        }
    }
}
