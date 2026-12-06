package com.forgottengreat.client;

import com.forgottengreat.entity.ChosenArrowEntity;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class ChosenArrowRenderer extends ArrowRenderer<ChosenArrowEntity> {
    private static final ResourceLocation TEX = new ResourceLocation("textures/entity/projectiles/spectral_arrow.png");

    public ChosenArrowRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public ResourceLocation getTextureLocation(ChosenArrowEntity e) {
        return TEX;
    }
}
