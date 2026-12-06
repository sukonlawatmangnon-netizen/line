package com.forgottengreat.item;

import com.forgottengreat.ModSounds;
import com.forgottengreat.entity.ChosenArrowEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** ธนูผู้ถูกเลือก - infinite ammo, piercing, gravity-less, devastating. */
public class ChosenBowItem extends BowItem {
    public ChosenBowItem() {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
    }

    @Override public boolean isFoil(ItemStack s) { return true; }
    @Override public boolean isDamageable(ItemStack stack) { return false; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack st = player.getItemInHand(hand);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(st);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player)) return;
        int charge = this.getUseDuration(stack) - timeLeft;
        float power = BowItem.getPowerForTime(charge);
        if (power < 0.1F) return;
        if (!level.isClientSide) {
            for (int i = -1; i <= 1; i++) {
                ChosenArrowEntity a = new ChosenArrowEntity(level, player);
                a.shootFromRotation(player, player.getXRot(), player.getYRot() + i * 5F, 0F, power * 5.0F, 0F);
                a.setBaseDamage(i == 0 ? 90.0 : 45.0);
                a.setCritArrow(power >= 1F);
                a.setPierceLevel((byte) 5);
                a.setNoGravity(true);
                a.pickup = AbstractArrow.Pickup.DISALLOWED;
                level.addFreshEntity(a);
            }
            level.playSound(null, player.blockPosition(), ModSounds.SLASH.get(), SoundSource.PLAYERS, 1.5F, 1.4F);
            level.playSound(null, player.blockPosition(), ModSounds.ZAP.get(), SoundSource.PLAYERS, 1.5F, 1.0F);
        }
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> t, TooltipFlag f) {
        t.add(Component.literal("§bธนูผู้ถูกเลือก §7— Bow of the Chosen"));
        t.add(Component.literal("§7ไม่ต้องใช้ลูกธนู • ยิง 3 ดอกทะลุเป้าหมาย • ไม่ตกพื้น"));
        t.add(Component.literal("§7ดอกกลาง: §c~450 ดาเมจ §7ต่อเป้าหมาย"));
    }
}
