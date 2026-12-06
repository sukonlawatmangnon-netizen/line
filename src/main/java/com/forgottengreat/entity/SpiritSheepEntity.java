package com.forgottengreat.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraftforge.network.NetworkHooks;

/** A ghostly sheep summoned by the Ancient Guardian (phase 2). */
public class SpiritSheepEntity extends Sheep {
    private int life = 500;

    public SpiritSheepEntity(EntityType<? extends Sheep> type, Level level) {
        super(type, level);
        this.setColor(DyeColor.LIGHT_BLUE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.36)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.FOLLOW_RANGE, 60.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.getAvailableGoals().removeIf(w -> {
            Goal g = w.getGoal();
            return g instanceof PanicGoal || g instanceof BreedGoal || g instanceof TemptGoal || g instanceof FollowParentGoal;
        });
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.5, true));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override public boolean readyForShearing() { return false; }
    @Override public ResourceLocation getDefaultLootTable() { return BuiltInLootTables.EMPTY; }
    @Override public boolean shouldDropExperience() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return true; }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof ForgottenOneEntity) return false;
        return super.hurt(source, amount);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel sl) {
            if (--life <= 0) {
                sl.sendParticles(ParticleTypes.SOUL, getX(), getY() + 0.8, getZ(), 12, 0.4, 0.5, 0.4, 0.05);
                discard();
                return;
            }
            if (tickCount % 3 == 0) sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 0.6, getZ(), 1, 0.3, 0.3, 0.3, 0.01);
        }
    }
}
