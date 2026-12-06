package com.forgottengreat;

import com.forgottengreat.item.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ForgottenGreat.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ForgottenGreat.MODID);

    private static Item.Properties epic() { return new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC); }

    public static final RegistryObject<Item> JUDGMENT = ITEMS.register("judgment", JudgmentItem::new);
    public static final RegistryObject<Item> CHOSEN_SWORD = ITEMS.register("chosen_sword", ChosenSwordItem::new);
    public static final RegistryObject<Item> CHOSEN_BOW = ITEMS.register("chosen_bow", ChosenBowItem::new);

    public static final RegistryObject<Item> HERO_HELMET = ITEMS.register("hero_helmet", () -> new LegendArmorItem(LegendArmorMaterial.HERO, ArmorItem.Type.HELMET, epic()));
    public static final RegistryObject<Item> HERO_CHESTPLATE = ITEMS.register("hero_chestplate", () -> new LegendArmorItem(LegendArmorMaterial.HERO, ArmorItem.Type.CHESTPLATE, epic()));
    public static final RegistryObject<Item> HERO_LEGGINGS = ITEMS.register("hero_leggings", () -> new LegendArmorItem(LegendArmorMaterial.HERO, ArmorItem.Type.LEGGINGS, epic()));
    public static final RegistryObject<Item> HERO_BOOTS = ITEMS.register("hero_boots", () -> new LegendArmorItem(LegendArmorMaterial.HERO, ArmorItem.Type.BOOTS, epic()));

    public static final RegistryObject<Item> FUTURE_HELMET = ITEMS.register("future_helmet", () -> new LegendArmorItem(LegendArmorMaterial.FUTURE, ArmorItem.Type.HELMET, epic()));
    public static final RegistryObject<Item> FUTURE_CHESTPLATE = ITEMS.register("future_chestplate", () -> new LegendArmorItem(LegendArmorMaterial.FUTURE, ArmorItem.Type.CHESTPLATE, epic()));
    public static final RegistryObject<Item> FUTURE_LEGGINGS = ITEMS.register("future_leggings", () -> new LegendArmorItem(LegendArmorMaterial.FUTURE, ArmorItem.Type.LEGGINGS, epic()));
    public static final RegistryObject<Item> FUTURE_BOOTS = ITEMS.register("future_boots", () -> new LegendArmorItem(LegendArmorMaterial.FUTURE, ArmorItem.Type.BOOTS, epic()));

    public static final RegistryObject<Item> BOSS_EGG = ITEMS.register("forgotten_one_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.FORGOTTEN_ONE, 0x1B2430, 0xE8B83C, new Item.Properties()));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.forgottengreat"))
            .icon(() -> new ItemStack(JUDGMENT.get()))
            .displayItems((params, out) -> ITEMS.getEntries().forEach(o -> out.accept(o.get())))
            .build());
}
