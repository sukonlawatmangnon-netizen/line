package com.forgottengreat.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;

/** A custom ornate boss health bar for the Forgotten Great One. */
public class BossBarRenderer {
    public static int phaseOf(LerpingBossEvent ev) {
        Component n = ev.getName();
        if (n.getContents() instanceof TranslatableContents tc && tc.getKey().startsWith("boss.forgottengreat.phase")) {
            char c = tc.getKey().charAt(tc.getKey().length() - 1);
            return Mth.clamp(c - '0', 1, 3);
        }
        return 0;
    }

    private static void diamond(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int i = -r; i <= r; i++) {
            int w = r - Math.abs(i);
            g.fill(cx - w, cy + i, cx + w + 1, cy + i + 1, color);
        }
    }

    public static void draw(GuiGraphics g, LerpingBossEvent ev, int sw, int y0, int phase) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        float prog = Mth.clamp(ev.getProgress(), 0F, 1F);
        long time = mc.level == null ? 0 : mc.level.getGameTime();
        int w = phase == 3 ? 320 : 272;
        int x0 = sw / 2 - w / 2;
        int h = 10;
        int y = y0 + 13;

        int gold = 0xFFE8B84A, goldDark = 0xFF8A6420;
        int c1, c2, glow;
        switch (phase) {
            case 1 -> { c1 = 0xFFFFD060; c2 = 0xFFB86A10; glow = 0xFFFFE9A0; }
            case 2 -> { c1 = 0xFF7DE0FF; c2 = 0xFF5030C8; glow = 0xFFD0F4FF; }
            default -> { c1 = 0xFFFF6A5A; c2 = 0xFF8A0F25; glow = 0xFFFFE0D0; }
        }
        boolean low = prog < 0.25F;
        if (low) {
            float pulse = 0.5F + 0.5F * Mth.sin(time * 0.5F);
            c1 = mix(c1, 0xFFFFFFFF, pulse * 0.5F);
        }

        // title
        Component name = ev.getName();
        int tw = font.width(name);
        int tx = sw / 2 - tw / 2;
        g.drawString(font, name, tx + 1, y0 + 1, 0xFF000000, false);
        g.drawString(font, name, tx, y0, phase == 1 ? 0xFFFFD27A : phase == 2 ? 0xFF9AE8FF : 0xFFFFC0B8, false);
        // wing ornaments next to the title
        for (int i = 0; i < 3; i++) {
            g.fill(tx - 8 - i * 7, y0 + 3, tx - 4 - i * 7, y0 + 5, i == 0 ? gold : goldDark);
            g.fill(tx + tw + 4 + i * 7, y0 + 3, tx + tw + 8 + i * 7, y0 + 5, i == 0 ? gold : goldDark);
        }

        // frame
        g.fill(x0 - 4, y - 4, x0 + w + 4, y + h + 4, 0xFF07070B);
        g.fill(x0 - 3, y - 3, x0 + w + 3, y - 2, gold);
        g.fill(x0 - 3, y + h + 2, x0 + w + 3, y + h + 3, gold);
        g.fill(x0 - 3, y - 3, x0 - 2, y + h + 3, gold);
        g.fill(x0 + w + 2, y - 3, x0 + w + 3, y + h + 3, gold);
        g.fill(x0 - 1, y - 1, x0 + w + 1, y, goldDark);
        g.fill(x0 - 1, y + h, x0 + w + 1, y + h + 1, goldDark);
        g.fill(x0, y, x0 + w, y + h, 0xFF14141C);

        // health
        int fw = (int) (w * prog);
        if (fw > 0) {
            g.fillGradient(x0, y, x0 + fw, y + h / 2 + 1, c1, mix(c1, c2, 0.6F));
            g.fillGradient(x0, y + h / 2 + 1, x0 + fw, y + h, mix(c1, c2, 0.6F), c2);
            // moving shimmer
            int sx = (int) ((time * 3 + mc.getFrameTime() * 3) % (w + 60)) - 30;
            int a0 = Math.max(x0, x0 + sx), a1 = Math.min(x0 + fw, x0 + sx + 24);
            if (a1 > a0) g.fill(a0, y, a1, y + 2, (glow & 0x00FFFFFF) | 0x66000000);
            g.fill(x0, y, x0 + fw, y + 1, (glow & 0x00FFFFFF) | 0x55000000);
        }
        // segment ticks
        int segs = phase == 3 ? 12 : 6;
        for (int i = 1; i < segs; i++) g.fill(x0 + w * i / segs, y, x0 + w * i / segs + 1, y + h, 0xAA000000);

        // end caps
        diamond(g, x0 - 8, y + h / 2, 7, gold);
        diamond(g, x0 - 8, y + h / 2, 4, 0xFF0B0B10);
        diamond(g, x0 - 8, y + h / 2, 2, c1);
        diamond(g, x0 + w + 8, y + h / 2, 7, gold);
        diamond(g, x0 + w + 8, y + h / 2, 4, 0xFF0B0B10);
        diamond(g, x0 + w + 8, y + h / 2, 2, c1);
        // horns on the caps
        for (int i = 0; i < 5; i++) {
            g.fill(x0 - 16 - i * 2, y - 2 - i * 2, x0 - 14 - i * 2, y - i * 2, goldDark);
            g.fill(x0 + w + 14 + i * 2, y - 2 - i * 2, x0 + w + 16 + i * 2, y - i * 2, goldDark);
        }

        // phase pips
        for (int i = 1; i <= 3; i++) {
            int cx = sw / 2 + (i - 2) * 16;
            int cy = y + h + 9;
            diamond(g, cx, cy, 4, i <= phase ? gold : 0xFF3A3A44);
            diamond(g, cx, cy, 2, i < phase ? 0xFF2A2A30 : i == phase ? c1 : 0xFF1A1A20);
        }
        String pct = (int) Math.ceil(prog * 100) + "%";
        g.drawString(font, pct, sw / 2 - font.width(pct) / 2, y + 1, 0xFFFFFFFF, true);
    }

    private static int mix(int a, int b, float t) {
        int ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255, br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
        return 0xFF000000 | ((int) Mth.lerp(t, ar, br) << 16) | ((int) Mth.lerp(t, ag, bg) << 8) | (int) Mth.lerp(t, ab, bb);
    }
}
