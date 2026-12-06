package com.forgottengreat.item;

import com.forgottengreat.ModSounds;
import com.forgottengreat.entity.FxEntity;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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

/** Judgment - the gravity blade of the Forgotten Great One. */
public class JudgmentItem extends SwordItem {
    public JudgmentItem() {
        super(LegendTier.INSTANCE, 0, -2.2F, new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
    }

    private static UUID u(String s) { return UUID.nameUUIDFromBytes(("forgottengreat:judgment" + s).getBytes()); }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) return super.getDefaultAttributeModifiers(slot);
        ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
        b.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", 79.0, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", -2.2, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.MAX_HEALTH, new AttributeModifier(u("hp"), "Judgment health", 40.0, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.ARMOR, new AttributeModifier(u("armor"), "Judgment armor", 14.0, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(u("tough"), "Judgment toughness", 8.0, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(u("kb"), "Judgment kb", 0.5, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(u("spd"), "Judgment speed", 0.2, AttributeModifier.Operation.MULTIPLY_BASE));
        b.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(u("reach"), "Judgment reach", 2.5, AttributeModifier.Operation.ADDITION));
        return b.build();
    }

    @Override public boolean isFoil(ItemStack s) { return true; }
    @Override public boolean isDamageable(ItemStack stack) { return false; }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.level().isClientSide && attacker.level() instanceof ServerLevel sl) {
            // gravity: crush the target and drag its neighbours in
            target.push(0, -0.9, 0);
            target.hurtMarked = true;
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(5))) {
                if (e == target || e == attacker || !FxEntity.canHit(attacker, e)) continue;
                Vec3 to = target.position().subtract(e.position()).normalize().scale(0.7);
                e.setDeltaMovement(e.getDeltaMovement().add(to.x, 0.1, to.z));
                e.hurtMarked = true;
            }
            FxEntity.spawn(sl, FxEntity.RING, target.position().add(0, 0.1, 0), 0xA060FF, 7F, 14, 0, null);
            FxEntity.spawn(sl, FxEntity.FLASH, target.position().add(0, target.getBbHeight() * 0.5, 0), 0xD0A0FF, 2.5F, 8, 0, null);
            sl.sendParticles(ParticleTypes.REVERSE_PORTAL, target.getX(), target.getY() + 1, target.getZ(), 24, 0.5, 0.8, 0.5, 0.2);
            sl.playSound(null, target.blockPosition(), ModSounds.WAVE.get(), SoundSource.PLAYERS, 1.2F, 1.5F);
            attacker.heal(3F);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack st = p.getItemInHand(hand);
        if (p.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(st);
        if (!level.isClientSide && level instanceof ServerLevel sl) {
            p.getCooldowns().addCooldown(this, 120);
            Vec3 c = p.position();
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(16, 6, 16))) {
                if (!FxEntity.canHit(p, e)) continue;
                Vec3 to = c.subtract(e.position()).multiply(1, 0, 1);
                if (to.lengthSqr() > 0.01) to = to.normalize();
                e.setDeltaMovement(to.x * 1.5, 0.35, to.z * 1.5);
                e.hurtMarked = true;
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 4));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 2));
            }
            FxEntity.spawn(sl, FxEntity.CHARGE, c.add(0, 1, 0), 0xA060FF, 16F, 14, 0, null);
            FxEntity.spawn(sl, FxEntity.RING, c.add(0, 0.1, 0), 0xC090FF, 18F, 26, 55F, p);
            FxEntity.spawn(sl, FxEntity.FLASH, c.add(0, 1, 0), 0xFFFFFF, 5F, 10, 0, null);
            sl.playSound(null, p.blockPosition(), ModSounds.CHARGE.get(), SoundSource.PLAYERS, 3F, 0.6F);
            sl.playSound(null, p.blockPosition(), ModSounds.WAVE.get(), SoundSource.PLAYERS, 3F, 0.7F);
            p.displayClientMessage(Component.literal("§5⚫ GRAVITY CRUSH"), true);
        }
        return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> t, TooltipFlag f) {
        t.add(Component.literal("§5Judgment §7— ดาบแห่งแรงโน้มถ่วง"));
        t.add(Component.literal("§7ตี: §fบดขยี้เป้าหมาย ดึงศัตรูรอบข้างเข้าหากัน + ดูดเลือด"));
        t.add(Component.literal("§7คลิกขวา: §5Gravity Crush §7ดึงศัตรูทั้งหมดเข้ามาแล้วระเบิดคลื่นแรงโน้มถ่วง"));
        t.add(Component.literal("§7ถือไว้: §a+40 เลือด §9+14 เกราะ §c+พลังโจมตี §bความเร็ว"));
        t.add(Component.literal("§7กันไฟ • มองเห็นกลางคืน • ดำน้ำ • ฟื้นฟู"));
    }
}
