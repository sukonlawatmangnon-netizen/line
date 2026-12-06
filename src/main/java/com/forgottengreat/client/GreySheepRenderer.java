package com.forgottengreat.client;

import com.forgottengreat.ForgottenGreat;
import com.forgottengreat.entity.GreySheepEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SheepRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Sheep;

/** The grey sheep: vanilla sheep model with a darker skin and a fancy two-line name tag. */
public class GreySheepRenderer extends SheepRenderer {
    private static final ResourceLocation TEX = new ResourceLocation(ForgottenGreat.MODID, "textures/entity/grey_sheep.png");

    public GreySheepRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public ResourceLocation getTextureLocation(Sheep s) {
        return TEX;
    }

    @Override
    protected void renderNameTag(Sheep e, Component name, PoseStack ps, MultiBufferSource buf, int light) {
        Component decorated = Component.literal("§8✦ ").append(name).append(Component.literal(" §8✦"));
        super.renderNameTag(e, decorated, ps, buf, light);
        if (e instanceof GreySheepEntity g) {
            int k = Math.min(10, g.getKills());
            String hearts = "§c" + "♥".repeat(Math.max(0, 10 - k)) + "§8" + "♥".repeat(k);
            ps.pushPose();
            ps.translate(0, 0.30, 0);
            super.renderNameTag(e, Component.literal(hearts), ps, buf, light);
            ps.popPose();
        }
    }
}
