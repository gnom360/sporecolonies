package com.sporecolonies.client;

import com.sporecolonies.SporeColoniesMod;
import com.sporecolonies.entity.BulletEntity;
import com.sporecolonies.entity.Faction;
import com.sporecolonies.entity.HumanNpcEntity;
import com.sporecolonies.entity.TrenchBuilderEntity;
import com.sporecolonies.registry.ModEntities;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SporeColoniesMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientEvents {

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.SURVIVOR.get(), HumanNpcRenderer::new);
        event.registerEntityRenderer(ModEntities.MARAUDER.get(), HumanNpcRenderer::new);
        event.registerEntityRenderer(ModEntities.WANDERER.get(), HumanNpcRenderer::new);
        event.registerEntityRenderer(ModEntities.TRENCH_BUILDER.get(), HumanNpcRenderer::new);
        event.registerEntityRenderer(ModEntities.BULLET.get(), BulletRenderer::new);
    }

    public static class HumanNpcRenderer extends HumanoidMobRenderer<HumanNpcEntity, PlayerModel<HumanNpcEntity>> {
        private static final ResourceLocation SURVIVOR_TEX = new ResourceLocation("minecraft", "textures/entity/player/wide/steve.png");
        private static final ResourceLocation MARAUDER_TEX = new ResourceLocation("minecraft", "textures/entity/player/wide/kai.png");
        private static final ResourceLocation WANDERER_TEX = new ResourceLocation("minecraft", "textures/entity/player/wide/sunny.png");
        private static final ResourceLocation TRENCH_TEX = new ResourceLocation("minecraft", "textures/entity/player/wide/makena.png");

        public HumanNpcRenderer(EntityRendererProvider.Context context) {
            super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
            this.addLayer(new HumanoidArmorLayer<>(
                    this,
                    new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                    new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                    context.getModelManager()
            ));
        }

        @Override
        public ResourceLocation getTextureLocation(HumanNpcEntity entity) {
            if (entity instanceof TrenchBuilderEntity) return TRENCH_TEX;
            if (entity.getFaction() == Faction.MARAUDERS) return MARAUDER_TEX;
            if (entity.getFaction() == Faction.WANDERERS) return WANDERER_TEX;
            return SURVIVOR_TEX;
        }
    }

    public static class BulletRenderer extends EntityRenderer<BulletEntity> {
        public BulletRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(BulletEntity entity) {
            return new ResourceLocation("minecraft", "textures/item/iron_nugget.png");
        }
    }
}
