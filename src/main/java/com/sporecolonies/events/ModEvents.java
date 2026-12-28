package com.sporecolonies.events;

import com.sporecolonies.entity.HumanNpcEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.npc.Villager;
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
    private int lightCheckTimer = 0;

    /** Обычные жители пугаются зомби и заражённых из Spore и пытаются убежать. */
    @SubscribeEvent
    public void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof Villager villager && !event.getLevel().isClientSide) {
            villager.goalSelector.addGoal(1, new AvoidEntityGoal<>(
                    villager, net.minecraft.world.entity.LivingEntity.class,
                    12.0F, 0.75D, 0.95D, HumanNpcEntity::isSporeOrZombie));
        }
    }

    /** При укусе заражённого NPC тайно заражается на 24 минуты. */
    @SubscribeEvent
    public void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (!(event.getEntity() instanceof HumanNpcEntity npc)) return;
        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof net.minecraft.world.entity.LivingEntity living && HumanNpcEntity.isSporeOrZombie(living)) {
            Vec3 offset = new Vec3(
                    (npc.getRandom().nextDouble() - 0.5) * 0.4,
                    0.85 + npc.getRandom().nextDouble() * 0.55,
                    (npc.getRandom().nextDouble() - 0.5) * 0.4
            );
            npc.startInfection(offset);
        }
    }

    /** Заражённые и зомби притягиваются на звуки выстрелов TaCZ (и громкие звуки оружия). */
    @SubscribeEvent
    public void onPlaySound(PlayLevelSoundEvent.AtPosition event) {
        Level level = event.getLevel();
        if (level.isClientSide || event.getSound() == null) return;
        ResourceLocation soundId = ForgeRegistries.SOUND_EVENTS.getKey(event.getSound().get());
        if (soundId == null) return;

        String path = soundId.getPath();
        boolean isGunshot = soundId.getNamespace().equals("tacz")
                || path.contains("shoot") || path.contains("gun") || path.contains("fire");
        if (!isGunshot) return;

        Vec3 pos = event.getPosition();
        AABB box = new AABB(pos, pos).inflate(64.0D);
        List<Mob> mobs = level.getEntitiesOfClass(Mob.class, box, HumanNpcEntity::isSporeOrZombie);
        for (Mob mob : mobs) {
            mob.getNavigation().moveTo(pos.x, pos.y, pos.z, 1.25D);
        }
    }

    /** Раз в 5 секунд заражённые реагируют на яркий свет (факелы, фонари, костры). */
    @SubscribeEvent
    public void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.level.isClientSide) return;
        if (lightCheckTimer++ < 100) return;
        lightCheckTimer = 0;

        Level level = event.level;
        for (net.minecraft.world.entity.player.Player player : level.players()) {
            AABB aroundPlayer = player.getBoundingBox().inflate(40.0D);
            for (Mob mob : level.getEntitiesOfClass(Mob.class, aroundPlayer, HumanNpcEntity::isSporeOrZombie)) {
                if (mob.getTarget() != null) continue;
                BlockPos pos = mob.blockPosition();
                if (level.getMaxLocalRawBrightness(pos) < 10) {
                    BlockPos brightest = findNearbyLight(level, pos, 16);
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
