package com.forgottengreat.client;

import com.forgottengreat.entity.FxEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public class FxRenderer extends EntityRenderer<FxEntity> {
    public FxRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public ResourceLocation getTextureLocation(FxEntity e) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public boolean shouldRender(FxEntity e, net.minecraft.client.renderer.culling.Frustum f, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(FxEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        VertexConsumer vc = buf.getBuffer(RenderType.lightning());
        float[] c = FxGeo.rgb(e.color());
        float R = e.radius();
        float age = e.tickCount + pt;
        float life = e.life();
        float f = Mth.clamp(age / life, 0F, 1F);
        ps.pushPose();
        Matrix4f m = ps.last().pose();
        switch (e.kind()) {
            case FxEntity.RING -> {
                float r = R * f;
                float fade = (1F - f) * (1F - f) * 0.9F + 0.05F;
                FxGeo.wall(vc, m, r, 0.02F, 1.5F, c[0], c[1], c[2], fade, 0F, 48);
                FxGeo.wall(vc, m, r * 0.985F, 0.02F, 0.7F, 1F, 1F, 1F, fade * 0.8F, 0F, 48);
                FxGeo.ring(vc, m, Math.max(0F, r - 2.2F), r + 0.3F, 0.06F, c[0], c[1], c[2], 0F, fade * 0.55F, 48);
            }
            case FxEntity.PILLAR -> {
                int delay = e.delay();
                if (age < delay) {
                    float k = age / delay;
                    float pulse = 0.5F + 0.5F * Mth.sin(age * 0.8F);
                    FxGeo.disc(vc, m, R, 0.06F, c[0], c[1], c[2], 0.10F + 0.25F * k, 0.25F + 0.35F * k * pulse, 28);
                    FxGeo.ring(vc, m, R * 0.92F, R, 0.07F, 1F, 1F, 1F, 0.7F, 0.7F, 28);
                    FxGeo.ring(vc, m, 0F, R * k, 0.07F, c[0], c[1], c[2], 0.5F, 0.15F, 28);
                } else {
                    float k = (age - delay) / Math.max(1F, life - delay);
                    float rad = R * (1F - k * 0.55F);
                    float a = 0.95F * (1F - k * k);
                    FxGeo.taper(vc, m, rad, rad * 0.55F, 0F, 70F, c[0], c[1], c[2], a, 0.0F, 24);
                    FxGeo.taper(vc, m, rad * 0.5F, rad * 0.3F, 0F, 70F, 1F, 1F, 1F, a, 0.0F, 18);
                    FxGeo.disc(vc, m, rad * 2F, 0.08F, c[0], c[1], c[2], a, 0F, 28);
                    if (k < 0.3F) FxGeo.sphere(vc, m, R * (0.6F + k * 4F), 1F, 1F, 1F, 0.5F * (1F - k * 3F), 8, 14);
                }
            }
            case FxEntity.ORB -> {
                ps.mulPose(Axis.YP.rotationDegrees(age * 25F));
                Matrix4f m2 = ps.last().pose();
                FxGeo.sphere(vc, m2, R * 0.35F, 1F, 1F, 1F, 0.95F, 6, 10);
                FxGeo.sphere(vc, m2, R * 0.65F, c[0], c[1], c[2], 0.55F, 8, 12);
                FxGeo.sphere(vc, m2, R * 1.0F, c[0], c[1], c[2], 0.22F, 8, 14);
                FxGeo.ring(vc, m2, R * 0.9F, R * 1.35F, 0F, c[0], c[1], c[2], 0.5F, 0F, 16);
            }
            case FxEntity.DOME -> {
                float fadeIn = Mth.clamp(age / 25F, 0F, 1F);
                float fadeOut = Mth.clamp((life - age) / 25F, 0F, 1F);
                float k = Math.min(fadeIn, fadeOut);
                ps.mulPose(Axis.YP.rotationDegrees(age * 0.4F));
                Matrix4f m2 = ps.last().pose();
                FxGeo.sphere(vc, m2, R * fadeIn, c[0], c[1], c[2], 0.10F * k, 16, 32);
                FxGeo.sphere(vc, m2, R * 0.97F * fadeIn, 0.4F, 0.1F, 0.7F, 0.07F * k, 12, 24);
                FxGeo.wall(vc, m2, R, 0F, 6F, c[0], c[1], c[2], 0.75F * k, 0F, 64);
                FxGeo.wall(vc, m2, R, 0F, 2F, 1F, 1F, 1F, 0.5F * k, 0F, 64);
                FxGeo.ring(vc, m2, R - 3F, R, 0.05F, c[0], c[1], c[2], 0F, 0.5F * k, 64);
                // void runes drifting on the dome boundary
                for (int i = 0; i < 12; i++) {
                    float a = (float) (i * Math.PI / 6 + age * 0.01F);
                    float hh = 3F + 4F * Mth.sin(age * 0.05F + i);
                    FxGeo.quad(vc, m2, Mth.cos(a) * (R - 0.1F), hh, Mth.sin(a) * (R - 0.1F), 0.8F * k,
                            Mth.cos(a + 0.05F) * (R - 0.1F), hh, Mth.sin(a + 0.05F) * (R - 0.1F), 0.8F * k,
                            Mth.cos(a + 0.05F) * (R - 0.1F), hh + 3F, Mth.sin(a + 0.05F) * (R - 0.1F), 0.1F * k,
                            Mth.cos(a) * (R - 0.1F), hh + 3F, Mth.sin(a) * (R - 0.1F), 0.1F * k, 1F, 0.8F, 1F);
                }
            }
            case FxEntity.FLASH -> {
                float ease = 1F - (1F - f) * (1F - f);
                float rr = R * (0.25F + 0.75F * ease);
                float a = (1F - f);
                FxGeo.sphere(vc, m, rr * 0.5F, 1F, 1F, 1F, a, 8, 14);
                FxGeo.sphere(vc, m, rr, c[0], c[1], c[2], a * 0.55F, 10, 18);
                FxGeo.sphere(vc, m, rr * 1.25F, c[0], c[1], c[2], a * 0.2F, 10, 18);
                FxGeo.ring(vc, m, rr * 0.9F, rr * 1.8F, 0F, c[0], c[1], c[2], a * 0.5F, 0F, 32);
            }
            case FxEntity.WAVE -> {
                float r = 3F + (R - 3F) * f;
                float fade = 0.75F * (1F - 0.6F * f);
                FxGeo.wall(vc, m, r, 0F, 17F, c[0], c[1], c[2], fade, 0.0F, 72);
                FxGeo.wall(vc, m, r - 0.6F, 0F, 9F, 1F, 1F, 1F, fade, 0.0F, 72);
                FxGeo.wall(vc, m, r - 3F, 0F, 12F, c[0], c[1], c[2], fade * 0.35F, 0.0F, 72);
                FxGeo.ring(vc, m, r - 6F, r + 1F, 0.08F, c[0], c[1], c[2], 0F, fade * 0.8F, 72);
            }
            case FxEntity.CHARGE -> {
                float shrink = 1F - f;
                float a = 0.15F + 0.5F * f;
                float rr = R * shrink + 0.6F;
                FxGeo.sphere(vc, m, rr * 0.25F + R * 0.04F * f, 1F, 1F, 1F, 0.35F + 0.6F * f, 8, 14);
                FxGeo.sphere(vc, m, rr, c[0], c[1], c[2], a * 0.45F, 12, 24);
                for (int i = 0; i < 3; i++) {
                    ps.pushPose();
                    ps.mulPose(Axis.YP.rotationDegrees(age * (6F + i * 4F) + i * 60F));
                    ps.mulPose(Axis.XP.rotationDegrees(60F * i + 20F));
                    Matrix4f m2 = ps.last().pose();
                    FxGeo.ring(vc, m2, rr * 0.92F, rr * 1.04F, 0F, c[0], c[1], c[2], 0.8F, 0.8F, 40);
                    ps.popPose();
                }
            }
            case FxEntity.BEAM -> {
                ps.mulPose(Axis.YP.rotationDegrees(-e.getYRot()));
                ps.mulPose(Axis.XP.rotationDegrees(e.getXRot()));
                Matrix4f m2 = ps.last().pose();
                if (e.color() == 0xFF3030) {
                    // dash lane telegraph
                    float pulse = 0.4F + 0.4F * Mth.sin(age * 1.2F);
                    FxGeo.quad(vc, m2, -1.6F, 0.05F, 0F, pulse, 1.6F, 0.05F, 0F, pulse, 1.6F, 0.05F, R, 0.05F, -1.6F, 0.05F, R, 0.05F, 1F, 0.15F, 0.1F);
                } else {
                    float w = (1F - f);
                    float thick = 0.55F + 0.9F * Mth.sin(Mth.clamp(f * 3.1415F, 0F, 3.1415F));
                    float a = 0.9F * w;
                    FxGeo.beam(vc, m2, R, thick * 1.8F, c[0], c[1], c[2], a * 0.5F, a * 0.15F, 10);
                    FxGeo.beam(vc, m2, R, thick, c[0], c[1], c[2], a * 0.9F, a * 0.3F, 10);
                    FxGeo.beam(vc, m2, R, thick * 0.45F, 1F, 1F, 1F, a, a * 0.5F, 8);
                }
            }
            case FxEntity.TELEGRAPH -> {
                float pulse = 0.5F + 0.5F * Mth.sin(age * 0.6F);
                FxGeo.disc(vc, m, R, 0.06F, c[0], c[1], c[2], 0.15F, 0.3F + 0.3F * pulse, 28);
                FxGeo.ring(vc, m, R * 0.93F, R, 0.07F, 1F, 1F, 1F, 0.7F, 0.7F, 28);
            }
            default -> { }
        }
        ps.popPose();
    }
}
