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

/** Phase 2 - the Ancient Guardian: a colossal four-legged ram bigger than the Ender Dragon. */
public class GuardianSheepModel extends EntityModel<ForgottenOneEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(ForgottenGreat.MODID, "guardian_sheep"), "main");
    static final int BU = 192, BV = 0, SU = 192, SV = 64, MU = 192, MV = 128, RU = 186, RV = 192;

    private final ModelPart root, torso, neck, head, legFL, legFR, legBL, legBR, tail;

    public GuardianSheepModel(ModelPart root) {
        this.root = root;
        this.torso = root.getChild("torso");
        this.neck = torso.getChild("neck");
        this.head = neck.getChild("head");
        this.tail = torso.getChild("tail");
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
            float x = (i % 2 == 0 ? -1 : 1) * 8.5F;
            float z = i < 2 ? -13 : 13;
            PartDefinition leg = P.add(r, "leg" + names[i], 0, 0, -4, 0, -4, 8, 24, 8, x, 0, z);
            P.add(leg, "hoof" + names[i], SU, SV, -4.5F, 20, -4.5F, 9, 4, 9, 0, 0, 0);
            P.add(leg, "wool" + names[i], 0, 40, -5.5F, 0, -5.5F, 11, 9, 11, 0, 0, 0);
            P.add(leg, "rune" + names[i], RU, RV, -4.4F, 12, -4.4F, 8.8F, 1, 8.8F, 0, 0, 0);
        }
        PartDefinition t = P.group(r, "torso", 0, 0, 0);
        P.add(t, "body", 0, 70, -11, -20, -21, 22, 20, 42, 0, 0, 0);
        P.add(t, "mane", 0, 140, -13, -28, -16, 26, 10, 30, 0, 0, 0);
        P.add(t, "belly", 0, 40, -12, -3, -17, 24, 6, 34, 0, 0, 0);
        P.add(t, "runeL", RU, RV, 10.8F, -17, -16, 1, 3, 32, 0, 0, 0);
        P.add(t, "runeR", RU, RV, -11.8F, -17, -16, 1, 3, 32, 0, 0, 0);
        P.add(t, "runeTop", RU, RV, -1, -28.6F, -14, 2, 1, 26, 0, 0, 0);
        for (int i = 0; i < 7; i++) {
            P.add(t, "crown" + i, BU, BV, -2, -(12 + (i % 3) * 4), -2, 4, 12 + (i % 3) * 4, 4, 0, -27, -14 + i * 4.6F, (i - 3) * 0.1F, 0, 0);
        }
        for (int s = -1; s <= 1; s += 2) {
            String n = s < 0 ? "L" : "R";
            P.add(t, "shoulder" + n, BU, BV, -2.5F, -18, -2.5F, 5, 18, 5, s * 13F, -24, -12, 0.2F, 0, s * 0.8F);
            P.add(t, "shoulderB" + n, BU, BV, -2, -14, -2, 4, 14, 4, s * 13F, -22, 2, 0.2F, 0, s * 0.95F);
            P.add(t, "hip" + n, MU, MV, -2, -12, -2, 4, 12, 4, s * 12F, -18, 17, 0.3F, 0, s * 0.8F);
        }
        PartDefinition tail = P.add(t, "tail", 0, 0, -3, -3, 0, 6, 6, 16, 0, -14, 20, 0.6F, 0, 0);
        P.add(tail, "tailTuft", 0, 40, -5, -5, 12, 10, 10, 10, 0, 0, 0);
        PartDefinition neck = P.add(t, "neck", 0, 180, -6, -8, -8, 12, 16, 14, 0, -14, -19, -0.45F, 0, 0);
        P.add(neck, "collar", 0, 40, -9, -9, -7, 18, 14, 12, 0, 0, 0);
        PartDefinition head = P.add(neck, "head", 0, 200, -7, -8, -16, 14, 14, 16, 0, -12, -3);
        P.add(head, "snout", SU, SV, -4.5F, 0, -22, 9, 7, 7, 0, 0, 0);
        P.add(head, "jaw", SU, SV, -4, 6, -21, 8, 3, 6, 0, 0, 0);
        P.add(head, "fangL", BU, BV, -4, 7, -21, 1, 5, 1, 0, 0, 0);
        P.add(head, "fangR", BU, BV, 3, 7, -21, 1, 5, 1, 0, 0, 0);
        P.add(head, "earL", SU, SV, -13, -5, -6, 7, 3, 4, 0, 0, 0, 0, 0, 0.45F);
        P.add(head, "earR", SU, SV, 6, -5, -6, 7, 3, 4, 0, 0, 0, 0, 0, -0.45F);
        P.add(head, "brow", SU, SV, -7.5F, -9, -17, 15, 3, 4, 0, 0, 0);
        P.horn(head, "hornL", -1, -6, -5, -5, 8, 6.5F, 9, 0.5F, 1.6F, BU, BV);
        P.horn(head, "hornR", 1, 6, -5, -5, 8, 6.5F, 9, 0.5F, 1.6F, BU, BV);
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(ForgottenOneEntity e, float limb, float amount, float age, float headYaw, float headPitch) {
        float t = e.getAnimTime(age - e.tickCount);
        int atk = e.getAttackId();
        float swing = Mth.cos(limb * 0.55F) * 0.8F * amount;
        legFL.xRot = swing; legBR.xRot = swing;
        legFR.xRot = -swing; legBL.xRot = -swing;
        torso.xRot = 0;
        torso.y = 0;
        neck.xRot = -0.45F + Mth.sin(age * 0.05F) * 0.03F;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.6F + 0.45F;
        head.yRot = Mth.clamp(headYaw, -50F, 50F) * Mth.DEG_TO_RAD;
        tail.xRot = 0.6F + Mth.sin(age * 0.1F) * 0.1F;
        tail.yRot = Mth.sin(age * 0.08F) * 0.2F;
        switch (atk) {
            case ForgottenOneEntity.SLAM -> {
                float p = Mth.clamp(t / 24F, 0F, 1F);
                if (t < 24) {
                    torso.xRot = -0.65F * p;
                    legFL.xRot = -1.3F * p; legFR.xRot = -1.3F * p;
                    head.xRot = 0.45F - 0.5F * p;
                } else {
                    float q = Mth.clamp((t - 24F) / 6F, 0F, 1F);
                    torso.xRot = -0.65F + 0.8F * q;
                    legFL.xRot = -1.3F + 1.3F * q; legFR.xRot = -1.3F + 1.3F * q;
                    head.xRot = 0.6F;
                }
            }
            case ForgottenOneEntity.CHARGE -> {
                if (t < 26) {
                    head.xRot = 1.0F;
                    torso.xRot = 0.1F;
                    legFL.xRot = Mth.cos(age * 0.7F) * 0.9F - 0.3F; // pawing the ground
                    legBL.xRot = 0; legBR.xRot = 0; legFR.xRot = 0.1F;
                } else {
                    float run = Mth.cos(age * 0.8F) * 1.1F;
                    legFL.xRot = run; legBR.xRot = run; legFR.xRot = -run; legBL.xRot = -run;
                    torso.xRot = 0.12F;
                    head.xRot = 0.9F;
                }
            }
            case ForgottenOneEntity.MELEE -> {
                float p = Mth.clamp(t / 12F, 0F, 1F);
                torso.xRot = t < 12 ? -0.25F * p : 0.2F;
                head.xRot = t < 12 ? -0.2F : 1.1F;
                legFL.xRot = t < 12 ? -0.9F * p : 0.5F;
            }
            case ForgottenOneEntity.SUMMON, ForgottenOneEntity.DOMINION, ForgottenOneEntity.VOLLEY -> {
                head.xRot = -0.35F + Mth.sin(age * 0.6F) * 0.05F;
                torso.xRot = -0.2F;
                legFL.xRot = -0.5F; legFR.xRot = -0.5F;
            }
            case ForgottenOneEntity.STUN -> head.xRot = 1.1F;
            default -> { }
        }
        if (e.getTransformTicks() > 0 || e.getIntro() > 0) {
            torso.xRot = -0.35F;
            head.xRot = -0.5F + Mth.sin(age * 0.9F) * 0.06F;
            legFL.xRot = -0.8F; legFR.xRot = -0.8F;
        }
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        root.render(ps, vc, light, overlay, r, g, b, a);
    }
}
