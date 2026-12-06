package com.forgottengreat.entity;

import com.forgottengreat.GreatData;
import com.forgottengreat.ModSounds;
import com.forgottengreat.event.GreatManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.EnumSet;
import java.util.List;

/** "อยากยิ่งใหญ่" - the grey sheep that follows the player around. */
public class GreySheepEntity extends Sheep {
    private static final EntityDataAccessor<Integer> KILLS = SynchedEntityData.defineId(GreySheepEntity.class, EntityDataSerializers.INT);

    private static final String[] WARN = {
            "§e⚠ นั่นคือเพื่อนของเจ้านะ... อย่าทำร้ายมันเลย",
            "§6⚠ มันเชื่อใจเจ้ามาตลอด... อย่าทำอีก",
            "§6⚠ ความไว้ใจของมันกำลังร้าวราน...",
            "§c⚠ แววตาของมันเริ่มเปลี่ยนไป...",
            "§c⚠ มีบางสิ่งใต้ผืนป่ากำลังตื่นขึ้น...",
            "§4⚠ อย่าทำให้ 'มัน' โกรธ!",
            "§4⚠ แกะตัวนี้ไม่ใช่แกะธรรมดา! หยุดเดี๋ยวนี้!",
            "§4§l⚠ ผืนดินกำลังสั่นสะเทือน... หยุดเถอะ!",
            "§4§l⚠ เหลืออีกเพียงเล็กน้อยเท่านั้น...",
            "§4§l⚠ ถ้าเจ้าฆ่ามันอีกครั้ง... ทุกอย่างจะจบลง"
    };

    private int betrayalTicks;
    private int lastPet = -100;
    private int lastWarn = -100;

    public GreySheepEntity(EntityType<? extends Sheep> type, Level level) {
        super(type, level);
        this.setColor(DyeColor.GRAY);
        this.setPersistenceRequired();
        this.setCustomName(Component.translatable("entity.forgottengreat.grey_sheep")
                .withStyle(Style.EMPTY.withBold(true).withColor(0xF0C860)));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(KILLS, 0);
    }

    public int getKills() { return this.entityData.get(KILLS); }
    public boolean isBetraying() { return betrayalTicks > 0; }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.getAvailableGoals().removeIf(w -> {
            Goal g = w.getGoal();
            return g instanceof PanicGoal || g instanceof BreedGoal || g instanceof TemptGoal
                    || g instanceof FollowParentGoal || g instanceof WaterAvoidingRandomStrollGoal;
        });
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.3, true));
        this.goalSelector.addGoal(2, new FollowOwnerGoal(this));
        this.targetSelector.addGoal(1, new DefendOwnerGoal(this));
    }

    public ServerPlayer getOwner() {
        if (!(level() instanceof ServerLevel sl)) return null;
        GreatData d = GreatData.get(sl.getServer());
        if (d.owner == null) return null;
        return sl.getServer().getPlayerList().getPlayer(d.owner);
    }

    @Override public boolean readyForShearing() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean canBeLeashed(Player p) { return false; }
    @Override public ResourceLocation getDefaultLootTable() { return BuiltInLootTables.EMPTY; }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || betrayalTicks > 0) return InteractionResult.PASS;
        ItemStack st = player.getItemInHand(hand);
        if (st.is(Items.WHEAT)) {
            if (!level().isClientSide) {
                if (!player.getAbilities().instabuild) st.shrink(1);
                heal(8.0F);
                happy(player, "§7(อยากยิ่งใหญ่ เคี้ยวข้าวสาลีอย่างมีความสุข...)");
                this.getJumpControl().jump();
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (st.isEmpty()) {
            if (!level().isClientSide && tickCount - lastPet > 15) {
                lastPet = tickCount;
                if (player.isShiftKeyDown()) {
                    this.getJumpControl().jump();
                    this.setDeltaMovement(this.getDeltaMovement().add(0, 0.55, 0));
                    happy(player, "§7(อยากยิ่งใหญ่ กระโดดเล่นไปกับเจ้าอย่างร่าเริง!)");
                } else {
                    heal(2.0F);
                    happy(player, "§7(เจ้าลูบหัวอยากยิ่งใหญ่... มันดูมีความสุขมาก)");
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return InteractionResult.PASS;
    }

    private void happy(Player p, String msg) {
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.HEART, getX(), getY() + 1.4, getZ(), 7, 0.4, 0.3, 0.4, 0.02);
            sl.playSound(null, blockPosition(), SoundEvents.SHEEP_AMBIENT, SoundSource.NEUTRAL, 1.0F, 1.35F);
        }
        p.displayClientMessage(Component.literal(msg), true);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide) return false;
        if (betrayalTicks > 0) return false;
        boolean bypass = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (!(source.getEntity() instanceof Player) && !bypass) return false;
        if (source.getEntity() instanceof ServerPlayer sp) {
            GreatData d = GreatData.get(sp.getServer());
            // the tenth "death" is not a death: it is the beginning of the end
            if (d.kills >= 9 && !d.bossSpawned && getHealth() - amount <= 0) {
                betrayalTicks = 1;
                setHealth(getMaxHealth());
                setNoAi(true);
                return false;
            }
            if (tickCount - lastWarn > 12) {
                lastWarn = tickCount;
                String w = WARN[Math.min(d.kills, WARN.length - 1)];
                sp.displayClientMessage(Component.literal(w), true);
                sp.sendSystemMessage(Component.literal(w));
                playSound(ModSounds.BLEAT.get(), 1.0F, Math.max(0.5F, 1.1F - d.kills * 0.06F));
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel sl && betrayalTicks == 0) {
            GreatManager.onSheepDied(sl, this, source.getEntity() instanceof Player);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        GreatData d = GreatData.get(sl.getServer());
        if (isDeadOrDying()) return;
        if (d.sheep != null && !d.sheep.equals(getUUID()) && betrayalTicks == 0) {
            this.discard(); // there can only be one
            return;
        }
        d.lastSeen = sl.getServer().getTickCount();
        if (tickCount % 20 == 0) this.entityData.set(KILLS, d.kills);
        if (betrayalTicks > 0) betrayal(sl, d);
    }

    private void betrayal(ServerLevel sl, GreatData d) {
        int t = betrayalTicks++;
        Player nearest = sl.getNearestPlayer(this, 40);
        if (nearest != null) {
            double dx = nearest.getX() - getX(), dz = nearest.getZ() - getZ();
            float yaw = (float) (Math.atan2(dz, dx) * 57.2958) - 90F;
            setYRot(yaw); yBodyRot = yaw; yHeadRot = yaw;
        }
        if (t == 1) {
            playSound(ModSounds.CHARGE.get(), 3.0F, 0.6F);
            FxEntity.spawn(sl, FxEntity.CHARGE, position().add(0, 0.8, 0), 0xFFB030, 9F, 150, 0, null);
        }
        switch (t) {
            case 5 -> GreatManager.say(sl, position(), "อยากยิ่งใหญ่", "§e", "…เจ้าฆ่าข้ามาเก้าครั้งแล้วนะ");
            case 45 -> GreatManager.say(sl, position(), "อยากยิ่งใหญ่", "§e", "ข้ายกโทษให้เจ้าทุกครั้ง… ข้าเฝ้ารอ… ข้าเชื่อใจเจ้าเสมอมา");
            case 90 -> GreatManager.say(sl, position(), "อยากยิ่งใหญ่", "§6", "แต่ความไว้ใจนั้น… มันแตกสลายไปหมดแล้ว");
            case 125 -> {
                GreatManager.say(sl, position(), "อยากยิ่งใหญ่", "§4§l", "ข้าจะไม่ทนอีกต่อไป!!!");
                playSound(ModSounds.ROAR.get(), 4.0F, 0.5F);
                FxEntity.spawn(sl, FxEntity.RING, position(), 0xFFB030, 14F, 30, 0, null);
            }
            default -> {}
        }
        if (t % 4 == 0) {
            double a = random.nextDouble() * Math.PI * 2;
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX() + Math.cos(a) * 3, getY() + 0.2, getZ() + Math.sin(a) * 3, 3, 0.1, 1.5, 0.1, 0.05);
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.2, getZ(), 4, 0.6, 0.8, 0.6, 0.15);
        }
        if (t > 20) setDeltaMovement(0, 0.04 + t * 0.0003, 0);
        if (t >= 150) {
            Vec3 p = position();
            float yaw = getYRot();
            this.discard();
            GreatManager.spawnBoss(sl, p, yaw);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
    }

    @Override
    public Component getTypeName() {
        return Component.translatable("entity.forgottengreat.grey_sheep");
    }

    // ---------------------------------------------------------------- goals
    static class FollowOwnerGoal extends Goal {
        private final GreySheepEntity s;
        private ServerPlayer owner;
        private int recalc;

        FollowOwnerGoal(GreySheepEntity s) {
            this.s = s;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            owner = s.getOwner();
            if (owner == null || owner.isSpectator() || owner.level() != s.level() || s.isBetraying()) return false;
            return s.distanceToSqr(owner) > 12.0;
        }

        @Override
        public boolean canContinueToUse() {
            return owner != null && owner.isAlive() && owner.level() == s.level() && s.distanceToSqr(owner) > 5.0 && !s.isBetraying();
        }

        @Override
        public void start() { recalc = 0; }

        @Override
        public void stop() { s.getNavigation().stop(); }

        @Override
        public void tick() {
            s.getLookControl().setLookAt(owner, 10F, s.getMaxHeadXRot());
            if (--recalc > 0) return;
            recalc = 8;
            double dist = s.distanceToSqr(owner);
            if (dist > 18 * 18) {
                for (int i = 0; i < 12; i++) {
                    double x = owner.getX() + (s.getRandom().nextDouble() - 0.5) * 6;
                    double z = owner.getZ() + (s.getRandom().nextDouble() - 0.5) * 6;
                    s.moveTo(x, owner.getY(), z, s.getYRot(), s.getXRot());
                    if (s.level().noCollision(s)) break;
                    s.moveTo(owner.getX(), owner.getY(), owner.getZ());
                }
                s.getNavigation().stop();
            } else {
                s.getNavigation().moveTo(owner, dist > 100 ? 1.6 : 1.2);
            }
        }
    }

    static class DefendOwnerGoal extends TargetGoal {
        private final GreySheepEntity s;
        private net.minecraft.world.entity.LivingEntity cand;

        DefendOwnerGoal(GreySheepEntity s) {
            super(s, false);
            this.s = s;
        }

        private boolean valid(net.minecraft.world.entity.LivingEntity t) {
            return t != null && t.isAlive() && !(t instanceof Player) && !(t instanceof GreySheepEntity)
                    && !(t instanceof TamableAnimal ta && ta.isTame());
        }

        @Override
        public boolean canUse() {
            Player o = s.getOwner();
            if (o == null || s.isBetraying()) return false;
            var t = o.getLastHurtByMob();
            if (valid(t) && o.tickCount - o.getLastHurtByMobTimestamp() < 200) { cand = t; return true; }
            t = o.getLastHurtMob();
            if (valid(t) && o.tickCount - o.getLastHurtMobTimestamp() < 100) { cand = t; return true; }
            List<Mob> ms = s.level().getEntitiesOfClass(Mob.class, o.getBoundingBox().inflate(16), m -> m.getTarget() == o && valid(m));
            if (ms.isEmpty()) return false;
            cand = ms.get(0);
            return true;
        }

        @Override
        public void start() {
            s.setTarget(cand);
            super.start();
        }
    }
}
