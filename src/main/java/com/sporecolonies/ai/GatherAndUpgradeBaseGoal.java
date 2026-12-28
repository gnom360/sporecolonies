package com.sporecolonies.ai;

import com.sporecolonies.entity.HumanNpcEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Blocks;

/** Добывает ресурсы вокруг базы и периодически повышает её уровень (ставит факелы/укрепления). */
public class GatherAndUpgradeBaseGoal extends Goal {
    private final HumanNpcEntity npc;
    private int timer = 200;

    public GatherAndUpgradeBaseGoal(HumanNpcEntity npc) {
        this.npc = npc;
    }

    @Override
    public boolean canUse() {
        if (npc.getTarget() != null) return false;
        return timer-- <= 0;
    }

    @Override
    public void start() {
        timer = 600;
        npc.addResource(1);
        if (npc.getGatheredResources() >= 4) {
            BlockPos torchPos = npc.getBaseCenter().offset(npc.getRandom().nextInt(5) - 2, 0, npc.getRandom().nextInt(5) - 2);
            if (npc.level().getBlockState(torchPos).isAir() && npc.level().getBlockState(torchPos.below()).isSolid()) {
                npc.level().setBlockAndUpdate(torchPos, Blocks.TORCH.defaultBlockState());
            }
            npc.consumeResourcesAndUpgrade(4);
        }
    }
}
