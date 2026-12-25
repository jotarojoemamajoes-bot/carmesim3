package com.carmesim;

import com.carmesim.entity.CarmesimMob;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Carmesim.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientSetup {
    private static class Renderer<T extends CarmesimMob> extends HumanoidMobRenderer<T, PlayerModel<T>> {
        Renderer(EntityRendererProvider.Context context) {
            super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
            addLayer(new KaguneLayer<>(this));
            addLayer(new LimbRender<>(this));
        }

        @Override
        public void render(T mob, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            // o modelo é compartilhado entre mobs: restaura antes de esconder
            getModel().setAllVisible(true);
            LimbRender.hide(getModel(), mob.getId());
            super.render(mob, yaw, partial, pose, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(T mob) {
            return new ResourceLocation(Carmesim.ID, "textures/entity/" + mob.skin() + ".png");
        }
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(ClientAnims::setup);
    }

    @SubscribeEvent
    public static void playerLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new KaguneLayer<>(renderer));
                renderer.addLayer(new LimbRender<>(renderer));
            }
        }
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.GHOUL.get(), Renderer::new);
        event.registerEntityRenderer(ModEntities.HUMAN.get(), Renderer::new);
        event.registerEntityRenderer(ModEntities.CCG.get(), Renderer::new);
        event.registerEntityRenderer(ModEntities.WAITER.get(), Renderer::new);
        event.registerEntityRenderer(ModEntities.TRAINER.get(), Renderer::new);
        event.registerEntityRenderer(ModEntities.MASKER.get(), Renderer::new);
        event.registerEntityRenderer(ModEntities.DOCTOR.get(), Renderer::new);
        event.registerEntityRenderer(ModEntities.MERCHANT.get(), Renderer::new);
    }
}
