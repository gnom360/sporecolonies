package com.sporecolonies.entity;

import com.sporecolonies.ai.AskToJoinPlayerGoal;
import com.sporecolonies.ai.FleeFromInfectedGoal;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.level.Level;

public class WandererEntity extends HumanNpcEntity {
    public WandererEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    public Faction getFaction() {
        return Faction.WANDERERS;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return HumanNpcEntity.createBaseAttributes();
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new FleeFromInfectedGoal(this, 14.0F, 1.35D, 1.55D, false));
        this.goalSelector.addGoal(2, new AskToJoinPlayerGoal(this));
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.85D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, net.minecraft.world.entity.player.Player.class, 10.0F));
    }
}
