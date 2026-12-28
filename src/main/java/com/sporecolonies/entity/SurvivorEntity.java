package com.sporecolonies.entity;

import com.sporecolonies.ai.ClaimAndFortifyHouseGoal;
import com.sporecolonies.ai.FleeFromInfectedGoal;
import com.sporecolonies.ai.RangedGunAttackGoal;
import com.sporecolonies.ai.SalvageResourcesGoal;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class SurvivorEntity extends HumanNpcEntity {
    public SurvivorEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setWeaponType(WeaponType.PISTOL);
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
        // Приоритет: выжить (убежать если паразит ближе 6 блоков) -> занять/укрепить дом -> добыть ресурсы -> стрелять
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new FleeFromInfectedGoal(this, 6.0F, 1.35D, 1.55D, false));
        this.goalSelector.addGoal(2, new ClaimAndFortifyHouseGoal(this));
        this.goalSelector.addGoal(3, new SalvageResourcesGoal(this));
        this.goalSelector.addGoal(4, new RangedGunAttackGoal(this));
        this.goalSelector.addGoal(6, new RandomStrollGoal(this, 0.85D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, MarauderEntity.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, HumanNpcEntity::isSporeOrZombie));
    }
}
