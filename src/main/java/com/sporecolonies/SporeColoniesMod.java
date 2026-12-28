package com.sporecolonies;

import com.sporecolonies.entity.MarauderEntity;
import com.sporecolonies.entity.SurvivorEntity;
import com.sporecolonies.entity.TrenchBuilderEntity;
import com.sporecolonies.entity.WandererEntity;
import com.sporecolonies.events.ModEvents;
import com.sporecolonies.registry.ModEntities;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(SporeColoniesMod.MOD_ID)
public class SporeColoniesMod {
    public static final String MOD_ID = "sporecolonies";

    public SporeColoniesMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModEntities.ENTITIES.register(modEventBus);
        modEventBus.addListener(this::registerAttributes);
        MinecraftForge.EVENT_BUS.register(new ModEvents());
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.SURVIVOR.get(), SurvivorEntity.createAttributes().build());
        event.put(ModEntities.MARAUDER.get(), MarauderEntity.createAttributes().build());
        event.put(ModEntities.WANDERER.get(), WandererEntity.createAttributes().build());
        event.put(ModEntities.TRENCH_BUILDER.get(), TrenchBuilderEntity.createAttributes().build());
    }
}
