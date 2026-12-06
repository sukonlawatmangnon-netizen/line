package com.forgottengreat.entity;

import com.forgottengreat.ModEntities;
import com.forgottengreat.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.network.NetworkHooks;

public class ChosenArrowEntity extends AbstractArrow {
    public ChosenArrowEntity(EntityType<? extends ChosenArrowEntity> type, Level level) {
        super(type, level);
    }

    public ChosenArrowEntity(Level level, LivingEntity shooter) {
        super(ModEntities.CHOSEN_ARROW.get(), shooter, level);
    }

    @Override protected ItemStack getPickupItem() { return ItemStack.EMPTY; }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            for (int i = 0; i < 2; i++) {
                level().addParticle(ParticleTypes.END_ROD, getX() + (random.nextDouble() - 0.5) * 0.2, getY() + (random.nextDouble() - 0.5) * 0.2, getZ() + (random.nextDouble() - 0.5) * 0.2, 0, 0, 0);
            }
            level().addParticle(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 0, 0, 0);
        } else if (tickCount > 120) {
            discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult r) {
        super.onHitEntity(r);
        if (level() instanceof ServerLevel sl) {
            FxEntity.spawn(sl, FxEntity.FLASH, r.getLocation(), 0x80E8FF, 3.2F, 9, 0, null);
            sl.playSound(null, blockPosition(), ModSounds.ZAP.get(), SoundSource.PLAYERS, 1.2F, 1.3F);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult r) {
        if (level() instanceof ServerLevel sl) {
            FxEntity.spawn(sl, FxEntity.FLASH, r.getLocation(), 0x80E8FF, 2.2F, 7, 0, null);
            discard();
        }
    }
}
