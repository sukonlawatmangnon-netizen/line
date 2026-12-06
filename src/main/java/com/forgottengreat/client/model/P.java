package com.forgottengreat.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Tiny helpers to keep the model code readable. */
final class P {
    static PartDefinition add(PartDefinition p, String n, int u, int v, float x, float y, float z, float w, float h, float d,
                              float px, float py, float pz, float rx, float ry, float rz) {
        return p.addOrReplaceChild(n, CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d), PartPose.offsetAndRotation(px, py, pz, rx, ry, rz));
    }

    static PartDefinition add(PartDefinition p, String n, int u, int v, float x, float y, float z, float w, float h, float d,
                              float px, float py, float pz) {
        return add(p, n, u, v, x, y, z, w, h, d, px, py, pz, 0, 0, 0);
    }

    static PartDefinition group(PartDefinition p, String n, float px, float py, float pz) {
        return p.addOrReplaceChild(n, CubeListBuilder.create(), PartPose.offset(px, py, pz));
    }

    /** A ram horn that curls in the vertical plane: each segment turns by theta and drifts back by `twist`. */
    static void horn(PartDefinition parent, String prefix, int s, float bx, float by, float bz, int segs, float thick, float len,
                     float theta, float twist, int u, int v) {
        float t = thick, l = len;
        PartDefinition cur = parent.addOrReplaceChild(prefix + "0",
                CubeListBuilder.create().texOffs(u, v).addBox(s > 0 ? 0 : -l, -t / 2, -t / 2, l, t, t),
                PartPose.offsetAndRotation(bx, by, bz, 0, 0, s * 0.1F));
        for (int i = 1; i < segs; i++) {
            float nl = l * 0.92F, nt = t * 0.84F;
            cur = cur.addOrReplaceChild(prefix + i,
                    CubeListBuilder.create().texOffs(u, v).addBox(s > 0 ? 0 : -nl, -nt / 2, -nt / 2, nl, nt, nt),
                    PartPose.offsetAndRotation(s * l, 0, twist, 0, 0, s * theta));
            l = nl;
            t = nt;
        }
    }
}
