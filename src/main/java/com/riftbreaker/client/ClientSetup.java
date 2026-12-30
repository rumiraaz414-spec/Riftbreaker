package com.riftbreaker.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.riftbreaker.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Riftbreaker.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {}

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModContent.VARIANT.get(), VariantRenderer::new);
        event.registerEntityRenderer(ModContent.HUNTER.get(), c -> new Simple<HunterEntity>(c, "mva_hunter", 1.0F));
        event.registerEntityRenderer(ModContent.GOD.get(), c -> new Simple<GodVariantEntity>(c, "god_variant", 1.5F));
    }

    private static class Simple<T extends Mob> extends HumanoidMobRenderer<T, HumanoidModel<T>> {
        private final ResourceLocation texture;
        private final float size;

        Simple(EntityRendererProvider.Context c, String name, float size) {
            super(c, new HumanoidModel<>(c.bakeLayer(ModelLayers.PLAYER)), 0.5F);
            this.texture = new ResourceLocation(Riftbreaker.MODID, "textures/entity/" + name + ".png");
            this.size = size;
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return texture;
        }

        @Override
        protected void scale(T entity, PoseStack pose, float partial) {
            pose.scale(size, size, size);
        }
    }

    private static class VariantRenderer extends HumanoidMobRenderer<VariantEntity, HumanoidModel<VariantEntity>> {
        VariantRenderer(EntityRendererProvider.Context c) {
            super(c, new HumanoidModel<>(c.bakeLayer(ModelLayers.PLAYER)), 0.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(VariantEntity entity) {
            ClientPacketListener net = Minecraft.getInstance().getConnection();
            PlayerInfo info = net == null ? null : net.getPlayerInfo(entity.skin());
            return info != null ? info.getSkinLocation() : DefaultPlayerSkin.getDefaultSkin(entity.skin());
        }
    }
}
