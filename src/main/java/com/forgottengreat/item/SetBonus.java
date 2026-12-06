package com.forgottengreat.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import com.forgottengreat.ModItems;

/** Buffs from armour sets and held legendary weapons. */
public class SetBonus {
    public static boolean wearsFull(LivingEntity e, boolean future) {
        for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack st = e.getItemBySlot(s);
            if (!(st.getItem() instanceof LegendArmorItem a) || a.future != future) return false;
        }
        return true;
    }

    private static void eff(ServerPlayer p, net.minecraft.world.effect.MobEffect e, int amp) {
        p.addEffect(new MobEffectInstance(e, 260, amp, true, false, true));
    }

    private static void common(ServerPlayer p) {
        eff(p, MobEffects.FIRE_RESISTANCE, 0);
        eff(p, MobEffects.NIGHT_VISION, 0);
        eff(p, MobEffects.WATER_BREATHING, 0);
        eff(p, MobEffects.DOLPHINS_GRACE, 0);
    }

    /** called once a second on the server */
    public static void tick(ServerPlayer p) {
        if (wearsFull(p, true)) {
            common(p);
            eff(p, MobEffects.DAMAGE_BOOST, 3);
            eff(p, MobEffects.MOVEMENT_SPEED, 2);
            eff(p, MobEffects.DAMAGE_RESISTANCE, 2);
            eff(p, MobEffects.REGENERATION, 2);
            eff(p, MobEffects.JUMP, 2);
            eff(p, MobEffects.DIG_SPEED, 2);
            eff(p, MobEffects.SATURATION, 0);
            eff(p, MobEffects.ABSORPTION, 3);
        }
        if (wearsFull(p, false)) {
            common(p);
            eff(p, MobEffects.DAMAGE_BOOST, 2);
            eff(p, MobEffects.DAMAGE_RESISTANCE, 1);
            eff(p, MobEffects.REGENERATION, 1);
            eff(p, MobEffects.MOVEMENT_SPEED, 1);
            eff(p, MobEffects.DIG_SPEED, 1);
            eff(p, MobEffects.HEALTH_BOOST, 2);
            eff(p, MobEffects.ABSORPTION, 2);
        }
        ItemStack main = p.getMainHandItem();
        if (main.is(ModItems.JUDGMENT.get())) {
            common(p);
            eff(p, MobEffects.DAMAGE_BOOST, 1);
            eff(p, MobEffects.MOVEMENT_SPEED, 1);
            eff(p, MobEffects.REGENERATION, 1);
            eff(p, MobEffects.DAMAGE_RESISTANCE, 1);
        }
        if (main.is(ModItems.CHOSEN_SWORD.get()) || p.getOffhandItem().is(ModItems.CHOSEN_BOW.get()) || main.is(ModItems.CHOSEN_BOW.get())) {
            common(p);
            eff(p, MobEffects.DAMAGE_BOOST, 3);
            eff(p, MobEffects.MOVEMENT_SPEED, 2);
            eff(p, MobEffects.DAMAGE_RESISTANCE, 1);
            eff(p, MobEffects.REGENERATION, 1);
            eff(p, MobEffects.JUMP, 1);
        }
    }
}
