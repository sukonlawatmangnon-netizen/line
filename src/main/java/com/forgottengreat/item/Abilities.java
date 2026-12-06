package com.forgottengreat.item;

import com.forgottengreat.ModSounds;
import com.forgottengreat.entity.FxEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Active abilities triggered by the R key (full armour sets) or right click (weapons). */
public class Abilities {
    public static void armorKey(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        boolean fut = SetBonus.wearsFull(p, true);
        boolean hero = SetBonus.wearsFull(p, false);
        if (!fut && !hero) return;
        var chest = p.getItemBySlot(EquipmentSlot.CHEST).getItem();
        if (p.getCooldowns().isOnCooldown(chest)) return;
        if (fut) {
            p.getCooldowns().addCooldown(chest, 50);
            Vec3 look = p.getLookAngle();
            Vec3 start = p.getEyePosition().add(look.scale(1.2)).add(0, -0.3, 0);
            FxEntity.spawn(l, FxEntity.BEAM, start, 0x60E8FF, 70F, 16, -1, 120F, p, look, 0);
            FxEntity.spawn(l, FxEntity.FLASH, start, 0xFFFFFF, 2.5F, 8, 0, null);
            l.playSound(null, p.blockPosition(), ModSounds.ZAP.get(), SoundSource.PLAYERS, 3F, 0.6F);
            l.playSound(null, p.blockPosition(), ModSounds.WAVE.get(), SoundSource.PLAYERS, 2F, 1.4F);
            p.displayClientMessage(Component.literal("§b⚡ FUTURE BURST"), true);
        } else {
            p.getCooldowns().addCooldown(chest, 100);
            FxEntity.spawn(l, FxEntity.RING, p.position().add(0, 0.1, 0), 0xFFC040, 26F, 24, 90F, p);
            FxEntity.spawn(l, FxEntity.WAVE, p.position(), 0xFFE080, 26F, 24, 0, 0F, null, null, 0);
            FxEntity.spawn(l, FxEntity.FLASH, p.position().add(0, 1, 0), 0xFFF0B0, 6F, 10, 0, null);
            p.heal(10F);
            p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 4));
            l.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 40, 1, 1, 1, 0.4);
            l.playSound(null, p.blockPosition(), ModSounds.WAVE.get(), SoundSource.PLAYERS, 3F, 0.8F);
            l.playSound(null, p.blockPosition(), ModSounds.CHIME.get(), SoundSource.PLAYERS, 2F, 0.8F);
            p.displayClientMessage(Component.literal("§6⚔ HERO'S WRATH"), true);
        }
    }
}
