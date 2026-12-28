package com.sporecolonies.entity;

import com.sporecolonies.world.BlockDamageTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
    private BlockPos claimedHousePos = null;
    private int baseTier = 1;

    private int woodStock = 0;
    private int stoneStock = 0;
    private int brickStock = 0;
    private int dirtStock = 0;
    private boolean hasAxe = false;
    private boolean hasPickaxe = false;

    private WeaponType weaponType = WeaponType.NONE;

    protected HumanNpcEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public abstract Faction getFaction();

    public static AttributeSupplier.Builder createBaseAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 26.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.34D)
                .add(Attributes.ATTACK_DAMAGE, 4.0D)
                .add(Attributes.FOLLOW_RANGE, 36.0D);
    }

    public WeaponType getWeaponType() { return weaponType; }

    /** Выдаёт НАСТОЯЩЕЕ оружие из мода TaCZ (с откатом на ванильный арбалет/лук, если TaCZ не стоит). */
    public void setWeaponType(WeaponType type) {
        this.weaponType = type;
        Item taczGun = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "modern_kinetic_gun"));
        if (taczGun != null && taczGun != Items.AIR && type != WeaponType.NONE) {
            ItemStack stack = new ItemStack(taczGun);
            CompoundTag tag = stack.getOrCreateTag();
            switch (type) {
                case PISTOL -> {
                    tag.putString("GunId", "tacz:glock_17");
                    tag.putString("GunFireMode", "SEMI");
                    tag.putInt("GunCurrentAmmoCount", 17);
                    tag.putBoolean("HasBulletInBarrel", true);
                }
                case RIFLE -> {
                    tag.putString("GunId", "tacz:ak47");
                    tag.putString("GunFireMode", "AUTO");
                    tag.putInt("GunCurrentAmmoCount", 30);
                    tag.putBoolean("HasBulletInBarrel", true);
                }
                case SHOTGUN -> {
                    tag.putString("GunId", "tacz:m870");
                    tag.putString("GunFireMode", "SEMI");
                    tag.putInt("GunCurrentAmmoCount", 6);
                    tag.putBoolean("HasBulletInBarrel", true);
                }
                default -> {}
            }
            setItemSlot(EquipmentSlot.MAINHAND, stack);
        } else if (type == WeaponType.PISTOL) {
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
        } else if (type == WeaponType.RIFLE || type == WeaponType.SHOTGUN) {
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        }
    }

    /** Точная трассировка пули: реально пробивает доски и тонкий камень, оставляет трещины и гасится многослойной стеной. */
    public void fireWeaponAt(LivingEntity target) {
        if (!(level() instanceof ServerLevel serverLevel) || weaponType == WeaponType.NONE || target == null) return;

        Vec3 start = new Vec3(getX(), getEyeY() - 0.1, getZ());
        Vec3 baseDir = new Vec3(target.getX() - start.x, target.getEyeY() - start.y, target.getZ() - start.z).normalize();

        for (int p = 0; p < weaponType.pellets; p++) {
            float spread = weaponType == WeaponType.SHOTGUN ? 0.16F : (weaponType == WeaponType.PISTOL ? 0.05F : 0.03F);
            Vec3 dir = baseDir.add(
                    (random.nextDouble() - 0.5) * spread,
                    (random.nextDouble() - 0.5) * spread,
                    (random.nextDouble() - 0.5) * spread
            ).normalize();

            firePenetratingRay(serverLevel, this, start, dir, weaponType.damage, weaponType.penetrationPower, 36.0D);
        }

        this.swing(InteractionHand.MAIN_HAND);
        serverLevel.playSound(null, getX(), getY(), getZ(),
                weaponType == WeaponType.SHOTGUN ? SoundEvents.GENERIC_EXPLODE : SoundEvents.FIREWORK_ROCKET_BLAST,
                SoundSource.HOSTILE, weaponType == WeaponType.PISTOL ? 0.9F : 1.4F,
                weaponType == WeaponType.SHOTGUN ? 0.7F : 1.3F);
    }

    public static void firePenetratingRay(ServerLevel level, LivingEntity shooter, Vec3 start, Vec3 dir,
                                          float damage, int penetration, double maxDist) {
        int remainingPen = penetration;
        float currentDmg = damage;
        Set<BlockPos> hitBlocks = new HashSet<>();
        Set<Integer> hitEntities = new HashSet<>();

        double step = 0.3D;
        for (double d = 0.6D; d <= maxDist && remainingPen > 0; d += step) {
            Vec3 point = start.add(dir.scale(d));
            if ((int) (d / step) % 4 == 0) {
                level.sendParticles(ParticleTypes.SMOKE, point.x, point.y, point.z, 1, 0, 0, 0, 0);
            }

            // Проверка попадания в существ (даже за стеной из досок!)
            AABB box = new AABB(point, point).inflate(0.35D);
            List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, box,
                    e -> e != shooter && e.isAlive() && !hitEntities.contains(e.getId()));
            for (LivingEntity target : entities) {
                hitEntities.add(target.getId());
                target.hurt(level.damageSources().mobAttack(shooter), currentDmg);
                remainingPen--;
                currentDmg *= 0.65F;
                if (remainingPen <= 0) {
                    level.sendParticles(ParticleTypes.CRIT, point.x, point.y, point.z, 3, 0.05, 0.05, 0.05, 0.05);
                    return;
                }
            }

            // Проверка попадания в блок
            BlockPos bp = BlockPos.containing(point);
            if (!hitBlocks.contains(bp)) {
                BlockState state = level.getBlockState(bp);
                if (!state.isAir() && !state.getFluidState().isSource()) {
                    hitBlocks.add(bp.immutable());
                    BlockDamageTracker.damageBlock(level, bp, 1);
                    int cost = BlockDamageTracker.getPenetrationCost(state);
                    remainingPen -= cost;
                    currentDmg *= 0.62F;
                    if (remainingPen <= 0) {
                        level.sendParticles(ParticleTypes.CRIT, point.x, point.y, point.z, 3, 0.05, 0.05, 0.05, 0.05);
                        return;
                    }
                }
            }
        }
    }

    // --- Ресурсы и инструменты ---
    public int getWoodStock() { return woodStock; }
    public int getStoneStock() { return stoneStock; }
    public int getBrickStock() { return brickStock; }
    public int getDirtStock() { return dirtStock; }

    public void addWood(int n) {
        woodStock += n;
        if (!hasAxe && woodStock >= 3) {
            woodStock -= 2;
            hasAxe = true;
            sayNearbyBottom(12.0D, "sporecolonies.dialogue.crafted_tool", getDisplayName().getString());
        }
    }
    public void addStone(int n) {
        stoneStock += n;
        if (!hasPickaxe && stoneStock >= 3) {
            stoneStock -= 2;
            hasPickaxe = true;
            sayNearbyBottom(12.0D, "sporecolonies.dialogue.crafted_tool", getDisplayName().getString());
        }
    }
    public void addBrick(int n) { brickStock += n; }
    public void addDirt(int n) { dirtStock += n; }

    public boolean consumeWood(int n) {
        if (woodStock >= n) { woodStock -= n; return true; }
        return false;
    }
    public boolean consumeStone(int n) {
        if (stoneStock >= n) { stoneStock -= n; return true; }
        return false;
    }
    public boolean consumeBrick(int n) {
        if (brickStock >= n) { brickStock -= n; return true; }
        return false;
    }
    public boolean consumeDirt(int n) {
        if (dirtStock >= n) { dirtStock -= n; return true; }
        return false;
    }
    public boolean hasAxe() { return hasAxe; }
    public boolean hasPickaxe() { return hasPickaxe; }

    public BlockPos getClaimedHousePos() { return claimedHousePos; }
    public void setClaimedHousePos(BlockPos pos) { this.claimedHousePos = pos; }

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
    public void incrementBaseTier() {
        this.baseTier++;
        sayNearbyBottom(20.0D, "sporecolonies.dialogue.base_upgraded", this.baseTier);
    }

    @Override
    public void tick() {
        super.tick();
        if (!infected || level().isClientSide) return;

        infectionTicks++;
        if (level() instanceof ServerLevel serverLevel && tickCount % 25 == 0) {
            double progress = (double) infectionTicks / INFECTION_DURATION_TICKS;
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

    private void turnIntoInfected() {
        if (!(level() instanceof ServerLevel serverLevel)) return;
        sayNearbyBottom(24.0D, "sporecolonies.dialogue.turned");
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
        if (player.isShiftKeyDown()) {
            if (infected && infectionTicks > (INFECTION_DURATION_TICKS / 6)) {
                sayBottom(player, "sporecolonies.dialogue.inspect_suspicious");
            } else {
                sayBottom(player, "sporecolonies.dialogue.inspect_clean");
            }
            return InteractionResult.CONSUME;
        }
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
        if (claimedHousePos != null) tag.putLong("ClaimedHouse", claimedHousePos.asLong());
        tag.putInt("BaseTier", baseTier);
        tag.putInt("WoodStock", woodStock);
        tag.putInt("StoneStock", stoneStock);
        tag.putInt("BrickStock", brickStock);
        tag.putInt("DirtStock", dirtStock);
        tag.putBoolean("HasAxe", hasAxe);
        tag.putBoolean("HasPickaxe", hasPickaxe);
        tag.putString("WeaponType", weaponType.name());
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
        if (tag.contains("ClaimedHouse")) claimedHousePos = BlockPos.of(tag.getLong("ClaimedHouse"));
        baseTier = Math.max(1, tag.getInt("BaseTier"));
        woodStock = tag.getInt("WoodStock");
        stoneStock = tag.getInt("StoneStock");
        brickStock = tag.getInt("BrickStock");
        dirtStock = tag.getInt("DirtStock");
        hasAxe = tag.getBoolean("HasAxe");
        hasPickaxe = tag.getBoolean("HasPickaxe");
        if (tag.contains("WeaponType")) {
            try { setWeaponType(WeaponType.valueOf(tag.getString("WeaponType"))); } catch (Exception ignored) {}
        }
    }

    public static boolean isSporeOrZombie(LivingEntity entity) {
        if (entity instanceof Zombie) return true;
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        return id != null && id.getNamespace().equals("spore");
    }
}
