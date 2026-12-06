package com.forgottengreat.client.model;

import com.forgottengreat.ForgottenGreat;
import com.forgottengreat.entity.ForgottenOneEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Phase 1 - a sheep built like an iron golem. */
public class GolemSheepModel extends EntityModel<ForgottenOneEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(ForgottenGreat.MODID, "golem_sheep"), "main");
    static final int BU = 192, BV = 0, SU = 192, SV = 64, MU = 192, MV = 128, RU = 186, RV = 192;

    private final ModelPart root, head, armL, armR, legL, legR, body, chest;

    public GolemSheepModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.armL = root.getChild("armL");
        this.armR = root.getChild("armR");
        this.legL = root.getChild("legL");
        this.legR = root.getChild("legR");
        this.body = root.getChild("body");
        this.chest = root.getChild("chest");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        for (int s = -1; s <= 1; s += 2) {
            String n = s < 0 ? "L" : "R";
            PartDefinition leg = P.add(r, "leg" + n, 0, 0, -3.5F, 0, -3.5F, 7, 18, 7, s * 5F, 6, 0);
            P.add(leg, "hoof" + n, SU, SV, -4, 15, -4, 8, 3, 8, 0, 0, 0);
            PartDefinition arm = P.add(r, "arm" + n, 0, 30, -3.5F, -2, -3.5F, 7, 30, 7, s * 16F, -14, 0);
            P.add(arm, "fist" + n, SU, SV, -4.5F, 26, -4.5F, 9, 9, 9, 0, 0, 0);
            P.add(arm, "pad" + n, MU, MV, -5.5F, -4, -5.5F, 11, 6, 11, 0, 0, 0);
        }
        P.add(r, "body", 0, 70, -9, -14, -6, 18, 14, 12, 0, 6, 0);
        P.add(r, "chest", 0, 100, -12, -26, -7, 24, 12, 14, 0, 6, 0);
        P.add(r, "gem", RU, RV, -3, -22, -7.6F, 6, 6, 1, 0, 6, 0);
        for (int i = 0; i < 5; i++) {
            P.add(r, "spike" + i, BU, BV, -2, -12, -2, 4, 12 + (i % 2) * 4, 4, (i - 2) * 4.5F, -20, 4 - Math.abs(i - 2), -0.25F, 0, (i - 2) * 0.12F);
        }
        PartDefinition head = P.add(r, "head", 0, 200, -5, -9, -8, 10, 10, 10, 0, -16, -6);
        P.add(head, "snout", SU, SV, -3, -2, -12, 6, 5, 4, 0, 0, 0);
        P.add(head, "fangL", BU, BV, -2.5F, 3, -12, 1, 3, 1, 0, 0, 0);
        P.add(head, "fangR", BU, BV, 1.5F, 3, -12, 1, 3, 1, 0, 0, 0);
        P.add(head, "earL", SU, SV, -9, -6, -2, 5, 3, 2, 0, 0, 0, 0, 0, 0.4F);
        P.add(head, "earR", SU, SV, 4, -6, -2, 5, 3, 2, 0, 0, 0, 0, 0, -0.4F);
        P.horn(head, "hornL", -1, -4, -6, -1, 6, 4, 6, 0.6F, 1.1F, BU, BV);
        P.horn(head, "hornR", 1, 4, -6, -1, 6, 4, 6, 0.6F, 1.1F, BU, BV);
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(ForgottenOneEntity e, float limb, float amount, float age, float headYaw, float headPitch) {
        float t = e.getAnimTime(age - e.tickCount);
        int atk = e.getAttackId();
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        legL.xRot = Mth.cos(limb * 0.5F) * 0.9F * amount;
        legR.xRot = -Mth.cos(limb * 0.5F) * 0.9F * amount;
        armL.xRot = -Mth.cos(limb * 0.5F) * 0.7F * amount;
        armR.xRot = Mth.cos(limb * 0.5F) * 0.7F * amount;
        armL.zRot = -0.05F;
        armR.zRot = 0.05F;
        body.xRot = 0;
        chest.xRot = 0;
        if (e.getIntro() > 0) {
            float k = Mth.clamp(e.getIntro() / 90F, 0F, 1F);
            armL.zRot = -0.3F - k * 0.8F;
            armR.zRot = 0.3F + k * 0.8F;
            head.xRot = -0.5F * k;
        }
        if (atk == ForgottenOneEntity.MELEE) {
            float p = Mth.clamp(t / 18F, 0F, 1F);
            float swing = t < 18 ? -2.6F * p : -2.6F + 3.4F * Mth.clamp((t - 18F) / 4F, 0F, 1F);
            armL.xRot = swing;
            armR.xRot = swing;
            chest.xRot = t < 18 ? -0.15F * p : 0.25F;
        } else if (atk == ForgottenOneEntity.CHARGE) {
            head.xRot = 0.55F;
            chest.xRot = 0.25F;
            body.xRot = 0.15F;
            armL.xRot = 0.9F;
            armR.xRot = 0.9F;
            float run = Mth.cos(age * 0.9F);
            legL.xRot = run * 1.1F;
            legR.xRot = -run * 1.1F;
            if (t < 38) { legL.xRot = Mth.cos(age * 0.6F) * 0.5F; armL.xRot = -1.0F; armR.xRot = -1.0F; head.xRot = 0.3F; }
        } else if (atk == ForgottenOneEntity.STUN) {
            head.xRot = 0.7F;
            armL.xRot = 0.2F;
            armR.xRot = 0.2F;
            chest.xRot = 0.2F;
        }
        if (e.getTransformTicks() > 0) {
            armL.zRot = -1.2F + Mth.sin(age * 0.8F) * 0.2F;
            armR.zRot = 1.2F - Mth.sin(age * 0.8F) * 0.2F;
            head.xRot = -0.8F;
        }
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        root.render(ps, vc, light, overlay, r, g, b, a);
    }
}
