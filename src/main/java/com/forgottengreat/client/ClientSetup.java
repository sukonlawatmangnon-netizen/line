package com.forgottengreat.client;

import com.forgottengreat.ForgottenGreat;
import com.forgottengreat.ModEntities;
import com.forgottengreat.ModItems;
import com.forgottengreat.client.model.ColossusModel;
import com.forgottengreat.client.model.GolemSheepModel;
import com.forgottengreat.client.model.GuardianSheepModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = ForgottenGreat.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(GolemSheepModel.LAYER, GolemSheepModel::createBodyLayer);
        e.registerLayerDefinition(GuardianSheepModel.LAYER, GuardianSheepModel::createBodyLayer);
        e.registerLayerDefinition(ColossusModel.LAYER, ColossusModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModEntities.GREY_SHEEP.get(), GreySheepRenderer::new);
        e.registerEntityRenderer(ModEntities.FORGOTTEN_ONE.get(), ForgottenOneRenderer::new);
        e.registerEntityRenderer(ModEntities.SPIRIT_SHEEP.get(), SpiritSheepRenderer::new);
        e.registerEntityRenderer(ModEntities.FX.get(), FxRenderer::new);
        e.registerEntityRenderer(ModEntities.CHOSEN_ARROW.get(), ChosenArrowRenderer::new);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers e) {
        for (String skin : e.getSkins()) {
            var r = e.getSkin(skin);
            if (r instanceof PlayerRenderer pr) pr.addLayer(new LegendAuraLayer(pr));
        }
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent e) {
        e.register(ClientEvents.ABILITY);
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            ItemProperties.register(ModItems.CHOSEN_BOW.get(), new ResourceLocation("pull"), (stack, level, entity, seed) ->
                    entity == null || entity.getUseItem() != stack ? 0F : (stack.getUseDuration() - entity.getUseItemRemainingTicks()) / 20F);
            ItemProperties.register(ModItems.CHOSEN_BOW.get(), new ResourceLocation("pulling"), (stack, level, entity, seed) ->
                    entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1F : 0F);
        });
    }
}
