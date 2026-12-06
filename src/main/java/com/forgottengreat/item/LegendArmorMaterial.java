package com.forgottengreat.item;

import com.forgottengreat.ForgottenGreat;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

public enum LegendArmorMaterial implements ArmorMaterial {
    FUTURE("future", new int[]{8, 12, 10, 8}, 9.0F, 0.5F),
    HERO("hero", new int[]{7, 12, 10, 7}, 8.0F, 0.5F);

    private static final int[] BASE = {11, 16, 15, 13};
    private final String name;
    private final int[] defense;
    private final float toughness;
    private final float kb;

    LegendArmorMaterial(String name, int[] defense, float toughness, float kb) {
        this.name = name;
        this.defense = defense;
        this.toughness = toughness;
        this.kb = kb;
    }

    @Override public int getDurabilityForType(ArmorItem.Type t) { return BASE[t.ordinal()] * 120; }
    @Override public int getDefenseForType(ArmorItem.Type t) { return defense[t.ordinal()]; }
    @Override public int getEnchantmentValue() { return 30; }
    @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_NETHERITE; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
    @Override public String getName() { return ForgottenGreat.MODID + ":" + name; }
    @Override public float getToughness() { return toughness; }
    @Override public float getKnockbackResistance() { return kb; }
}
