package com.sporecolonies.entity;

import com.sporecolonies.ai.MarauderDemandTributeGoal;
import com.sporecolonies.ai.RaidForeignChestGoal;
import com.sporecolonies.ai.RangedGunAttackGoal;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public class MarauderEntity extends HumanNpcEntity {
    private boolean demanding = false;
    private boolean paid = false;
    private boolean hostileToPlayer = false;
    private Item demandedItem = Items.IRON_INGOT;
    private int demandedCount = 2;

    public MarauderEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setWeaponType(this.random.nextBoolean() ? WeaponType.RIFLE : WeaponType.SHOTGUN);
        setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
    }

    @Override
    public Faction getFaction() {
        return Faction.MARAUDERS;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return HumanNpcEntity.createBaseAttributes()
                .add(Attributes.MAX_HEALTH, 36.0D)
                .add(Attributes.ARMOR, 12.0D)
                .add(Attributes.ATTACK_DAMAGE, 6.0D);
    }

    public boolean isDemanding() { return demanding; }
    public void setDemanding(boolean demanding) { this.demanding = demanding; }
    public boolean isPaid() { return paid; }
    public void setPaid(boolean paid) { this.paid = paid; }
    public boolean isHostileToPlayer() { return hostileToPlayer; }
    public void setHostileToPlayer(boolean hostile) { this.hostileToPlayer = hostile; }
    public Item getDemandedItem() { return demandedItem; }
    public int getDemandedCount() { return demandedCount; }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MarauderDemandTributeGoal(this));
        this.goalSelector.addGoal(2, new RangedGunAttackGoal(this));
        this.goalSelector.addGoal(3, new RaidForeignChestGoal(this, 14));
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.9D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, p -> hostileToPlayer));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, SurvivorEntity.class, true));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Villager.class, true));
        this.targetSelector.addGoal(5, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, HumanNpcEntity::isSporeOrZombie));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide && hand == InteractionHand.MAIN_HAND && demanding && !paid) {
            ItemStack held = player.getItemInHand(hand);
            if (held.is(demandedItem) && held.getCount() >= demandedCount) {
                held.shrink(demandedCount);
                this.paid = true;
                this.demanding = false;
                this.hostileToPlayer = false;
                this.setTarget(null);
                sayBottom(player, "sporecolonies.dialogue.marauder_paid");
                return InteractionResult.CONSUME;
            }
        }
        return super.mobInteract(player, hand);
    }
}
