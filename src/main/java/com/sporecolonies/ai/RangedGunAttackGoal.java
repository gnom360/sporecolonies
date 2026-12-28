package com.sporecolonies.ai;

import com.sporecolonies.entity.HumanNpcEntity;
import com.sporecolonies.entity.WeaponType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

public class RangedGunAttackGoal extends Goal {
    private final HumanNpcEntity npc;
    private int cooldown = 0;

    public RangedGunAttackGoal(HumanNpcEntity npc) {
        this.npc = npc;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = npc.getTarget();
        return target != null && target.isAlive() && npc.getWeaponType() != WeaponType.NONE;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void tick() {
        LivingEntity target = npc.getTarget();
        if (target == null) return;

        double distSq = npc.distanceToSqr(target);
        npc.getLookControl().setLookAt(target, 30.0F, 30.0F);

        if (distSq > 225.0D) {
            npc.getNavigation().moveTo(target, 1.15D);
        } else if (distSq < 36.0D) {
            // Отступаем назад, чтобы держать дистанцию стрельбы
            npc.getMoveControl().strafe(-0.6F, 0.35F);
        } else {
            npc.getNavigation().stop();
        }

        if (cooldown > 0) {
            cooldown--;
        } else if (npc.getSensing().hasLineOfSight(target) || distSq < 196.0D) {
            npc.fireWeaponAt(target);
            cooldown = npc.getWeaponType().cooldownTicks;
        }
    }
}
