package com.sporecolonies.registry;

import com.sporecolonies.SporeColoniesMod;
import com.sporecolonies.entity.BulletEntity;
import com.sporecolonies.entity.MarauderEntity;
import com.sporecolonies.entity.SurvivorEntity;
import com.sporecolonies.entity.TrenchBuilderEntity;
import com.sporecolonies.entity.WandererEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, SporeColoniesMod.MOD_ID);

    public static final RegistryObject<EntityType<SurvivorEntity>> SURVIVOR =
            ENTITIES.register("survivor", () -> EntityType.Builder.of(SurvivorEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F).build("survivor"));

    public static final RegistryObject<EntityType<MarauderEntity>> MARAUDER =
            ENTITIES.register("marauder", () -> EntityType.Builder.of(MarauderEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).build("marauder"));

    public static final RegistryObject<EntityType<WandererEntity>> WANDERER =
            ENTITIES.register("wanderer", () -> EntityType.Builder.of(WandererEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F).build("wanderer"));

    public static final RegistryObject<EntityType<TrenchBuilderEntity>> TRENCH_BUILDER =
            ENTITIES.register("trench_builder", () -> EntityType.Builder.of(TrenchBuilderEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F).build("trench_builder"));

    public static final RegistryObject<EntityType<BulletEntity>> BULLET =
            ENTITIES.register("bullet", () -> EntityType.Builder.<BulletEntity>of(BulletEntity::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F).clientTrackingRange(64).updateInterval(1).build("bullet"));
}
