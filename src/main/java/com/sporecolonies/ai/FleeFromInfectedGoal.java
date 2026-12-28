package com.sporecolonies.ai;

import com.sporecolonies.entity.HumanNpcEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;

public class FleeFromInfectedGoal extends AvoidEntityGoal<LivingEntity> {
    private final HumanNpcEntity npc;
    private final boolean onlyWhenLowHp;
    private int screamCooldown = 0;

    public FleeFromInfectedGoal(HumanNpcEntity npc, float distance, double walkSpeed, double sprintSpeed, boolean onlyWhenLowHp) {
        super(npc, LivingEntity.class, distance, walkSpeed, sprintSpeed, HumanNpcEntity::isSporeOrZombie);
        this.npc = npc;
        this.onlyWhenLowHp = onlyWhenLowHp;
    }

    @Override
    public boolean canUse() {
        if (onlyWhenLowHp && npc.getHealth() > npc.getMaxHealth() * 0.45F) {
            return false;
        }
        return super.canUse();
    }

    @Override
    public void tick() {
        super.tick();
        if (screamCooldown > 0) {
            screamCooldown--;
        } else {
            npc.sayNearbyBottom(14.0D, "sporecolonies.dialogue.panic", npc.getDisplayName().getString());
            screamCooldown = 160;
        }
    }
}
