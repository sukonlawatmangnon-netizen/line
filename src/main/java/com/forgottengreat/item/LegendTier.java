package com.forgottengreat.item;

import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

public class LegendTier implements Tier {
    public static final LegendTier INSTANCE = new LegendTier();
    @Override public int getUses() { return 9999; }
    @Override public float getSpeed() { return 14.0F; }
    @Override public float getAttackDamageBonus() { return 0F; }
    @Override public int getLevel() { return 5; }
    @Override public int getEnchantmentValue() { return 30; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
}
