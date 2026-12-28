package com.sporecolonies.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.UUID;

public abstract class HumanNpcEntity extends PathfinderMob {
    /** 24 реальных минуты = 24 * 60 * 20 = 28 800 тиков. */
    public static final int INFECTION_DURATION_TICKS = 28_800;

    private boolean infected = false;
    private int infectionTicks = 0;
    private double biteOffsetX = 0.18;
    private double biteOffsetY = 1.15;
    private double biteOffsetZ = 0.12;

    private boolean recruited = false;
    private boolean askedToJoin = false;
    private UUID ownerPlayerId = null;
    private BlockPos baseCenter = null;
    private int baseTier = 1;
    private int gatheredResources = 0;

    protected HumanNpcEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public abstract Faction getFaction();

    public static AttributeSupplier.Builder createBaseAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.ATTACK_DAMAGE, 4.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    /** Отправляет реплику снизу экрана (Action Bar), не засоряя чат. */
    public void sayBottom(Player player, String translationKey, Object... args) {
        if (player != null && !level().isClientSide) {
            player.displayClientMessage(Component.translatable(translationKey, args), true);
        }
    }

    public void sayNearbyBottom(double radius, String translationKey, Object... args) {
        if (level().isClientSide) return;
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(radius))) {
            sayBottom(player, translationKey, args);
        }
    }

    /** Скрытое заражение при укусе: никаких уведомлений в чат. */
    public void startInfection(Vec3 hitOffset) {
        if (this.infected) return;
        this.infected = true;
        this.infectionTicks = 0;
        if (hitOffset != null) {
            this.biteOffsetX = Math.max(-0.28, Math.min(0.28, hitOffset.x));
            this.biteOffsetY = Math.max(0.55, Math.min(1.65, hitOffset.y));
            this.biteOffsetZ = Math.max(-0.28, Math.min(0.28, hitOffset.z));
        }
    }

    public boolean isInfected() { return infected; }
    public int getInfectionTicks() { return infectionTicks; }
    public boolean isRecruited() { return recruited; }
    public void setRecruited(boolean recruited, Player player) {
        this.recruited = recruited;
        if (player != null) this.ownerPlayerId = player.getUUID();
    }
    public boolean hasAskedToJoin() { return askedToJoin; }
    public void setAskedToJoin(boolean asked) { this.askedToJoin = asked; }
    public UUID getOwnerPlayerId() { return ownerPlayerId; }
    public BlockPos getBaseCenter() { return baseCenter != null ? baseCenter : blockPosition(); }
    public void setBaseCenter(BlockPos pos) { this.baseCenter = pos; }
    public int getBaseTier() { return baseTier; }
    public void addResource(int amount) { this.gatheredResources += amount; }
    public int getGatheredResources() { return gatheredResources; }
    public void consumeResourcesAndUpgrade(int cost) {
        this.gatheredResources = Math.max(0, this.gatheredResources - cost);
        this.baseTier++;
        sayNearbyBottom(20.0D, "sporecolonies.dialogue.base_upgraded", this.baseTier);
    }

    @Override
    public void tick() {
        super.tick();
        if (!infected) return;

        if (!level().isClientSide) {
            infectionTicks++;
            // Еле заметные редкие частицы прямо в точке укуса
            if (level() instanceof ServerLevel serverLevel && tickCount % 25 == 0) {
                double progress = (double) infectionTicks / INFECTION_DURATION_TICKS;
                // В самом начале частицы почти неуловимы, ближе к 24 мин чуть чаще
                if (random.nextDouble() < (0.20 + progress * 0.55)) {
                    double px = getX() + biteOffsetX;
                    double py = getY() + biteOffsetY;
                    double pz = getZ() + biteOffsetZ;
                    serverLevel.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, px, py, pz, 1, 0.02, 0.02, 0.02, 0.0);
                    if (progress > 0.65 && random.nextFloat() < 0.35F) {
                        serverLevel.sendParticles(ParticleTypes.MYCELIUM, px, py, pz, 1, 0.03, 0.03, 0.03, 0.0);
                    }
                }
            }
            if (infectionTicks >= INFECTION_DURATION_TICKS) {
                turnIntoInfected();
            }
        }
    }

    private void turnIntoInfected() {
        if (!(level() instanceof ServerLevel serverLevel)) return;
        sayNearbyBottom(24.0D, "sporecolonies.dialogue.turned");

        // Пытаемся создать моба из мода Fungal Infection: Spore, иначе — обычного зомби
        EntityType<?> sporeHuman = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation("spore", "infected_human"));
        Entity spawned = (sporeHuman != null ? sporeHuman : EntityType.ZOMBIE).create(serverLevel);
        if (spawned instanceof LivingEntity living) {
            living.moveTo(getX(), getY(), getZ(), getYRot(), getXRot());
            living.setHealth(living.getMaxHealth());
            serverLevel.addFreshEntity(living);
        } else {
            Zombie zombie = EntityType.ZOMBIE.create(serverLevel);
            if (zombie != null) {
                zombie.moveTo(getX(), getY(), getZ(), getYRot(), getXRot());
                serverLevel.addFreshEntity(zombie);
            }
        }
        discard();
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (level().isClientSide || hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.SUCCESS;
        }
        // Shift + ПКМ = осмотреть NPC на следы укуса
        if (player.isShiftKeyDown()) {
            if (infected && infectionTicks > (INFECTION_DURATION_TICKS / 6)) {
                sayBottom(player, "sporecolonies.dialogue.inspect_suspicious");
            } else {
                sayBottom(player, "sporecolonies.dialogue.inspect_clean");
            }
            return InteractionResult.CONSUME;
        }
        // Принять скитальца/выжившего, который попросился на базу
        if (askedToJoin && !recruited && getFaction() != Faction.MARAUDERS) {
            setRecruited(true, player);
            setBaseCenter(player.blockPosition());
            sayBottom(player, "sporecolonies.dialogue.accepted", getDisplayName().getString());
            return InteractionResult.CONSUME;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Infected", infected);
        tag.putInt("InfectionTicks", infectionTicks);
        tag.putDouble("BiteX", biteOffsetX);
        tag.putDouble("BiteY", biteOffsetY);
        tag.putDouble("BiteZ", biteOffsetZ);
        tag.putBoolean("Recruited", recruited);
        tag.putBoolean("AskedToJoin", askedToJoin);
        if (ownerPlayerId != null) tag.putUUID("OwnerPlayer", ownerPlayerId);
        if (baseCenter != null) tag.putLong("BaseCenter", baseCenter.asLong());
        tag.putInt("BaseTier", baseTier);
        tag.putInt("GatheredResources", gatheredResources);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        infected = tag.getBoolean("Infected");
        infectionTicks = tag.getInt("InfectionTicks");
        biteOffsetX = tag.getDouble("BiteX");
        biteOffsetY = tag.getDouble("BiteY");
        biteOffsetZ = tag.getDouble("BiteZ");
        recruited = tag.getBoolean("Recruited");
        askedToJoin = tag.getBoolean("AskedToJoin");
        if (tag.hasUUID("OwnerPlayer")) ownerPlayerId = tag.getUUID("OwnerPlayer");
        if (tag.contains("BaseCenter")) baseCenter = BlockPos.of(tag.getLong("BaseCenter"));
        baseTier = Math.max(1, tag.getInt("BaseTier"));
        gatheredResources = tag.getInt("GatheredResources");
    }

    public static boolean isSporeOrZombie(LivingEntity entity) {
        if (entity instanceof Zombie) return true;
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        return id != null && id.getNamespace().equals("spore");
    }
}
