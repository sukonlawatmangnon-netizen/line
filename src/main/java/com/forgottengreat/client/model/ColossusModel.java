package com.forgottengreat.client.model;

import com.forgottengreat.ForgottenGreat;
import com.forgottengreat.entity.ForgottenOneEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.Random;

/**
 * Phase 3 - the Forgotten Great One: a mountain of shaggy fur, a vast grinning face with four slit eyes,
 * a crown of broken stone and the wreckage of ships stuck in its coat.
 * Atlas 512x512: fur everywhere, special areas on the right (x>=384) and the face at (0,360).
 */
public class ColossusModel extends EntityModel<ForgottenOneEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(ForgottenGreat.MODID, "colossus"), "main");
    static final int STU = 384, STV = 0, WDU = 384, WDV = 128, BNU = 384, BNV = 256, MTU = 384, MTV = 384;

    private final ModelPart root, torso, face, legFL, legFR, legBL, legBR;

    public ColossusModel(ModelPart root) {
        this.root = root;
        this.torso = root.getChild("torso");
        this.face = torso.getChild("face");
        this.legFL = root.getChild("legFL");
        this.legFR = root.getChild("legFR");
        this.legBL = root.getChild("legBL");
        this.legBR = root.getChild("legBR");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        String[] names = {"FL", "FR", "BL", "BR"};
        for (int i = 0; i < 4; i++) {
            float x = (i % 2 == 0 ? -1 : 1) * 31F;
            float z = i < 2 ? -26 : 28;
            PartDefinition leg = P.add(r, "leg" + names[i], 0, 0, -9, 0, -9, 18, 60, 18, x, -36, z);
            P.add(leg, "flare" + names[i], 0, 100, -13, -4, -13, 26, 26, 26, 0, 0, 0);
            P.add(leg, "toes" + names[i], BNU, BNV, -11, 54, -15, 22, 6, 10, 0, 0, 0);
            P.add(leg, "claw" + names[i], BNU, BNV, -9, 56, -19, 5, 5, 6, 0, 0, 0);
            P.add(leg, "clawB" + names[i], BNU, BNV, -2, 56, -19, 5, 5, 6, 0, 0, 0);
            P.add(leg, "clawC" + names[i], BNU, BNV, 4, 56, -19, 5, 5, 6, 0, 0, 0);
        }
        PartDefinition t = P.group(r, "torso", 0, -36, 0);
        P.add(t, "body", 0, 0, -40, -50, -40, 80, 50, 80, 0, 0, 0);
        P.add(t, "hump", 0, 130, -34, -80, -34, 68, 34, 68, 0, 0, 0);
        P.add(t, "crest", 0, 240, -22, -90, -22, 44, 12, 44, 0, 0, 0);
        P.add(t, "cornerA", 0, 130, -22, -60, -22, 44, 60, 44, -38, 0, -38, 0, 0.785F, 0);
        P.add(t, "cornerB", 0, 130, -22, -60, -22, 44, 60, 44, 38, 0, -38, 0, 0.785F, 0);
        P.add(t, "cornerC", 0, 130, -22, -60, -22, 44, 60, 44, -38, 0, 38, 0, 0.785F, 0);
        P.add(t, "cornerD", 0, 130, -22, -60, -22, 44, 60, 44, 38, 0, 38, 0, 0.785F, 0);

        // ---- the face
        PartDefinition face = P.add(t, "face", 0, 360, -28, -22, -14, 56, 44, 28, 0, -34, -40);
        P.add(face, "brow", 0, 100, -31, -30, -17, 62, 11, 30, 0, 0, 0, 0.12F, 0, 0);
        P.add(face, "hairL", 0, 130, -36, -24, -12, 9, 56, 26, 0, 0, 0, 0, 0, 0.12F);
        P.add(face, "hairR", 0, 130, 27, -24, -12, 9, 56, 26, 0, 0, 0, 0, 0, -0.12F);
        P.add(face, "beard", 0, 100, -27, 18, -15, 54, 30, 22, 0, 0, 0, -0.12F, 0, 0);
        float[] sh = {34, 56, 44, 70, 50, 38, 62, 42, 30};
        for (int i = 0; i < sh.length; i++) {
            float x = -33 + i * 8.2F;
            float tilt = (i - 4) * 0.13F;
            P.add(face, "shard" + i, STU, STV, -6, -sh[i], -5, 12, sh[i], 10, x, -26 + Math.abs(i - 4) * 1.5F, -2, (i % 2 == 0 ? 0.1F : -0.12F), 0, tilt);
        }
        for (int i = 0; i < 4; i++) {
            P.add(face, "tooth" + i, BNU, BNV, -3, 0, -3, 6, 10, 5, -12 + i * 8F, 22, -15, 0, 0, 0);
        }

        // ---- wreckage stuck in the fur: masts, beams, chains
        PartDefinition mastL = P.add(t, "mastL", WDU, WDV, -2.5F, -105, -2.5F, 5, 105, 5, -34, -40, -10, 0.1F, 0, 0.45F);
        P.add(mastL, "yardL", WDU, WDV, -36, -70, -2, 40, 4, 4, 0, 0, 0, 0, 0, 0.05F);
        P.add(mastL, "chainL1", MTU, MTV, -1, 0, -1, 2, 46, 2, -34, -70, 0, 0, 0, 0.1F);
        P.add(mastL, "chainL2", MTU, MTV, -1, 0, -1, 2, 30, 2, -14, -68, 0, 0, 0, -0.1F);
        P.add(mastL, "ballL", MTU, MTV, -4, 46, -4, 8, 8, 8, -34, -70, 0, 0, 0, 0.1F);
        PartDefinition mastR = P.add(t, "mastR", WDU, WDV, -2.5F, -92, -2.5F, 5, 92, 5, 30, -50, 16, -0.1F, 0, -0.62F);
        P.add(mastR, "yardR", WDU, WDV, -4, -60, -2, 44, 4, 4, 0, 0, 0, 0, 0, -0.08F);
        P.add(mastR, "chainR1", MTU, MTV, -1, 0, -1, 2, 38, 2, 38, -60, 0, 0, 0, -0.08F);
        P.add(t, "beamA", WDU, WDV, -2, -70, -2, 4, 70, 4, 6, -64, 36, 0.9F, 0, 0.2F);
        P.add(t, "beamB", WDU, WDV, -2, -54, -2, 4, 54, 4, -20, -70, 30, 0.8F, 0, -0.35F);
        P.add(t, "plankA", WDU, WDV, -3, -50, -1, 6, 50, 2, -41, -20, 4, 0.0F, 0, 1.0F);
        P.add(t, "plankB", WDU, WDV, -3, -44, -1, 6, 44, 2, 41, -26, -6, 0.0F, 0, -1.1F);
        P.add(t, "railA", MTU, MTV, -1, -40, -1, 2, 40, 2, -42, -46, -22, 0.2F, 0, 0.9F);
        PartDefinition spar = P.add(t, "spar", WDU, WDV, -1.5F, -40, -1.5F, 3, 40, 3, 24, -78, -18, -0.3F, 0, -0.5F);
        P.add(spar, "sparChain", MTU, MTV, -1, 0, -1, 2, 36, 2, 0, -38, 0, 0, 0, 0.12F);

        // ---- shaggy fur strands
        Random rnd = new Random(1337);
        for (int i = 0; i < 64; i++) {
            double a = rnd.nextDouble() * Math.PI * 2;
            float rad = 41 + rnd.nextFloat() * 3;
            float x = (float) Math.cos(a) * rad, z = (float) Math.sin(a) * rad;
            float y = -rnd.nextFloat() * 78 + 2;
            if (z < -28 && Math.abs(x) < 36 && y > -62 && y < -6) continue;
            float len = 20 + rnd.nextFloat() * 24;
            P.add(t, "fur" + i, 0, 0, -3.5F, 0, -2.5F, 7, len, 5, x, y, z, (rnd.nextFloat() - 0.5F) * 0.3F, (float) a, (rnd.nextFloat() - 0.5F) * 0.3F);
        }
        return LayerDefinition.create(mesh, 512, 512);
    }

    @Override
    public void setupAnim(ForgottenOneEntity e, float limb, float amount, float age, float headYaw, float headPitch) {
        float t = e.getAnimTime(age - e.tickCount);
        int atk = e.getAttackId();
        float sw = Mth.cos(limb * 0.32F) * 0.55F * amount;
        legFL.xRot = sw; legBR.xRot = sw;
        legFR.xRot = -sw; legBL.xRot = -sw;
        legFL.yRot = legFR.yRot = legBL.yRot = legBR.yRot = 0;
        torso.xRot = Mth.sin(age * 0.04F) * 0.01F;
        torso.zRot = Mth.cos(limb * 0.32F) * 0.025F * amount;
        torso.y = -36 + Mth.sin(limb * 0.64F) * 1.2F * amount;
        face.xRot = Mth.clamp(headPitch, -30F, 30F) * Mth.DEG_TO_RAD * 0.4F;
        face.yRot = Mth.clamp(headYaw, -40F, 40F) * Mth.DEG_TO_RAD * 0.5F;
        face.zRot = Mth.sin(age * 0.03F) * 0.015F;
        switch (atk) {
            case ForgottenOneEntity.STOMP3 -> {
                for (int i = 0; i < 3; i++) {
                    float at = 30 + i * 26;
                    float rel = t - (at - 22);
                    if (rel > 0 && rel < 30) {
                        float lift = rel < 22 ? Mth.sin(rel / 22F * 1.57F) : Mth.cos((rel - 22F) / 8F * 1.57F);
                        float ang = -1.0F * Math.max(0F, lift);
                        if (i % 2 == 0) legFL.xRot = ang; else legFR.xRot = ang;
                        torso.xRot = -0.04F * lift;
                        face.xRot = -0.12F * lift;
                    }
                }
            }
            case ForgottenOneEntity.SWIPE -> {
                for (int i = 0; i < 4; i++) {
                    float rel = t - (12 + i * 11 - 8);
                    if (rel > 0 && rel < 11) {
                        float k = rel < 8 ? rel / 8F : 1F - (rel - 8F) / 3F;
                        if (i % 2 == 0) { legFL.xRot = -1.1F * k; legFL.yRot = 0.5F * k; }
                        else { legFR.xRot = -1.1F * k; legFR.yRot = -0.5F * k; }
                    }
                }
                face.xRot = 0.1F;
            }
            case ForgottenOneEntity.METEOR, ForgottenOneEntity.ULTIMATE, ForgottenOneEntity.GRAVITY -> {
                float k = Mth.clamp(t / 20F, 0F, 1F);
                torso.xRot = -0.07F * k;
                face.xRot = -0.35F * k + Mth.sin(age * 1.3F) * 0.02F * k;
                legFL.xRot = -0.25F * k; legFR.xRot = -0.25F * k;
            }
            case ForgottenOneEntity.GAZE -> {
                face.xRot = 0.05F;
                face.zRot = Mth.sin(age * 0.5F) * 0.03F;
            }
            case ForgottenOneEntity.STUN -> {
                torso.xRot = 0.04F;
                face.xRot = 0.3F;
            }
            default -> { }
        }
        if (e.getTransformTicks() > 0 || e.getIntro() > 0) {
            face.xRot = -0.3F;
            torso.xRot = -0.05F;
        }
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        root.render(ps, vc, light, overlay, r, g, b, a);
    }
}
