package com.forgottengreat.client;

import com.forgottengreat.ForgottenGreat;
import com.forgottengreat.ModSounds;
import com.forgottengreat.entity.ForgottenOneEntity;
import com.forgottengreat.net.Net;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = ForgottenGreat.MODID, value = Dist.CLIENT)
public class ClientEvents {
    public static final KeyMapping ABILITY = new KeyMapping("key.forgottengreat.ability",
            InputConstants.Type.KEYSYM, org.lwjgl.glfw.GLFW.GLFW_KEY_R, "key.categories.forgottengreat");

    private static BossMusic music;
    private static float shake;
    private static int musicCheck;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            if (music != null) { music.fadeOut(); music = null; }
            shake = 0;
            return;
        }
        while (ABILITY.consumeClick()) Net.CHANNEL.sendToServer(new Net.AbilityPacket());

        List<ForgottenOneEntity> bosses = mc.level.getEntitiesOfClass(ForgottenOneEntity.class, mc.player.getBoundingBox().inflate(220));
        float sh = 0;
        ForgottenOneEntity near = null;
        double best = Double.MAX_VALUE;
        for (ForgottenOneEntity b : bosses) {
            double d = Math.sqrt(b.distanceToSqr(mc.player));
            float amt = Math.min(1F, b.getShake() / 30F) * Mth.clamp(1F - (float) (d / 140.0), 0F, 1F);
            sh = Math.max(sh, amt);
            if (d < best) { best = d; near = b; }
        }
        shake = Mth.lerp(0.5F, shake, sh);

        if (near != null) {
            if (++musicCheck % 10 == 0) mc.getMusicManager().stopPlaying();
            int phase = Mth.clamp(near.getPhase(), 1, 3);
            if (music == null || music.phase != phase || music.isStopped()) {
                if (music != null) music.fadeOut();
                SoundEvent ev = phase == 1 ? ModSounds.THEME1.get() : phase == 2 ? ModSounds.THEME2.get() : ModSounds.THEME3.get();
                music = new BossMusic(ev, phase, phase == 3 ? 1.0F : 0.85F);
                mc.getSoundManager().play(music);
            }
        } else if (music != null) {
            music.fadeOut();
            music = null;
        }
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles e) {
        if (shake < 0.01F) return;
        Minecraft mc = Minecraft.getInstance();
        float t = (mc.level == null ? 0 : mc.level.getGameTime()) + (float) e.getPartialTick();
        e.setYaw(e.getYaw() + Mth.sin(t * 2.3F) * shake * 1.6F);
        e.setPitch(e.getPitch() + Mth.cos(t * 3.1F) * shake * 1.9F);
        e.setRoll(e.getRoll() + Mth.sin(t * 1.7F) * shake * 1.2F);
    }

    @SubscribeEvent
    public static void onBossBar(CustomizeGuiOverlayEvent.BossEventProgress e) {
        int phase = BossBarRenderer.phaseOf(e.getBossEvent());
        if (phase == 0) return;
        e.setCanceled(true);
        int sw = e.getGuiGraphics().guiWidth();
        BossBarRenderer.draw(e.getGuiGraphics(), e.getBossEvent(), sw, e.getY(), phase);
        e.setIncrement(40);
    }
}
