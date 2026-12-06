package com.forgottengreat.client;

import com.forgottengreat.item.SetBonus;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** Holographic wings + halo for the Armor of the Future, golden crown + pauldron light for the Hero armor. */
public class LegendAuraLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public LegendAuraLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buf, int light, AbstractClientPlayer p, float limb, float amount,
                       float pt, float age, float yaw, float pitch) {
        boolean fut = SetBonus.wearsFull(p, true);
        boolean hero = !fut && SetBonus.wearsFull(p, false);
        if (!fut && !hero) return;
        if (p.isInvisible()) return;
        VertexConsumer vc = buf.getBuffer(RenderType.lightning());
        ps.pushPose();
        float sneak = p.isCrouching() ? 0.2F : 0F;
        Matrix4f m = ps.last().pose();
        if (fut) {
            float flap = p.getAbilities().flying ? 0.55F * Mth.sin(age * 0.35F) : 0.18F * Mth.sin(age * 0.12F);
            for (int s = -1; s <= 1; s += 2) {
                for (int i = 0; i < 6; i++) {
                    float a = 0.25F + i * 0.25F + flap;
                    float len = 0.55F + 0.28F * (i == 2 || i == 3 ? 1.6F : 1F) + i * 0.02F;
                    float rx = s * 0.12F, ry = 0.15F + sneak, rz = 0.2F;
                    float tx = s * (0.15F + Mth.cos(a) * len), ty = ry - Mth.sin(a) * len * 1.05F + 0.35F, tz = 0.36F + i * 0.025F;
                    float w = 0.05F + i * 0.008F;
                    FxGeo.quad(vc, m, rx, ry, rz, 0.85F, rx, ry + 0.07F, rz, 0.85F, tx, ty + w, tz, 0.0F, tx, ty - w, tz, 0.0F, 0.35F, 0.9F, 1F);
                    FxGeo.quad(vc, m, rx, ry, rz, 0.5F, rx, ry + 0.03F, rz, 0.5F, tx * 0.8F, ty * 0.8F + 0.02F, tz, 0.0F, tx * 0.8F, ty * 0.8F - 0.02F, tz, 0.0F, 1F, 1F, 1F);
                }
            }
            ps.pushPose();
            ps.translate(0, -0.62F + sneak * 0.5F, 0);
            ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(age * 4F));
            Matrix4f m2 = ps.last().pose();
            FxGeo.ring(vc, m2, 0.30F, 0.36F, 0, 0.4F, 0.95F, 1F, 0.9F, 0.9F, 24);
            FxGeo.ring(vc, m2, 0.40F, 0.42F, 0, 1F, 1F, 1F, 0.5F, 0.5F, 24);
            ps.popPose();
        } else {
            ps.pushPose();
            ps.translate(0, -0.6F + sneak * 0.5F, 0.02F);
            ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(age * 2F));
            Matrix4f m2 = ps.last().pose();
            FxGeo.ring(vc, m2, 0.30F, 0.37F, 0, 1F, 0.8F, 0.25F, 0.95F, 0.95F, 24);
            for (int i = 0; i < 6; i++) {
                float a = (float) (i * Math.PI / 3);
                FxGeo.quad(vc, m2, Mth.cos(a) * 0.3F, 0, Mth.sin(a) * 0.3F, 0.9F, Mth.cos(a + 0.3F) * 0.3F, 0, Mth.sin(a + 0.3F) * 0.3F, 0.9F,
                        Mth.cos(a + 0.15F) * 0.3F, -0.25F, Mth.sin(a + 0.15F) * 0.3F, 0F, Mth.cos(a + 0.15F) * 0.3F, -0.25F, Mth.sin(a + 0.15F) * 0.3F, 0F, 1F, 0.85F, 0.3F);
            }
            ps.popPose();
            for (int s = -1; s <= 1; s += 2) {
                ps.pushPose();
                ps.translate(s * 0.36F, 0.12F + sneak, 0);
                Matrix4f m3 = ps.last().pose();
                FxGeo.sphere(vc, m3, 0.1F, 1F, 0.95F, 0.7F, 0.9F, 5, 8);
                FxGeo.sphere(vc, m3, 0.2F, 1F, 0.75F, 0.2F, 0.3F, 6, 10);
                ps.popPose();
            }
        }
        ps.popPose();
    }
}
