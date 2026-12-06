package com.forgottengreat.client;

import com.forgottengreat.ForgottenGreat;
import com.forgottengreat.entity.SpiritSheepEntity;
import net.minecraft.client.model.SheepModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public class SpiritSheepRenderer extends MobRenderer<SpiritSheepEntity, SheepModel<SpiritSheepEntity>> {
    private static final ResourceLocation TEX = new ResourceLocation(ForgottenGreat.MODID, "textures/entity/spirit_sheep.png");

    public SpiritSheepRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SheepModel<>(ctx.bakeLayer(ModelLayers.SHEEP)), 0.4F);
    }

    @Override public ResourceLocation getTextureLocation(SpiritSheepEntity e) { return TEX; }

    @Nullable
    @Override
    protected RenderType getRenderType(SpiritSheepEntity e, boolean body, boolean translucent, boolean glowing) {
        return RenderType.entityTranslucentEmissive(TEX);
    }
}
