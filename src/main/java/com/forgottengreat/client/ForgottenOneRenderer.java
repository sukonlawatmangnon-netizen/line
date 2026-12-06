package com.forgottengreat.client;

import com.forgottengreat.ForgottenGreat;
import com.forgottengreat.client.model.ColossusModel;
import com.forgottengreat.client.model.GolemSheepModel;
import com.forgottengreat.client.model.GuardianSheepModel;
import com.forgottengreat.entity.ForgottenOneEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public class ForgottenOneRenderer extends MobRenderer<ForgottenOneEntity, EntityModel<ForgottenOneEntity>> {
    private static final ResourceLocation[] TEX = {
            new ResourceLocation(ForgottenGreat.MODID, "textures/entity/forgotten_1.png"),
            new ResourceLocation(ForgottenGreat.MODID, "textures/entity/forgotten_2.png"),
            new ResourceLocation(ForgottenGreat.MODID, "textures/entity/forgotten_3.png")};
    private static final ResourceLocation[] GLOW = {
            new ResourceLocation(ForgottenGreat.MODID, "textures/entity/forgotten_1_glow.png"),
            new ResourceLocation(ForgottenGreat.MODID, "textures/entity/forgotten_2_glow.png"),
            new ResourceLocation(ForgottenGreat.MODID, "textures/entity/forgotten_3_glow.png")};
    private static final float[] SCALE = {1.0F, 3.6F, 3.0F};

    private final EntityModel<ForgottenOneEntity>[] models;

    @SuppressWarnings("unchecked")
    public ForgottenOneRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new GolemSheepModel(ctx.bakeLayer(GolemSheepModel.LAYER)), 1.6F);
        models = new EntityModel[]{this.model, new GuardianSheepModel(ctx.bakeLayer(GuardianSheepModel.LAYER)),
                new ColossusModel(ctx.bakeLayer(ColossusModel.LAYER))};
        this.addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack ps, MultiBufferSource buf, int light, ForgottenOneEntity e, float limb, float amount,
                               float pt, float age, float yaw, float pitch) {
                if (e.isInvisible()) return;
                int p = Mth.clamp(e.getPhase(), 1, 3) - 1;
                float pulse = 0.75F + 0.25F * Mth.sin(age * 0.2F);
                VertexConsumer vc = buf.getBuffer(RenderType.eyes(GLOW[p]));
                getParentModel().renderToBuffer(ps, vc, 15728640, OverlayTexture.NO_OVERLAY, pulse, pulse, pulse, 1F);
            }
        });
    }

    private static int idx(ForgottenOneEntity e) { return Mth.clamp(e.getPhase(), 1, 3) - 1; }

    @Override public ResourceLocation getTextureLocation(ForgottenOneEntity e) { return TEX[idx(e)]; }
    @Override protected float getFlipDegrees(ForgottenOneEntity e) { return 0F; }
    @Override protected boolean shouldShowName(ForgottenOneEntity e) { return false; }

    @Override
    protected float getWhiteOverlayProgress(ForgottenOneEntity e, float pt) {
        if (e.getTransformTicks() > 0) return Mth.clamp(0.35F + 0.35F * Mth.sin((e.tickCount + pt) * 0.7F), 0F, 1F);
        return 0F;
    }

    @Override
    protected void scale(ForgottenOneEntity e, PoseStack ps, float pt) {
        float s = SCALE[idx(e)];
        float sink = 0F;
        if (e.getIntro() > 0) sink = Mth.clamp((e.getIntro() - pt) / 90F, 0F, 1F) * 3.0F * s;
        if (e.deathTime > 0) {
            float k = (e.deathTime + pt) / 230F;
            sink += k * 1.8F * s;
            ps.translate((e.getRandom().nextFloat() - 0.5F) * 0.1F * s * k, 0, (e.getRandom().nextFloat() - 0.5F) * 0.1F * s * k);
        }
        // shaking from stomps / transformation
        if (e.getShake() > 0) {
            float a = Math.min(1F, e.getShake() / 30F) * 0.04F * s;
            ps.translate(Mth.sin((e.tickCount + pt) * 7.3F) * a, 0, Mth.cos((e.tickCount + pt) * 6.1F) * a);
        }
        ps.translate(0, sink, 0);
        ps.scale(s, s, s);
    }

    @Override
    public void render(ForgottenOneEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        this.model = models[idx(e)];
        this.shadowRadius = 1.6F * SCALE[idx(e)];
        super.render(e, yaw, pt, ps, buf, light);
        renderAura(e, pt, ps, buf);
    }

    private void renderAura(ForgottenOneEntity e, float pt, PoseStack ps, MultiBufferSource buf) {
        VertexConsumer vc = buf.getBuffer(RenderType.lightning());
        float age = e.tickCount + pt;
        int p = e.getPhase();
        float aura = Mth.clamp(e.getAura(), 0F, 1F);
        float tf = e.getTransformTicks() > 0 ? 1F : 0F;
        float A = 0.5F + aura * 0.9F + tf;
        ps.pushPose();
        Matrix4f m = ps.last().pose();
        float yawRad = -e.yBodyRot;
        if (p == 1) {
            float[] c = {1F, 0.78F, 0.3F};
            float h = 3.0F;
            FxGeo.sphere(vc, m, 2.4F, c[0], c[1], c[2], 0.05F * A, 8, 14);
            FxGeo.ring(vc, m, 1.6F, 2.2F, 0.05F, c[0], c[1], c[2], 0.0F, 0.35F * A, 28);
            ps.pushPose();
            ps.translate(0, h + 0.7F, 0);
            ps.mulPose(Axis.YP.rotationDegrees(age * 3F));
            Matrix4f m2 = ps.last().pose();
            FxGeo.ring(vc, m2, 0.6F, 0.7F, 0, c[0], c[1], c[2], 0.9F, 0.9F, 24);
            ps.popPose();
        } else if (p == 2) {
            float[] c = {0.35F, 0.85F, 1F};
            float h = 11F;
            FxGeo.sphere(vc, m, 9.5F, c[0], c[1], c[2], 0.04F * A, 12, 22);
            FxGeo.sphere(vc, m, 7.5F, 0.6F, 0.4F, 1F, 0.035F * A, 10, 18);
            FxGeo.ring(vc, m, 4F, 9.5F, 0.06F, c[0], c[1], c[2], 0.0F, 0.35F * A + 0.1F * Mth.sin(age * 0.2F), 40);
            FxGeo.ring(vc, m, 8.4F, 9.5F, 0.07F, 1F, 1F, 1F, 0.6F * A, 0.6F * A, 40);
            // halo above the head
            ps.pushPose();
            ps.translate(0, h + 1.4F, 0);
            ps.mulPose(Axis.YP.rotationDegrees(yawRad));
            ps.mulPose(Axis.XP.rotationDegrees(80F));
            ps.translate(0, 0, 0);
            ps.mulPose(Axis.ZP.rotationDegrees(age * 2F));
            Matrix4f m2 = ps.last().pose();
            FxGeo.ring(vc, m2, 3.5F, 4.0F, 0, c[0], c[1], c[2], 0.9F * A, 0.9F * A, 40);
            FxGeo.ring(vc, m2, 2.5F, 2.7F, 0, 1F, 1F, 1F, 0.7F * A, 0.7F * A, 40);
            for (int i = 0; i < 8; i++) {
                float a = (float) (i * Math.PI / 4);
                FxGeo.quad(vc, m2, Mth.cos(a) * 3.5F, Mth.sin(a) * 3.5F, 0, 0.9F, Mth.cos(a + 0.12F) * 3.5F, Mth.sin(a + 0.12F) * 3.5F, 0, 0.9F,
                        Mth.cos(a + 0.06F) * 5.4F, Mth.sin(a + 0.06F) * 5.4F, 0, 0F, Mth.cos(a + 0.06F) * 5.4F, Mth.sin(a + 0.06F) * 5.4F, 0, 0F, c[0], c[1], c[2]);
            }
            ps.popPose();
            // orbiting spirit lights
            for (int i = 0; i < 5; i++) {
                float a = age * 0.05F + i * 1.2566F;
                ps.pushPose();
                ps.translate(Mth.cos(a) * 8F, 3F + 4F * Mth.sin(age * 0.07F + i), Mth.sin(a) * 8F);
                Matrix4f m3 = ps.last().pose();
                FxGeo.sphere(vc, m3, 0.35F, 1F, 1F, 1F, 0.9F, 5, 8);
                FxGeo.sphere(vc, m3, 0.8F, c[0], c[1], c[2], 0.3F, 6, 10);
                ps.popPose();
            }
        } else {
            float[] c = {0.7F, 0.85F, 1F};
            float[] gold = {1F, 0.85F, 0.4F};
            FxGeo.sphere(vc, m, 20F, c[0], c[1], c[2], 0.025F * A, 12, 24);
            FxGeo.ring(vc, m, 8F, 24F, 0.06F, c[0], c[1], c[2], 0.0F, 0.28F * A, 48);
            FxGeo.ring(vc, m, 22F, 24F, 0.07F, 1F, 1F, 1F, 0.35F * A, 0.35F * A, 48);
            // enormous nimbus behind the face
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(yawRad));
            ps.translate(0, 21F, 7F);
            ps.mulPose(Axis.ZP.rotationDegrees(age * 0.6F));
            Matrix4f m2 = ps.last().pose();
            FxGeo.ring(vc, m2, 13F, 14F, 0, gold[0], gold[1], gold[2], 0.55F * A, 0.55F * A, 64);
            FxGeo.ring(vc, m2, 15.5F, 15.8F, 0, 1F, 1F, 1F, 0.35F * A, 0.35F * A, 64);
            for (int i = 0; i < 16; i++) {
                float a = (float) (i * Math.PI / 8);
                float r0 = 14F, r1 = 20F + 4F * (i % 2);
                FxGeo.quad(vc, m2, Mth.cos(a) * r0, Mth.sin(a) * r0, 0, 0.5F * A, Mth.cos(a + 0.09F) * r0, Mth.sin(a + 0.09F) * r0, 0, 0.5F * A,
                        Mth.cos(a + 0.045F) * r1, Mth.sin(a + 0.045F) * r1, 0, 0F, Mth.cos(a + 0.045F) * r1, Mth.sin(a + 0.045F) * r1, 0, 0F, gold[0], gold[1], gold[2]);
            }
            ps.popPose();
            // slow mist columns
            for (int i = 0; i < 6; i++) {
                float a = age * 0.01F + i * 1.047F;
                FxGeo.taper(vc, m, 3F, 1F, 0, 26F, c[0], c[1], c[2], 0.0F, 0.0F, 3);
                ps.pushPose();
                ps.translate(Mth.cos(a) * 15F, 0, Mth.sin(a) * 15F);
                Matrix4f m3 = ps.last().pose();
                FxGeo.taper(vc, m3, 3.5F, 0.6F, 0, 30F, c[0], c[1], c[2], 0.12F * A, 0F, 10);
                ps.popPose();
            }
        }
        ps.popPose();
    }
}
