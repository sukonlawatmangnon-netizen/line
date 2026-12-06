package com.forgottengreat.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** Procedural glowing geometry used by every custom effect (all quads are double sided). */
public class FxGeo {
    public static void v(VertexConsumer vc, Matrix4f m, float x, float y, float z, float r, float g, float b, float a) {
        vc.vertex(m, x, y, z).color(r, g, b, Mth.clamp(a, 0F, 1F)).endVertex();
    }

    public static void quad(VertexConsumer vc, Matrix4f m,
                            float x1, float y1, float z1, float a1,
                            float x2, float y2, float z2, float a2,
                            float x3, float y3, float z3, float a3,
                            float x4, float y4, float z4, float a4,
                            float r, float g, float b) {
        v(vc, m, x1, y1, z1, r, g, b, a1);
        v(vc, m, x2, y2, z2, r, g, b, a2);
        v(vc, m, x3, y3, z3, r, g, b, a3);
        v(vc, m, x4, y4, z4, r, g, b, a4);
        v(vc, m, x4, y4, z4, r, g, b, a4);
        v(vc, m, x3, y3, z3, r, g, b, a3);
        v(vc, m, x2, y2, z2, r, g, b, a2);
        v(vc, m, x1, y1, z1, r, g, b, a1);
    }

    /** vertical cylinder wall */
    public static void wall(VertexConsumer vc, Matrix4f m, float radius, float y0, float y1, float r, float g, float b, float aBottom, float aTop, int segs) {
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (i * Math.PI * 2 / segs), a1 = (float) ((i + 1) * Math.PI * 2 / segs);
            float x0 = Mth.cos(a0) * radius, z0 = Mth.sin(a0) * radius, x1 = Mth.cos(a1) * radius, z1 = Mth.sin(a1) * radius;
            quad(vc, m, x0, y0, z0, aBottom, x1, y0, z1, aBottom, x1, y1, z1, aTop, x0, y1, z0, aTop, r, g, b);
        }
    }

    /** cone-ish wall whose top radius differs from the bottom */
    public static void taper(VertexConsumer vc, Matrix4f m, float rBottom, float rTop, float y0, float y1, float r, float g, float b, float aBottom, float aTop, int segs) {
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (i * Math.PI * 2 / segs), a1 = (float) ((i + 1) * Math.PI * 2 / segs);
            quad(vc, m, Mth.cos(a0) * rBottom, y0, Mth.sin(a0) * rBottom, aBottom, Mth.cos(a1) * rBottom, y0, Mth.sin(a1) * rBottom, aBottom,
                    Mth.cos(a1) * rTop, y1, Mth.sin(a1) * rTop, aTop, Mth.cos(a0) * rTop, y1, Mth.sin(a0) * rTop, aTop, r, g, b);
        }
    }

    /** flat annulus */
    public static void ring(VertexConsumer vc, Matrix4f m, float rIn, float rOut, float y, float r, float g, float b, float aIn, float aOut, int segs) {
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (i * Math.PI * 2 / segs), a1 = (float) ((i + 1) * Math.PI * 2 / segs);
            quad(vc, m, Mth.cos(a0) * rIn, y, Mth.sin(a0) * rIn, aIn, Mth.cos(a1) * rIn, y, Mth.sin(a1) * rIn, aIn,
                    Mth.cos(a1) * rOut, y, Mth.sin(a1) * rOut, aOut, Mth.cos(a0) * rOut, y, Mth.sin(a0) * rOut, aOut, r, g, b);
        }
    }

    public static void disc(VertexConsumer vc, Matrix4f m, float radius, float y, float r, float g, float b, float aCenter, float aEdge, int segs) {
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (i * Math.PI * 2 / segs), a1 = (float) ((i + 1) * Math.PI * 2 / segs);
            quad(vc, m, 0, y, 0, aCenter, Mth.cos(a0) * radius, y, Mth.sin(a0) * radius, aEdge,
                    Mth.cos(a1) * radius, y, Mth.sin(a1) * radius, aEdge, 0, y, 0, aCenter, r, g, b);
        }
    }

    public static void sphere(VertexConsumer vc, Matrix4f m, float radius, float r, float g, float b, float a, int lat, int lon) {
        for (int i = 0; i < lat; i++) {
            float p0 = (float) (Math.PI * i / lat - Math.PI / 2), p1 = (float) (Math.PI * (i + 1) / lat - Math.PI / 2);
            float y0 = Mth.sin(p0) * radius, y1 = Mth.sin(p1) * radius, r0 = Mth.cos(p0) * radius, r1 = Mth.cos(p1) * radius;
            for (int j = 0; j < lon; j++) {
                float t0 = (float) (j * Math.PI * 2 / lon), t1 = (float) ((j + 1) * Math.PI * 2 / lon);
                quad(vc, m, Mth.cos(t0) * r0, y0, Mth.sin(t0) * r0, a, Mth.cos(t1) * r0, y0, Mth.sin(t1) * r0, a,
                        Mth.cos(t1) * r1, y1, Mth.sin(t1) * r1, a, Mth.cos(t0) * r1, y1, Mth.sin(t0) * r1, a, r, g, b);
            }
        }
    }

    /** cylinder along +Z */
    public static void beam(VertexConsumer vc, Matrix4f m, float length, float radius, float r, float g, float b, float aStart, float aEnd, int sides) {
        for (int i = 0; i < sides; i++) {
            float a0 = (float) (i * Math.PI * 2 / sides), a1 = (float) ((i + 1) * Math.PI * 2 / sides);
            float x0 = Mth.cos(a0) * radius, y0 = Mth.sin(a0) * radius, x1 = Mth.cos(a1) * radius, y1 = Mth.sin(a1) * radius;
            quad(vc, m, x0, y0, 0, aStart, x1, y1, 0, aStart, x1 * 0.6F, y1 * 0.6F, length, aEnd, x0 * 0.6F, y0 * 0.6F, length, aEnd, r, g, b);
        }
    }

    public static float[] rgb(int c) {
        return new float[]{((c >> 16) & 255) / 255F, ((c >> 8) & 255) / 255F, (c & 255) / 255F};
    }
}
