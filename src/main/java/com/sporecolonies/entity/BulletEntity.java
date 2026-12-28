package com.sporecolonies.entity;

import com.sporecolonies.registry.ModEntities;
import com.sporecolonies.world.BlockDamageTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/** Пуля: пробивает доски и тонкий камень, но гасится многослойной стеной (дерево + булыжник + кирпичи + земля). */
public class BulletEntity extends ThrowableProjectile {
    private float bulletDamage = 5.0F;
    private int remainingPenetration = 3;
    private int lifeTicks = 0;

    public BulletEntity(EntityType<? extends BulletEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public BulletEntity(Level level, LivingEntity shooter, float damage, int penetrationPower) {
        super(ModEntities.BULLET.get(), shooter, level);
        this.bulletDamage = damage;
        this.remainingPenetration = penetrationPower;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && ++lifeTicks > 60) {
            discard();
        }
        if (level() instanceof ServerLevel serverLevel && tickCount % 2 == 0) {
            serverLevel.sendParticles(ParticleTypes.SMOKE, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!level().isClientSide && result.getEntity() instanceof LivingEntity target) {
            if (target == getOwner()) return;
            target.hurt(damageSources().mobProjectile(this, getOwner() instanceof LivingEntity l ? l : null), bulletDamage);
            remainingPenetration--;
            if (remainingPenetration <= 0) {
                discard();
            } else {
                bulletDamage *= 0.65F;
            }
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (!(level() instanceof ServerLevel serverLevel)) return;
        BlockPos pos = result.getBlockPos();
        BlockState state = serverLevel.getBlockState(pos);

        // Наносим урон блоку (со временем появляются трещины и блок ломается)
        BlockDamageTracker.damageBlock(serverLevel, pos, 1);

        int cost = BlockDamageTracker.getPenetrationCost(state);
        remainingPenetration -= cost;

        // Если пробивная сила закончилась (например, дерево + булыжник + кирпичи + земля) — пуля остановлена
        if (remainingPenetration <= 0) {
            serverLevel.sendParticles(ParticleTypes.CRIT, getX(), getY(), getZ(), 3, 0.05, 0.05, 0.05, 0.05);
            discard();
        } else {
            // Прошла сквозь блок, потеряв часть урона — сдвигаем немного вперёд, чтобы не застрять в том же блоке
            bulletDamage *= 0.6F;
            setPos(getX() + getDeltaMovement().normalize().x * 0.45,
                    getY() + getDeltaMovement().normalize().y * 0.45,
                    getZ() + getDeltaMovement().normalize().z * 0.45);
        }
    }
}
