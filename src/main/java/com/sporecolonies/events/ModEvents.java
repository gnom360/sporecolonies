package com.sporecolonies.events;

import com.sporecolonies.entity.BulletEntity;
import com.sporecolonies.entity.HumanNpcEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

public class ModEvents {
    private int aiTimer = 0;

    @SubscribeEvent
    public void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof Villager villager && !event.getLevel().isClientSide) {
            villager.goalSelector.addGoal(1, new AvoidEntityGoal<>(
                    villager, LivingEntity.class, 12.0F, 0.75D, 0.95D, HumanNpcEntity::isSporeOrZombie));
        }
    }

    @SubscribeEvent
    public void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (!(event.getEntity() instanceof HumanNpcEntity npc)) return;
        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof LivingEntity living && HumanNpcEntity.isSporeOrZombie(living)) {
            Vec3 offset = new Vec3(
                    (npc.getRandom().nextDouble() - 0.5) * 0.4,
                    0.85 + npc.getRandom().nextDouble() * 0.55,
                    (npc.getRandom().nextDouble() - 0.5) * 0.4
            );
            npc.startInfection(offset);
        }
    }

    /** Заражённые и зомби притягиваются на звуки выстрелов TaCZ и нашего оружия. */
    @SubscribeEvent
    public void onPlaySound(PlayLevelSoundEvent.AtPosition event) {
        Level level = event.getLevel();
        if (level.isClientSide || event.getSound() == null) return;
        ResourceLocation soundId = ForgeRegistries.SOUND_EVENTS.getKey(event.getSound().get());
        if (soundId == null) return;

        String path = soundId.getPath();
        boolean isGunshot = soundId.getNamespace().equals("tacz")
                || path.contains("shoot") || path.contains("gun") || path.contains("blast") || path.contains("explode");
        if (!isGunshot) return;

        Vec3 pos = event.getPosition();
        AABB box = new AABB(pos, pos).inflate(64.0D);
        List<Mob> mobs = level.getEntitiesOfClass(Mob.class, box, HumanNpcEntity::isSporeOrZombie);
        for (Mob mob : mobs) {
            mob.getNavigation().moveTo(pos.x, pos.y, pos.z, 1.25D);
        }
    }

    /** Свет + ломание досок заражёнными + редкая стрельба заражёнными из мода Spore. */
    @SubscribeEvent
    public void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.level.isClientSide) return;
        if (aiTimer++ < 60) return;
        aiTimer = 0;

        Level level = event.level;
        for (Player player : level.players()) {
            AABB aroundPlayer = player.getBoundingBox().inflate(40.0D);
            for (Mob mob : level.getEntitiesOfClass(Mob.class, aroundPlayer, HumanNpcEntity::isSporeOrZombie)) {
                LivingEntity target = mob.getTarget();
                ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(mob.getType());
                boolean isSporeMob = id != null && id.getNamespace().equals("spore");

                // Ломание досок, если заражённый из мода Spore упёрся в деревянную стену
                if (isSporeMob && target != null) {
                    BlockPos front = mob.blockPosition().relative(mob.getDirection());
                    for (BlockPos check : new BlockPos[]{front, front.above()}) {
                        if (level.getBlockState(check).is(BlockTags.PLANKS)) {
                            level.destroyBlock(check, false);
                            break;
                        }
                    }
                    // Иногда заражённые из Spore открывают огонь из подобранного оружия
                    if (level instanceof ServerLevel && mob.getRandom().nextFloat() < 0.18F && mob.distanceToSqr(target) < 324.0D) {
                        BulletEntity bullet = new BulletEntity(level, mob, 4.0F, 3);
                        bullet.setPos(mob.getX(), mob.getEyeY() - 0.1, mob.getZ());
                        Vec3 dir = new Vec3(target.getX() - mob.getX(), target.getEyeY() - mob.getEyeY(), target.getZ() - mob.getZ()).normalize();
                        bullet.setDeltaMovement(dir.scale(2.1D));
                        level.addFreshEntity(bullet);
                        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                                SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.HOSTILE, 0.85F, 0.9F);
                    }
                    continue;
                }

                // Реакция на свет
                if (target == null && level.getMaxLocalRawBrightness(mob.blockPosition()) < 10) {
                    BlockPos brightest = findNearbyLight(level, mob.blockPosition(), 16);
                    if (brightest != null) {
                        mob.getNavigation().moveTo(brightest.getX(), brightest.getY(), brightest.getZ(), 1.05D);
                    }
                }
            }
        }
    }

    private BlockPos findNearbyLight(Level level, BlockPos origin, int r) {
        for (int i = 0; i < 12; i++) {
            BlockPos test = origin.offset(
                    level.random.nextInt(r * 2) - r,
                    level.random.nextInt(5) - 2,
                    level.random.nextInt(r * 2) - r);
            if (level.getBlockState(test).getLightEmission(level, test) >= 12) {
                return test;
            }
        }
        return null;
    }
}
