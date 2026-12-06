package com.forgottengreat.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public class LegendArmorItem extends ArmorItem {
    public final boolean future;

    public LegendArmorItem(LegendArmorMaterial m, Type type, Properties p) {
        super(m, type, p);
        this.future = m == LegendArmorMaterial.FUTURE;
    }

    private UUID id(String s, EquipmentSlot slot) {
        return UUID.nameUUIDFromBytes(("forgottengreat:" + (future ? "f" : "h") + s + slot.getName()).getBytes());
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        Multimap<Attribute, AttributeModifier> base = super.getDefaultAttributeModifiers(slot);
        if (slot != this.type.getSlot()) return base;
        ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
        b.putAll(base);
        b.put(Attributes.MAX_HEALTH, new AttributeModifier(id("hp", slot), "Legend health", 10.0, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(id("atk", slot), "Legend damage", future ? 4.0 : 3.0, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(id("spd", slot), "Legend speed", 0.04, AttributeModifier.Operation.MULTIPLY_BASE));
        b.put(Attributes.LUCK, new AttributeModifier(id("luck", slot), "Legend luck", 1.0, AttributeModifier.Operation.ADDITION));
        return b.build();
    }

    @Override public boolean isFoil(ItemStack s) { return true; }
    @Override public boolean isDamageable(ItemStack stack) { return false; }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> t, TooltipFlag f) {
        if (future) {
            t.add(Component.literal("§b✦ เกราะจากอนาคต — ของขวัญจากอยากยิ่งใหญ่"));
            t.add(Component.literal("§7ครบชุด: §fบินได้ตามใจ §7• §fกันตกจากที่สูง"));
            t.add(Component.literal("§7ครบชุด: §fพลัง/ความเร็ว/ฟื้นฟู/มองเห็นกลางคืน/ดำน้ำ"));
            t.add(Component.literal("§7กด §eR §7(ครบชุด): §bFuture Burst §7ปล่อยลำแสงพลังงานทำลายล้าง"));
        } else {
            t.add(Component.literal("§6✦ เกราะของวีรบุรุษ — มรดกของผู้ยิ่งใหญ่ที่ถูกลืม"));
            t.add(Component.literal("§7ครบชุด: §fพลังโจมตี/ป้องกัน/ฟื้นฟู/เลือดเพิ่ม"));
            t.add(Component.literal("§7ครบชุด: §fกันไฟ • มองเห็นกลางคืน • ดำน้ำ"));
            t.add(Component.literal("§7กด §eR §7(ครบชุด): §6Hero's Wrath §7คลื่นกระแทกรอบตัว + ฟื้นเลือด"));
        }
    }
}
