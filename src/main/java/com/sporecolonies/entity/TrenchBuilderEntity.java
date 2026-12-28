package com.sporecolonies.entity;

import com.sporecolonies.ai.DigTrenchAndBreakGlassGoal;
import com.sporecolonies.ai.FleeFromInfectedGoal;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class TrenchBuilderEntity extends HumanNpcEntity {
    public TrenchBuilderEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    public Faction getFaction() {
        return Faction.SURVIVORS;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return HumanNpcEntity.createBaseAttributes();
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new FleeFromInfectedGoal(this, 10.0F, 1.3D, 1.45D, true));
        this.goalSelector.addGoal(2, new DigTrenchAndBreakGlassGoal(this));
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
    }
}
