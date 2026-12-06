package com.forgottengreat.item;

import com.forgottengreat.ModSounds;
import com.forgottengreat.entity.FxEntity;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/** ดาบผู้ถูกเลือก - the Sword of the Chosen. One swing kills a Warden. */
public class ChosenSwordItem extends SwordItem {
    public ChosenSwordItem() {
        super(LegendTier.INSTANCE, 0, -2.0F, new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
    }

    private static UUID u(String s) { return UUID.nameUUIDFromBytes(("forgottengreat:chosensword" + s).getBytes()); }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) return super.getDefaultAttributeModifiers(slot);
        ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
        b.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", 549.0, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", -2.0, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.MAX_HEALTH, new AttributeModifier(u("hp"), "Chosen health", 20.0, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(u("spd"), "Chosen speed", 0.15, AttributeModifier.Operation.MULTIPLY_BASE));
        b.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(u("reach"), "Chosen reach", 1.5, AttributeModifier.Operation.ADDITION));
        return b.build();
    }

    @Override public boolean isFoil(ItemStack s) { return true; }
    @Override public boolean isDamageable(ItemStack stack) { return false; }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker.level() instanceof ServerLevel sl) {
            Vec3 c = target.position().add(0, target.getBbHeight() * 0.5, 0);
            FxEntity.spawn(sl, FxEntity.FLASH, c, 0xFFE070, Math.max(3F, target.getBbWidth() * 1.2F), 9, 0, null);
            FxEntity.spawn(sl, FxEntity.RING, target.position().add(0, 0.1, 0), 0xFFD060, Math.max(5F, target.getBbWidth() * 2F), 12, 0, null);
            sl.playSound(null, target.blockPosition(), ModSounds.SLASH.get(), SoundSource.PLAYERS, 1.5F, 0.8F);
            sl.playSound(null, target.blockPosition(), ModSounds.ZAP.get(), SoundSource.PLAYERS, 1.2F, 0.7F);
            attacker.heal(8F);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack st = p.getItemInHand(hand);
        if (p.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(st);
        if (!level.isClientSide && level instanceof ServerLevel sl) {
            p.getCooldowns().addCooldown(this, 40);
            Vec3 look = p.getLookAngle();
            Vec3 start = p.getEyePosition().add(look.scale(1.5)).add(0, -0.4, 0);
            FxEntity.spawn(sl, FxEntity.BEAM, start, 0xFFE070, 55F, 14, -1, 170F, p, look, 0);
            FxEntity.spawn(sl, FxEntity.FLASH, start, 0xFFFFFF, 2.5F, 6, 0, null);
            sl.playSound(null, p.blockPosition(), ModSounds.SLASH.get(), SoundSource.PLAYERS, 2.5F, 0.7F);
            sl.playSound(null, p.blockPosition(), ModSounds.ZAP.get(), SoundSource.PLAYERS, 2F, 0.6F);
            p.displayClientMessage(Component.literal("§e⚔ CHOSEN SLASH"), true);
        }
        return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> t, TooltipFlag f) {
        t.add(Component.literal("§6ดาบผู้ถูกเลือก §7— Sword of the Chosen"));
        t.add(Component.literal("§7ฟันครั้งเดียว: §c550 ดาเมจ §7(ฆ่า Warden ได้ในทีเดียว)"));
        t.add(Component.literal("§7คลิกขวา: §eChosen Slash §7ปล่อยคลื่นดาบพุ่งไกล 55 บล็อก"));
        t.add(Component.literal("§7ทุกการโจมตีดูดเลือดคืน + ถือไว้ได้พลัง/ความเร็ว/ฟื้นฟู"));
    }
}
