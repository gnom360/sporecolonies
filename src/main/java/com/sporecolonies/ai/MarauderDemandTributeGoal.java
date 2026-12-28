package com.sporecolonies.ai;

import com.sporecolonies.entity.MarauderEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

/** Мародёр требует ресурсы репликой снизу экрана и атакует, если игрок не заплатил за 15 секунд. */
public class MarauderDemandTributeGoal extends Goal {
    private final MarauderEntity marauder;
    private Player targetPlayer;
    private int waitTicks = 0;

    public MarauderDemandTributeGoal(MarauderEntity marauder) {
        this.marauder = marauder;
    }

    @Override
    public boolean canUse() {
        if (marauder.isPaid() || marauder.isHostileToPlayer()) return false;
        Player nearest = marauder.level().getNearestPlayer(marauder, 10.0D);
        if (nearest == null || nearest.isCreative() || nearest.isSpectator()) return false;
        targetPlayer = nearest;
        return true;
    }

    @Override
    public void start() {
        waitTicks = 300; // 15 секунд
        marauder.setDemanding(true);
        marauder.sayBottom(targetPlayer, "sporecolonies.dialogue.marauder_demand",
                marauder.getDemandedItem().getDescription().getString(),
                marauder.getDemandedCount());
    }

    @Override
    public void tick() {
        if (marauder.isPaid() || targetPlayer == null) return;
        marauder.getLookControl().setLookAt(targetPlayer, 30.0F, 30.0F);
        waitTicks--;
        if (waitTicks <= 0) {
            marauder.setDemanding(false);
            marauder.setHostileToPlayer(true);
            marauder.setTarget(targetPlayer);
            marauder.sayBottom(targetPlayer, "sporecolonies.dialogue.marauder_attack");
        }
    }
}
