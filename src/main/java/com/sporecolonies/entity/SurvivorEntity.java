package com.sporecolonies.entity;

import com.sporecolonies.ai.BuildPalisadeGoal;
import com.sporecolonies.ai.FleeFromInfectedGoal;
import com.sporecolonies.ai.GatherAndUpgradeBaseGoal;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class SurvivorEntity extends HumanNpcEntity {
    public SurvivorEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    public Faction getFaction() {
        return Faction.SURVIVORS;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return HumanNpcEntity.createBaseAttributes()
                .add(Attributes.MAX_HEALTH, 28.0D)
                .add(Attributes.ARMOR, 4.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new FleeFromInfectedGoal(this, 10.0F, 1.35D, 1.5D, true));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15D, true));
        this.goalSelector.addGoal(3, new BuildPalisadeGoal(this, 7));
        this.goalSelector.addGoal(4, new GatherAndUpgradeBaseGoal(this));
        this.goalSelector.addGoal(6, new RandomStrollGoal(this, 0.85D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));

        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, MarauderEntity.class, true));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, HumanNpcEntity::isSporeOrZombie));
    }
}
