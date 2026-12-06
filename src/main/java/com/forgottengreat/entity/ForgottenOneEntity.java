package com.forgottengreat.entity;

import com.forgottengreat.GreatData;
import com.forgottengreat.ModItems;
import com.forgottengreat.ModSounds;
import com.forgottengreat.ModEntities;
import com.forgottengreat.event.GreatManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.*;

/**
 * ผู้ยิ่งใหญ่ที่ถูกลืม - The Forgotten Great One.
 * Phase 1: Golem-sheep. Phase 2: Ancient Guardian (giant ram). Phase 3: the Colossus.
 */
public class ForgottenOneEntity extends Monster {
    public static final int[] MAX_HP = {600, 1500, 4000};

    // attack ids (also synced for client animation)
    public static final int IDLE = 0, CHARGE = 1, MELEE = 2, SLAM = 3, SUMMON = 4, VOLLEY = 5, DOMINION = 6,
            STOMP3 = 7, SWIPE = 8, METEOR = 9, GRAVITY = 10, GAZE = 11, ULTIMATE = 12, STUN = 13;

    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(ForgottenOneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ATTACK = SynchedEntityData.defineId(ForgottenOneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TRANSFORM = SynchedEntityData.defineId(ForgottenOneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SHAKE = SynchedEntityData.defineId(ForgottenOneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> AURA = SynchedEntityData.defineId(ForgottenOneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DOMINION_ON = SynchedEntityData.defineId(ForgottenOneEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> INTRO = SynchedEntityData.defineId(ForgottenOneEntity.class, EntityDataSerializers.INT);

    private final ServerBossEvent bossEvent = new ServerBossEvent(Component.translatable("boss.forgottengreat.phase1"),
            BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);

    // server state
    private int atkTick, cooldown = 60, transformTicks, dominionTicks, dominionUses, ultUses, noHurtTicks, stunTicks;
    private int stompsDone;
    private Vec3 chargeDir = Vec3.ZERO;
    private Vec3 domCenter = Vec3.ZERO;
    private FxEntity dome;
    private final Set<Integer> dashHit = new HashSet<>();
    private final Map<UUID, Integer> attackers = new HashMap<>();
    private boolean aggroWarned;

    // client state
    private int lastAtk;
    private int animTime;

    public ForgottenOneEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 600;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HP[0])
                .add(Attributes.ATTACK_DAMAGE, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 96.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.ARMOR_TOUGHNESS, 2.0);
    }

    // ------------------------------------------------------------- data
    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(PHASE, 1);
        entityData.define(ATTACK, 0);
        entityData.define(TRANSFORM, 0);
        entityData.define(SHAKE, 0);
        entityData.define(AURA, 0F);
        entityData.define(DOMINION_ON, false);
        entityData.define(INTRO, 0);
    }

    public int getPhase() { return entityData.get(PHASE); }
    public int getAttackId() { return entityData.get(ATTACK); }
    public int getTransformTicks() { return entityData.get(TRANSFORM); }
    public int getShake() { return entityData.get(SHAKE); }
    public float getAura() { return entityData.get(AURA); }
    public boolean isDominion() { return entityData.get(DOMINION_ON); }
    public int getIntro() { return entityData.get(INTRO); }
    public float getAnimTime(float partial) { return animTime + partial; }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (PHASE.equals(key)) refreshDimensions();
        super.onSyncedDataUpdated(key);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        int p = 1;
        try { p = getPhase(); } catch (Exception ignored) { }
        return switch (p) {
            case 2 -> EntityDimensions.fixed(7.0F, 11.0F);
            case 3 -> EntityDimensions.fixed(13.0F, 27.0F);
            default -> EntityDimensions.fixed(1.9F, 3.2F);
        };
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions dim) {
        return dim.height * 0.85F;
    }

    public void setPhase(int p) {
        entityData.set(PHASE, p);
        refreshDimensions();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(MAX_HP[p - 1]);
        bossEvent.setName(Component.translatable("boss.forgottengreat.phase" + p));
        bossEvent.setColor(p == 1 ? BossEvent.BossBarColor.YELLOW : p == 2 ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.RED);
        bossEvent.setOverlay(p == 3 ? BossEvent.BossBarOverlay.NOTCHED_12 : BossEvent.BossBarOverlay.NOTCHED_6);
        getAttribute(Attributes.ARMOR).setBaseValue(p == 1 ? 6 : p == 2 ? 10 : 14);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(p == 1 ? 20 : p == 2 ? 24 : 10);
        this.xpReward = 600 * p;
    }

    // ------------------------------------------------------------- lifecycle
    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance diff,
                                                                   MobSpawnType type, net.minecraft.world.entity.SpawnGroupData data, CompoundTag tag) {
        setPhase(1);
        setHealth(getMaxHealth());
        startIntro();
        return super.finalizeSpawn(level, diff, type, data, tag);
    }

    public void startIntro() {
        entityData.set(INTRO, 90);
        setPhase(1);
        setHealth(getMaxHealth());
    }

    @Override
    public void startSeenByPlayer(ServerPlayer p) {
        super.startSeenByPlayer(p);
        bossEvent.addPlayer(p);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer p) {
        super.stopSeenByPlayer(p);
        bossEvent.removePlayer(p);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", getPhase());
        tag.putInt("DomUses", dominionUses);
        tag.putInt("UltUses", ultUses);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Phase")) {
            float hp = getHealth();
            setPhase(Mth.clamp(tag.getInt("Phase"), 1, 3));
            setHealth(Math.min(hp, getMaxHealth()));
        }
        dominionUses = tag.getInt("DomUses");
        ultUses = tag.getInt("UltUses");
    }

    @Override public void remove(RemovalReason reason) {
        bossEvent.removeAllPlayers();
        if (dome != null) dome.discard();
        super.remove(reason);
    }

    // ------------------------------------------------------------- misc overrides
    @Override public boolean isPushable() { return false; }
    @Override public boolean canBeAffected(MobEffectInstance e) { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return false; }
    @Override public boolean ignoreExplosion() { return true; }
    @Override public boolean canBreatheUnderwater() { return true; }
    @Override public boolean isPushedByFluid() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return true; }
    @Override public boolean canChangeDimensions() { return false; }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(getPhase() * 4.0);
    }

    @Override
    protected void doPush(Entity e) { }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (level().isClientSide || isDeadOrDying()) return false;
        if (getIntro() > 0 || transformTicks > 0) return false;
        if (source.getEntity() == this) return false;
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_EXPLOSION)) amount *= 0.2F;
        // cap: no weapon, however strong, can delete a phase in one hit - but every weapon always connects
        float cap = Math.max(1F, getMaxHealth() * 0.04F);
        amount = Math.min(amount, cap);
        if (getPhase() < 3 && getHealth() - amount <= 1.0F) amount = Math.max(0F, getHealth() - 1.0F);
        boolean r = super.hurt(source, amount);
        if (r) {
            invulnerableTime = 4;
            noHurtTicks = 0;
            if (source.getEntity() instanceof LivingEntity a && !(a instanceof ForgottenOneEntity)) attackers.put(a.getUUID(), tickCount);
        }
        if (getPhase() < 3 && getHealth() <= 1.5F && transformTicks == 0) beginTransform();
        return r;
    }

    // ------------------------------------------------------------- tick
    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            int a = getAttackId();
            if (a != lastAtk) { lastAtk = a; animTime = 0; } else animTime++;
        }
    }

    @Override
    public void aiStep() {
        if (level().isClientSide) clientFx();
        super.aiStep();
    }

    private void clientFx() {
        int p = getPhase();
        if (p == 1 && random.nextInt(3) == 0) {
            level().addParticle(ParticleTypes.END_ROD, getX() + (random.nextDouble() - 0.5) * 2, getY() + random.nextDouble() * 3, getZ() + (random.nextDouble() - 0.5) * 2, 0, 0.03, 0);
        }
        if (p == 2) {
            for (int i = 0; i < 3; i++) {
                level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getX() + (random.nextDouble() - 0.5) * 8, getY() + random.nextDouble() * 10, getZ() + (random.nextDouble() - 0.5) * 8, 0, 0.06, 0);
            }
            if (random.nextInt(2) == 0)
                level().addParticle(ParticleTypes.END_ROD, getX() + (random.nextDouble() - 0.5) * 9, getY() + random.nextDouble() * 10, getZ() + (random.nextDouble() - 0.5) * 9, 0, 0.1, 0);
        }
        if (p == 3) {
            for (int i = 0; i < 4; i++) {
                level().addParticle(ParticleTypes.CLOUD, getX() + (random.nextDouble() - 0.5) * 20, getY() + random.nextDouble() * 4, getZ() + (random.nextDouble() - 0.5) * 20, 0, 0.02, 0);
            }
            if (random.nextInt(2) == 0)
                level().addParticle(ParticleTypes.SNOWFLAKE, getX() + (random.nextDouble() - 0.5) * 24, getY() + random.nextDouble() * 26, getZ() + (random.nextDouble() - 0.5) * 24, 0, -0.05, 0);
        }
    }

    // ------------------------------------------------------------- helpers
    private ServerLevel sl() { return (ServerLevel) level(); }

    private Vec3 fwd() {
        float y = getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(y), 0, Mth.cos(y));
    }

    private void shake(int n) {
        if (entityData.get(SHAKE) < n) entityData.set(SHAKE, n);
    }

    private void say(String text) {
        GreatManager.say(sl(), position(), "ผู้ยิ่งใหญ่ที่ถูกลืม", "§5§l", text);
    }

    private void title(String main, String sub) {
        GreatManager.title(sl(), position(), Component.literal(main), Component.literal(sub), 10, 70, 20);
    }

    private void sound(net.minecraft.sounds.SoundEvent s, float vol, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), s, SoundSource.HOSTILE, vol, pitch);
    }

    private Vec3 headPos() {
        int p = getPhase();
        Vec3 f = fwd();
        return switch (p) {
            case 1 -> position().add(0, 2.5, 0).add(f.scale(0.9));
            case 2 -> position().add(0, 7.5, 0).add(f.scale(4.8));
            default -> position().add(0, 14, 0).add(f.scale(6.5));
        };
    }

    private boolean isEnemy(LivingEntity e) {
        if (e == this || !e.isAlive() || e instanceof ForgottenOneEntity || e instanceof SpiritSheepEntity) return false;
        if (e instanceof Player p) return !p.isCreative() && !p.isSpectator();
        Integer ts = attackers.get(e.getUUID());
        return ts != null && tickCount - ts < 300;
    }

    private void aoe(Vec3 c, double r, float dmg, double kbH, double kbV) {
        AABB box = new AABB(c.x - r, c.y - 4, c.z - r, c.x + r, c.y + r * 0.8 + 5, c.z + r);
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (!FxEntity.canHit(this, e)) continue;
            double d = Math.sqrt(Mth.square(e.getX() - c.x) + Mth.square(e.getZ() - c.z));
            if (d > r + e.getBbWidth() * 0.5) continue;
            e.hurt(damageSources().mobAttack(this), dmg);
            Vec3 k = e.position().subtract(c).multiply(1, 0, 1);
            if (k.lengthSqr() < 1.0E-4) k = fwd();
            k = k.normalize();
            e.setDeltaMovement(e.getDeltaMovement().add(k.x * kbH, kbV, k.z * kbH));
            e.hurtMarked = true;
        }
    }

    private void fireOrb(Vec3 from, Vec3 to, float dmg, double speed, int color, float size) {
        Vec3 dir = to.subtract(from).normalize();
        FxEntity.spawn(level(), FxEntity.ORB, from, color, size, 90, -1, dmg, this, dir, speed);
    }

    private void end(int cd) {
        atkTick = 0;
        cooldown = cd;
        entityData.set(ATTACK, IDLE);
    }

    private void begin(int id) {
        atkTick = 0;
        entityData.set(ATTACK, id);
        dashHit.clear();
    }

    private void face(LivingEntity t, float speed) {
        Vec3 d = t.position().subtract(position());
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90F;
        setYRot(Mth.approachDegrees(getYRot(), yaw, speed));
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    private double speed() {
        return switch (getPhase()) {
            case 1 -> 0.17;
            case 2 -> 0.5;
            default -> 0.3;
        };
    }

    private void chase(LivingEntity t, double reach) {
        Vec3 d = t.position().subtract(position());
        Vec3 h = new Vec3(d.x, 0, d.z);
        face(t, getPhase() == 3 ? 3F : 7F);
        if (h.length() > reach) {
            Vec3 mv = h.normalize().scale(speed());
            setDeltaMovement(mv.x, getDeltaMovement().y, mv.z);
            if (horizontalCollision && onGround()) setDeltaMovement(getDeltaMovement().x, 0.5, getDeltaMovement().z);
            if (getPhase() == 3 && tickCount % 24 == 0) {
                shake(10);
                sound(ModSounds.STOMP.get(), 4.0F, 0.55F + random.nextFloat() * 0.1F);
            }
        }
    }

    private double reach() {
        return switch (getPhase()) {
            case 1 -> 2.4;
            case 2 -> 8.0;
            default -> 16.0;
        };
    }

    // ------------------------------------------------------------- AI
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bossEvent.setProgress(getHealth() / getMaxHealth());
        if (entityData.get(SHAKE) > 0) entityData.set(SHAKE, entityData.get(SHAKE) - 1);
        int intro = getIntro();
        if (intro > 0) { introTick(intro); return; }
        if (transformTicks > 0) { transformTick(); return; }
        if (isDeadOrDying()) return;

        noHurtTicks++;
        if (tickCount % 20 == 0) {
            float rate = noHurtTicks > 100 ? 0.0025F : 0.0004F;
            heal(getMaxHealth() * rate);
        }
        if (tickCount % 10 == 0) retarget();
        if (getPhase() >= 2 && tickCount % 10 == 0) smash();
        if (getPhase() == 3 && tickCount % 40 == 0) aggroMobs();
        if (dominionTicks > 0) dominionTick();
        updateAura();
        tickAttack();
    }

    private void updateAura() {
        int a = getAttackId();
        float target = switch (a) {
            case CHARGE -> 0.6F;
            case ULTIMATE -> Math.min(1F, atkTick / 140F);
            case DOMINION, GRAVITY, SUMMON -> 0.8F;
            case STUN -> 0.05F;
            default -> getPhase() == 1 ? 0.2F : 0.35F;
        };
        float cur = getAura();
        float nv = Mth.lerp(0.12F, cur, target);
        if (Math.abs(nv - cur) > 0.01F) entityData.set(AURA, nv);
    }

    private void introTick(int intro) {
        entityData.set(INTRO, intro - 1);
        int t = 90 - intro;
        shake(6);
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (t == 1) {
            sound(ModSounds.TRANSFORM.get(), 5F, 0.7F);
            FxEntity.spawn(level(), FxEntity.CHARGE, position().add(0, 1.5, 0), 0xFFC040, 7F, 80, 0, null);
            title("§6§lผู้ยิ่งใหญ่ที่ถูกลืม", "§7THE FORGOTTEN GREAT ONE");
        }
        if (t == 30) say("ข้าคือผู้ที่โลกลืม… และเจ้าคือผู้ที่ทำให้ข้าตื่น!");
        if (t == 60) {
            sound(ModSounds.ROAR.get(), 6F, 0.8F);
            FxEntity.spawn(level(), FxEntity.RING, position(), 0xFFC040, 18F, 30, 0, null);
        }
        if (t % 3 == 0) sl().sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.5, getZ(), 6, 1.2, 1.5, 1.2, 0.1);
        if (intro == 1) { cooldown = 30; Player p = level().getNearestPlayer(this, 60); if (p != null) setTarget(p); }
    }

    private void beginTransform() {
        int next = getPhase() + 1;
        transformTicks = next == 2 ? 110 : 170;
        entityData.set(TRANSFORM, transformTicks);
        atkTick = 0;
        entityData.set(ATTACK, IDLE);
        endDominion();
        sound(ModSounds.TRANSFORM.get(), 6F, next == 2 ? 0.8F : 0.5F);
        if (next == 2) say("เจ้าทำให้ข้าต้องใช้พลังนี้… จงเห็นร่างที่แท้จริงของข้า!");
        else say("ผืนป่านี้เคยเป็นของข้า… สรรพชีวิตทั้งหลาย จงมองดูภัยร้ายตรงหน้า!");
    }

    private void transformTick() {
        transformTicks--;
        entityData.set(TRANSFORM, transformTicks);
        shake(14);
        setDeltaMovement(0, getDeltaMovement().y, 0);
        int next = getPhase() + 1;
        int total = next == 2 ? 110 : 170;
        int t = total - transformTicks;
        entityData.set(AURA, 1F);
        if (t % 4 == 0) {
            double a = random.nextDouble() * Math.PI * 2;
            double r = getBbWidth() * (0.6 + random.nextDouble());
            sl().sendParticles(ParticleTypes.END_ROD, getX() + Math.cos(a) * r, getY() + random.nextDouble() * getBbHeight(), getZ() + Math.sin(a) * r, 4, 0.2, 0.6, 0.2, 0.2);
            sl().sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX() + Math.cos(a) * r, getY() + 0.5, getZ() + Math.sin(a) * r, 3, 0.2, 1.4, 0.2, 0.06);
        }
        if (t == 5) FxEntity.spawn(level(), FxEntity.CHARGE, position().add(0, getBbHeight() * 0.5, 0), next == 2 ? 0x60C8FF : 0xFFE080, next == 2 ? 14F : 30F, total - 20, 0, null);
        if (t % 30 == 0) FxEntity.spawn(level(), FxEntity.RING, position(), next == 2 ? 0x60C8FF : 0xC8E8FF, 16F + t * 0.2F, 24, 0, null);
        if (transformTicks == total / 2) {
            // the moment of change
            setPhase(next);
            setHealth(getMaxHealth());
            FxEntity.spawn(level(), FxEntity.FLASH, position().add(0, getBbHeight() * 0.4, 0), 0xFFFFFF, next == 2 ? 14F : 30F, 20, 0, null);
            FxEntity.spawn(level(), FxEntity.WAVE, position(), next == 2 ? 0x60C8FF : 0xA0D8FF, next == 2 ? 30F : 60F, 40, 0, null);
            sound(ModSounds.ROAR.get(), 8F, next == 2 ? 0.7F : 0.4F);
            sound(ModSounds.WAVE.get(), 8F, 0.6F);
            if (next == 2) title("§b§lผู้พิทักษ์โบราณ", "§7THE ANCIENT GUARDIAN");
            else title("§f§lผู้ยิ่งใหญ่ที่ถูกลืม", "§7§oร่างที่แท้จริง — THE COLOSSUS");
        }
        if (transformTicks <= 0) {
            cooldown = 40;
            if (getPhase() == 3) {
                begin(STOMP3);
                stompsDone = 0;
            }
        }
    }

    private void retarget() {
        LivingEntity cur = getTarget();
        boolean reroll = cur == null || !isEnemy(cur) || tickCount % 60 == 0;
        if (!reroll) return;
        List<LivingEntity> list = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(80, 40, 80), this::isEnemy);
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity e : list) {
            double s = Math.sqrt(distanceToSqr(e)) * (0.7 + random.nextDouble() * 0.6);
            if (attackers.containsKey(e.getUUID()) && tickCount - attackers.get(e.getUUID()) < 100) s *= 0.7;
            if (s < bestScore) { bestScore = s; best = e; }
        }
        setTarget(best);
    }

    private void aggroMobs() {
        Player nearest = level().getNearestPlayer(this, 80);
        if (nearest == null) return;
        List<Mob> mobs = level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(70, 40, 70),
                m -> !(m instanceof ForgottenOneEntity) && !(m instanceof SpiritSheepEntity) && !(m instanceof GreySheepEntity));
        for (Mob m : mobs) {
            Player p = level().getNearestPlayer(m, 60);
            if (p != null && !p.isCreative() && !p.isSpectator() && m.getTarget() == null) m.setTarget(p);
            if (m.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE)) {
                m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 0, false, false));
                m.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 100, 0, false, false));
            }
        }
    }

    private void smash() {
        if (!level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
        AABB b = getBoundingBox().deflate(getBbWidth() * 0.08, 0, getBbWidth() * 0.08);
        int broken = 0;
        int y0 = Mth.floor(getY() + 0.1);
        for (int x = Mth.floor(b.minX); x <= Mth.floor(b.maxX); x++)
            for (int z = Mth.floor(b.minZ); z <= Mth.floor(b.maxZ); z++)
                for (int y = y0; y <= Mth.floor(b.maxY); y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState st = level().getBlockState(pos);
                    if (st.isAir()) continue;
                    float h = st.getDestroySpeed(level(), pos);
                    if (h < 0 || h > 60) continue;
                    level().destroyBlock(pos, false);
                    if (++broken > 90) return;
                }
    }

    // ------------------------------------------------------------- attacks
    private void tickAttack() {
        LivingEntity tgt = getTarget();
        int id = getAttackId();
        if (id == IDLE) {
            if (tgt == null) return;
            chase(tgt, reach() * 0.6);
            if (cooldown > 0) { cooldown--; return; }
            pickAttack(tgt);
            return;
        }
        atkTick++;
        if (tgt != null && id != STUN && id != CHARGE && id != STOMP3 && id != ULTIMATE) face(tgt, 12F);
        switch (id) {
            case CHARGE -> doCharge(tgt);
            case MELEE -> doMelee(tgt);
            case SLAM -> doSlam();
            case SUMMON -> doSummon(tgt);
            case VOLLEY -> doVolley(tgt);
            case DOMINION -> doDominion();
            case STOMP3 -> doStomp3();
            case SWIPE -> doSwipe();
            case METEOR -> doMeteor();
            case GRAVITY -> doGravity();
            case GAZE -> doGaze();
            case ULTIMATE -> doUltimate();
            case STUN -> { setDeltaMovement(0, getDeltaMovement().y, 0); if (--stunTicks <= 0) end(15); }
            default -> end(20);
        }
    }

    private void pickAttack(LivingEntity t) {
        int p = getPhase();
        double d = Math.sqrt(distanceToSqr(t));
        float hp = getHealth() / getMaxHealth();
        int r = random.nextInt(100);
        if (p == 1) {
            if (d < 4.5 && r < 55) begin(MELEE);
            else if (d > 4) begin(CHARGE);
            else begin(MELEE);
        } else if (p == 2) {
            if (dominionTicks <= 0 && ((hp < 0.7F && dominionUses == 0) || (hp < 0.3F && dominionUses == 1))) { dominionUses++; begin(DOMINION); return; }
            int spirits = level().getEntitiesOfClass(SpiritSheepEntity.class, getBoundingBox().inflate(60)).size();
            if (d < 12 && r < 30) begin(MELEE);
            else if (d < 16 && r < 55) begin(SLAM);
            else if (spirits < 3 && r < 75) begin(SUMMON);
            else if (d > 10 && r < 88) begin(VOLLEY);
            else if (d > 6) begin(CHARGE);
            else begin(SLAM);
        } else {
            if ((hp < 0.55F && ultUses == 0) || (hp < 0.2F && ultUses == 1)) { ultUses++; begin(ULTIMATE); return; }
            if (d < 24 && r < 40) begin(SWIPE);
            else if (r < 55) begin(METEOR);
            else if (r < 68) begin(GAZE);
            else if (r < 82) begin(GRAVITY);
            else if (r < 92) { stompsDone = 1; begin(STOMP3); }
            else begin(VOLLEY);
        }
    }

    private void doCharge(LivingEntity t) {
        int p = getPhase();
        int T = p == 1 ? 38 : 26;
        int D = p == 1 ? 24 : 26;
        double sp = p == 1 ? 0.95 : 1.15;
        if (atkTick == 1) sound(ModSounds.CHARGE.get(), 3F, p == 1 ? 0.8F : 0.6F);
        if (atkTick < T) {
            setDeltaMovement(0, getDeltaMovement().y, 0);
            if (t != null && atkTick < T - 10) {
                face(t, 25F);
                Vec3 d = t.position().subtract(position()).multiply(1, 0, 1);
                if (d.lengthSqr() > 0.01) chargeDir = d.normalize();
            }
            if (atkTick == T - 10) {
                // telegraph lane (red) - the dash direction is locked from now on
                FxEntity.spawn(level(), FxEntity.BEAM, position().add(0, 0.25, 0), 0xFF3030, (float) (sp * D), 12, -1, 0F, this, chargeDir, 0);
                sound(ModSounds.ROAR.get(), 2.5F, 1.1F);
            }
            if (atkTick % 6 == 0) sl().sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.2, getZ(), 3, 0.5, 0.1, 0.5, 0.02);
            return;
        }
        if (atkTick < T + D) {
            setDeltaMovement(chargeDir.x * sp, getDeltaMovement().y, chargeDir.z * sp);
            if (horizontalCollision && onGround()) setDeltaMovement(getDeltaMovement().x, 0.55, getDeltaMovement().z);
            float w = getBbWidth();
            AABB box = getBoundingBox().inflate(0.8, 0.2, 0.8).move(chargeDir.scale(w * 0.4));
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, box)) {
                if (dashHit.contains(e.getId()) || !FxEntity.canHit(this, e)) continue;
                dashHit.add(e.getId());
                e.hurt(damageSources().mobAttack(this), p == 1 ? 26F : 30F);
                e.setDeltaMovement(chargeDir.x * 2.4, 0.9, chargeDir.z * 2.4);
                e.hurtMarked = true;
                sound(ModSounds.STOMP.get(), 3F, 0.8F);
            }
            if (atkTick % 2 == 0) sl().sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.2, getZ(), 4, w * 0.3, 0.1, w * 0.3, 0.05);
            // hitting a wall stuns it (a chance to strike back)
            if (horizontalCollision && atkTick > T + 4 && p == 1 && !onGround()) { }
            return;
        }
        if (atkTick == T + D) {
            shake(18);
            sound(ModSounds.STOMP.get(), 4F, 0.6F);
            FxEntity.spawn(level(), FxEntity.RING, position(), 0xFFC060, p == 1 ? 7F : 14F, 14, p == 1 ? 8F : 12F, this);
        }
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (atkTick >= T + D + (p == 1 ? 50 : 18)) end(p == 1 ? 25 : 18);
    }

    private void doMelee(LivingEntity t) {
        int p = getPhase();
        int W = p == 1 ? 18 : 12;
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (atkTick == 2) sound(ModSounds.SLASH.get(), 2F, p == 1 ? 0.6F : 0.4F);
        if (atkTick == W) {
            Vec3 c = position().add(fwd().scale(getBbWidth() * 0.5 + (p == 1 ? 1.4 : 4)));
            aoe(c, p == 1 ? 3.2 : 7.0, p == 1 ? 18F : 20F, 1.0, 0.45);
            shake(8);
            sound(ModSounds.STOMP.get(), 3F, 0.9F);
            sl().sendParticles(ParticleTypes.CRIT, c.x, c.y + 1, c.z, 20, 1.5, 0.8, 1.5, 0.2);
        }
        if (atkTick >= W + (p == 1 ? 20 : 10)) end(p == 1 ? 20 : 10);
    }

    private void doSlam() {
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (atkTick == 1) sound(ModSounds.CHARGE.get(), 4F, 0.7F);
        if (atkTick == 24) {
            shake(24);
            sound(ModSounds.STOMP.get(), 6F, 0.5F);
            sound(ModSounds.WAVE.get(), 5F, 0.8F);
            FxEntity.spawn(level(), FxEntity.RING, position(), 0x80D8FF, 26F, 22, 16F, this);
            FxEntity.spawn(level(), FxEntity.FLASH, position().add(0, 0.5, 0).add(fwd().scale(3)), 0xFFFFFF, 6F, 8, 0, null);
            sl().sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.5, getZ(), 10, 4, 0.5, 4, 0.1);
        }
        if (atkTick >= 44) end(16);
    }

    private void doSummon(LivingEntity t) {
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (atkTick == 1) { sound(ModSounds.SPIRIT.get(), 5F, 0.8F); say("ตื่นเถิด… ฝูงวิญญาณแห่งผืนป่า!"); }
        if (atkTick == 28) {
            sound(ModSounds.ROAR.get(), 4F, 1.0F);
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3 + random.nextDouble() * 0.4;
                double r = 8 + random.nextDouble() * 4;
                Vec3 pos = position().add(Math.cos(a) * r, 0, Math.sin(a) * r);
                SpiritSheepEntity s = new SpiritSheepEntity(ModEntities.SPIRIT_SHEEP.get(), level());
                s.moveTo(pos.x, getY() + 1, pos.z, random.nextFloat() * 360, 0);
                level().addFreshEntity(s);
                if (t != null) s.setTarget(t);
                FxEntity.spawn(level(), FxEntity.FLASH, pos.add(0, 1, 0), 0x70D8FF, 3F, 12, 0, null);
            }
        }
        if (atkTick >= 50) end(30);
    }

    private void doVolley(LivingEntity t) {
        int p = getPhase();
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (atkTick == 1) sound(ModSounds.CHARGE.get(), 3F, 1.2F);
        if (t != null && atkTick >= 20 && atkTick <= 40 && atkTick % 4 == 0) {
            Vec3 from = headPos();
            Vec3 to = t.position().add((random.nextDouble() - 0.5) * 6, t.getBbHeight() * 0.5, (random.nextDouble() - 0.5) * 6);
            fireOrb(from, to, p == 2 ? 10F : 6F, 1.1, p == 2 ? 0x60D0FF : 0xFFE070, 1.5F);
            sound(ModSounds.ZAP.get(), 2F, 0.8F + random.nextFloat() * 0.4F);
        }
        if (atkTick >= 52) end(22);
    }

    private void doDominion() {
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (atkTick == 1) {
            sound(ModSounds.CHARGE.get(), 6F, 0.5F);
            FxEntity.spawn(level(), FxEntity.CHARGE, position().add(0, 5, 0), 0x9040FF, 18F, 70, 0, null);
        }
        if (atkTick == 70) {
            domCenter = position();
            dominionTicks = 800;
            entityData.set(DOMINION_ON, true);
            dome = FxEntity.spawn(level(), FxEntity.DOME, domCenter, 0x8A30FF, 28F, 800, 0, null);
            sound(ModSounds.TRANSFORM.get(), 8F, 0.6F);
            shake(30);
            title("§5§lVoid Dominion", "§7อาณาเขตแห่งความว่างเปล่า");
            say("นี่คือโลกของข้า… ไม่มีใครหนีพ้น!");
        }
        if (atkTick >= 85) end(20);
    }

    private void dominionTick() {
        dominionTicks--;
        double R = 26.5;
        if (domCenter == null) domCenter = position();
        List<Player> players = level().getEntitiesOfClass(Player.class, new AABB(domCenter, domCenter).inflate(120, 80, 120));
        for (Player p : players) {
            if (p.isCreative() || p.isSpectator()) continue;
            double dx = domCenter.x - p.getX(), dz = domCenter.z - p.getZ();
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist > R - 1.0 && dist < R + 40) {
                Vec3 back = new Vec3(dx, 0, dz).normalize();
                p.setDeltaMovement(back.x * 1.1, Math.max(p.getDeltaMovement().y, 0.25), back.z * 1.1);
                p.hurtMarked = true;
                if (tickCount % 10 == 0) p.hurt(damageSources().magic(), 4F);
            }
        }
        if (dominionTicks % 80 == 20) {
            sound(ModSounds.WAVE.get(), 5F, 0.7F);
            shake(18);
            FxEntity.spawn(level(), FxEntity.RING, new Vec3(domCenter.x, getY(), domCenter.z), 0xA040FF, 26F, 44, 14F, this);
        }
        if (dominionTicks % 50 == 0 && !players.isEmpty()) {
            for (int i = 0; i < 3; i++) {
                Player p = players.get(random.nextInt(players.size()));
                if (p.isCreative() || p.isSpectator()) continue;
                Vec3 pos = new Vec3(p.getX() + (random.nextDouble() - 0.5) * 8, p.getY(), p.getZ() + (random.nextDouble() - 0.5) * 8);
                FxEntity.spawn(level(), FxEntity.PILLAR, pos, 0xB060FF, 2.8F, 36, 26, 14F, this, null, 0);
            }
        }
        if (dominionTicks <= 0) endDominion();
    }

    private void endDominion() {
        if (dominionTicks > 0 || isDominion()) {
            dominionTicks = 0;
            entityData.set(DOMINION_ON, false);
            if (dome != null) { dome.discard(); dome = null; }
            if (domCenter != null && !level().isClientSide)
                FxEntity.spawn(level(), FxEntity.FLASH, domCenter.add(0, 2, 0), 0xC090FF, 20F, 16, 0, null);
        }
    }

    private void doStomp3() {
        setDeltaMovement(0, getDeltaMovement().y, 0);
        boolean intro = stompsDone == 0 || transformTicks == 0 && ultUses == 0 && atkTick < 5 && stompsDone < 3;
        int first = 30, gap = 26;
        for (int i = 0; i < 3; i++) {
            if (atkTick == first + i * gap) {
                shake(40);
                sound(ModSounds.STOMP.get(), 10F, 0.45F - i * 0.04F);
                sound(ModSounds.WAVE.get(), 8F, 0.5F);
                FxEntity.spawn(level(), FxEntity.RING, position().add(fwd().scale(5)), i == 2 ? 0xFFE080 : 0xB0E0FF, 34F + i * 8, 34, 10F, this);
                sl().sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1, getZ(), 1, 0, 0, 0, 0);
                if (i == 2) {
                    aggroMobs();
                    if (!aggroWarned) {
                        aggroWarned = true;
                        GreatManager.title(sl(), position(), Component.literal("§c§l⚠ สรรพชีวิตมองเจ้าเป็นภัย ⚠"), Component.literal("§7ทุกสิ่งมีชีวิตจะหันมาต่อต้านเจ้า"), 5, 60, 20);
                        say("ทุกชีวิต… จงกำจัดผู้บุกรุกนี้!");
                    }
                }
            }
        }
        if (atkTick >= first + 2 * gap + 30) end(30);
    }

    private void doSwipe() {
        setDeltaMovement(0, getDeltaMovement().y, 0);
        for (int i = 0; i < 4; i++) {
            int tk = 12 + i * 11;
            if (atkTick == tk - 8) sound(ModSounds.SLASH.get(), 4F, 0.5F + i * 0.05F);
            if (atkTick == tk) {
                Vec3 c = position().add(fwd().scale(getBbWidth() * 0.5 + 3));
                aoe(c, 12.0, 9F, 1.1, 0.45);
                shake(10);
                sound(ModSounds.STOMP.get(), 5F, 0.7F);
                FxEntity.spawn(level(), FxEntity.RING, c.add(0, 0.1, 0), 0xC0E8FF, 12F, 10, 0, null);
                sl().sendParticles(ParticleTypes.POOF, c.x, c.y + 1, c.z, 20, 5, 1, 5, 0.1);
            }
        }
        if (atkTick >= 64) end(18);
    }

    private void doMeteor() {
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (atkTick == 1) { sound(ModSounds.ROAR.get(), 6F, 0.55F); }
        if (atkTick >= 12 && atkTick <= 72 && atkTick % 4 == 0) {
            List<LivingEntity> list = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(70, 30, 70), this::isEnemy);
            if (!list.isEmpty()) {
                LivingEntity e = list.get(random.nextInt(list.size()));
                Vec3 pos = new Vec3(e.getX() + (random.nextDouble() - 0.5) * 7, e.getY(), e.getZ() + (random.nextDouble() - 0.5) * 7);
                FxEntity.spawn(level(), FxEntity.PILLAR, pos, 0xA8E4FF, 3.2F, 34, 24, 12F, this, null, 0);
            }
        }
        if (atkTick >= 90) end(20);
    }

    private void doGravity() {
        setDeltaMovement(0, getDeltaMovement().y, 0);
        Vec3 center = position().add(0, 1, 0);
        if (atkTick == 1) {
            sound(ModSounds.CHARGE.get(), 8F, 0.4F);
            FxEntity.spawn(level(), FxEntity.CHARGE, position().add(0, 10, 0), 0x8070FF, 26F, 64, 0, null);
        }
        if (atkTick <= 64) {
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(45, 25, 45))) {
                if (!FxEntity.canHit(this, e) || e instanceof Mob) continue;
                Vec3 to = center.subtract(e.position()).multiply(1, 0, 1);
                if (to.length() < getBbWidth() * 0.5) continue;
                to = to.normalize().scale(0.14);
                e.setDeltaMovement(e.getDeltaMovement().add(to.x, 0, to.z));
                e.hurtMarked = true;
            }
        }
        if (atkTick == 66) {
            shake(30);
            sound(ModSounds.WAVE.get(), 8F, 0.6F);
            sound(ModSounds.STOMP.get(), 8F, 0.4F);
            FxEntity.spawn(level(), FxEntity.RING, position(), 0x9080FF, 30F, 26, 18F, this);
            FxEntity.spawn(level(), FxEntity.FLASH, position().add(0, 2, 0), 0xC0B0FF, 14F, 14, 0, null);
        }
        if (atkTick >= 84) end(24);
    }

    private void doGaze() {
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (atkTick == 1) sound(ModSounds.CHARGE.get(), 5F, 1.0F);
        if (atkTick >= 24 && atkTick <= 66 && atkTick % 3 == 0) {
            Vec3 f = fwd();
            Vec3 side = new Vec3(-f.z, 0, f.x);
            Vec3 base = position().add(f.scale(7.0)).add(0, 15.0, 0);
            Vec3[] eyes = {base.add(side.scale(-3.5)).add(0, 1.5, 0), base.add(side.scale(3.0)).add(0, -1.0, 0),
                    base.add(side.scale(5.2)).add(0, 0.8, 0), base.add(side.scale(5.0)).add(0, -2.2, 0)};
            List<LivingEntity> list = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(70, 30, 70), this::isEnemy);
            if (!list.isEmpty()) {
                for (Vec3 eye : eyes) {
                    LivingEntity e = list.get(random.nextInt(list.size()));
                    fireOrb(eye, e.position().add((random.nextDouble() - 0.5) * 3, e.getBbHeight() * 0.5, (random.nextDouble() - 0.5) * 3), 5F, 1.6, 0xFFE860, 1.1F);
                }
                sound(ModSounds.ZAP.get(), 3F, 1.3F);
            }
        }
        if (atkTick >= 80) end(18);
    }

    private void doUltimate() {
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (atkTick == 1) {
            sound(ModSounds.CHARGE.get(), 10F, 0.35F);
            FxEntity.spawn(level(), FxEntity.CHARGE, position().add(0, 13, 0), 0xFFE890, 44F, 150, 0, null);
            say("ข้าจะรวบรวมพลังทั้งหมดที่ผืนป่านี้เหลืออยู่…");
        }
        if (atkTick == 40) GreatManager.title(sl(), position(), Component.literal("§c§l⚠ คลื่นพลังขนาดมหึมา ⚠"), Component.literal("§7หาที่กำบังหลังบล็อก หรือขึ้นไปบนที่สูง!"), 5, 80, 20);
        if (atkTick < 150) {
            shake(8 + atkTick / 8);
            if (atkTick % 20 == 0) sound(ModSounds.STOMP.get(), 8F, 0.3F + atkTick * 0.003F);
            if (atkTick % 3 == 0) {
                double a = random.nextDouble() * Math.PI * 2;
                double r = 22 + random.nextDouble() * 6;
                sl().sendParticles(ParticleTypes.END_ROD, getX() + Math.cos(a) * r, getY() + random.nextDouble() * 20, getZ() + Math.sin(a) * r, 0, -Math.cos(a) * 0.9, 0, -Math.sin(a) * 0.9, 1.0);
            }
        }
        if (atkTick == 150) {
            shake(60);
            say("จงสิ้นสูญ… ไปพร้อมกับความทรงจำที่ถูกลืม!!");
            sound(ModSounds.ROAR.get(), 12F, 0.35F);
            sound(ModSounds.WAVE.get(), 12F, 0.35F);
            sound(ModSounds.ZAP.get(), 10F, 0.4F);
            FxEntity.spawn(level(), FxEntity.WAVE, position(), 0xFFF0B0, 95F, 70, 0, 60F, this, null, 0);
            FxEntity.spawn(level(), FxEntity.FLASH, position().add(0, 6, 0), 0xFFFFFF, 40F, 24, 0, null);
            FxEntity.spawn(level(), FxEntity.RING, position(), 0xFFE080, 95F, 70, 0, null);
        }
        if (atkTick >= 160) { stunTicks = 90; begin(STUN); }
    }

    // ------------------------------------------------------------- death
    @Override
    public void die(DamageSource source) {
        super.die(source);
        endDominion();
        if (level() instanceof ServerLevel sl) {
            GreatData d = GreatData.get(sl.getServer());
            d.bossDefeated = true;
            d.setDirty();
            bossEvent.setProgress(0F);
            say("…ข้าถูกลืมมานาน… แต่เจ้าไม่ลืมที่จะเอาชนะข้า… เจ้าคือผู้ถูกเลือก");
        }
    }

    @Override
    protected void tickDeath() {
        ++deathTime;
        if (level().isClientSide) return;
        ServerLevel sl = sl();
        shake(30);
        int t = deathTime;
        if (t % 8 == 0) {
            Vec3 p = position().add((random.nextDouble() - 0.5) * getBbWidth(), random.nextDouble() * getBbHeight(), (random.nextDouble() - 0.5) * getBbWidth());
            FxEntity.spawn(level(), FxEntity.FLASH, p, random.nextBoolean() ? 0xFFE080 : 0xA0E0FF, 3F + random.nextFloat() * 4, 10, 0, null);
            sound(ModSounds.ZAP.get(), 4F, 0.5F + random.nextFloat() * 0.5F);
            sl.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 14, 1, 1, 1, 0.3);
        }
        if (t % 30 == 0) sound(ModSounds.ROAR.get(), 6F, 0.35F + t * 0.001F);
        if (t == 100) FxEntity.spawn(level(), FxEntity.PILLAR, position(), 0xFFF0B0, 4F, 130, 100, 0, null, null, 0);
        if (t >= 230) {
            FxEntity.spawn(level(), FxEntity.FLASH, position().add(0, 4, 0), 0xFFFFFF, 45F, 30, 0, null);
            FxEntity.spawn(level(), FxEntity.WAVE, position(), 0xFFE890, 70F, 50, 0, 0F, null, null, 0);
            FxEntity.spawn(level(), FxEntity.RING, position(), 0xFFFFFF, 70F, 50, 0, null);
            sound(ModSounds.WAVE.get(), 12F, 0.5F);
            sound(ModSounds.CHIME.get(), 12F, 0.8F);
            title("§6§l✦ ผู้ยิ่งใหญ่ที่ถูกลืมได้สิ้นลงแล้ว ✦", "§7ตำนานจบลง… มรดกของมันตกเป็นของเจ้า");
            dropLoot();
            net.minecraft.world.entity.ExperienceOrb.award(sl, position(), 12000);
            this.remove(RemovalReason.KILLED);
            this.gameEvent(net.minecraft.world.level.gameevent.GameEvent.ENTITY_DIE);
        }
    }

    private void dropLoot() {
        ItemStack[] drops = {
                new ItemStack(ModItems.JUDGMENT.get()), new ItemStack(ModItems.CHOSEN_SWORD.get()), new ItemStack(ModItems.CHOSEN_BOW.get()),
                new ItemStack(ModItems.HERO_HELMET.get()), new ItemStack(ModItems.HERO_CHESTPLATE.get()),
                new ItemStack(ModItems.HERO_LEGGINGS.get()), new ItemStack(ModItems.HERO_BOOTS.get())
        };
        for (ItemStack s : drops) {
            ItemEntity ie = spawnAtLocation(s);
            if (ie != null) {
                ie.setGlowingTag(true);
                ie.setUnlimitedLifetime();
                ie.setDeltaMovement((random.nextDouble() - 0.5) * 0.6, 0.5 + random.nextDouble() * 0.3, (random.nextDouble() - 0.5) * 0.6);
            }
        }
    }

    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return null; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return ModSounds.ROAR.get(); }
    @Override protected void playStepSound(BlockPos pos, BlockState st) { }
}
