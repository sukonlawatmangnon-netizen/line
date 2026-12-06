package com.forgottengreat.entity;

import com.forgottengreat.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Generic "energy effect" entity. It is rendered procedurally (glowing rings, pillars, domes, beams...)
 * and optionally deals damage. This is what gives the mod its non-vanilla looking effects.
 */
public class FxEntity extends Entity {
    public static final int RING = 0, PILLAR = 1, ORB = 2, DOME = 3, FLASH = 4, WAVE = 5, CHARGE = 6, BEAM = 7, TELEGRAPH = 8;

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(FxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(FxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(FxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DELAY = SynchedEntityData.defineId(FxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(FxEntity.class, EntityDataSerializers.FLOAT);

    private float damage;
    private UUID ownerId;
    private final Set<Integer> hit = new HashSet<>();

    public FxEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static FxEntity spawn(Level level, int kind, Vec3 pos, int color, float radius, int life, float damage, Entity owner) {
        return spawn(level, kind, pos, color, radius, life, -1, damage, owner, null, 0);
    }

    public static FxEntity spawn(Level level, int kind, Vec3 pos, int color, float radius, int life, int delay,
                                 float damage, Entity owner, Vec3 dir, double speed) {
        FxEntity fx = new FxEntity(com.forgottengreat.ModEntities.FX.get(), level);
        fx.setPos(pos.x, pos.y, pos.z);
        fx.entityData.set(KIND, kind);
        fx.entityData.set(COLOR, color);
        fx.entityData.set(RADIUS, radius);
        fx.entityData.set(LIFE, life);
        fx.entityData.set(DELAY, delay >= 0 ? delay : (int) (life * 0.6F));
        fx.damage = damage;
        if (owner != null) fx.ownerId = owner.getUUID();
        if (dir != null) {
            double h = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
            fx.setYRot((float) (Mth.atan2(-dir.x, dir.z) * Mth.RAD_TO_DEG));
            fx.setXRot((float) (-(Mth.atan2(dir.y, h) * Mth.RAD_TO_DEG)));
            fx.yRotO = fx.getYRot();
            fx.xRotO = fx.getXRot();
            if (kind == ORB) fx.setDeltaMovement(dir.normalize().scale(speed));
        }
        level.addFreshEntity(fx);
        return fx;
    }

    public int kind() { return entityData.get(KIND); }
    public int color() { return entityData.get(COLOR); }
    public int life() { return Math.max(1, entityData.get(LIFE)); }
    public int delay() { return entityData.get(DELAY); }
    public float radius() { return entityData.get(RADIUS); }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, 0);
        entityData.define(COLOR, 0xFFFFFF);
        entityData.define(LIFE, 20);
        entityData.define(DELAY, 12);
        entityData.define(RADIUS, 4F);
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 250 * 250; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushedByFluid() { return false; }
    @Override public boolean isNoGravity() { return true; }

    @Override
    public AABB getBoundingBoxForCulling() {
        float r = radius() + 4;
        int k = kind();
        double up = (k == PILLAR || k == WAVE) ? 60 : r;
        if (k == BEAM) return new AABB(position(), position()).inflate(r + 2);
        return new AABB(getX() - r, getY() - 2, getZ() - r, getX() + r, getY() + up, getZ() + r);
    }

    private Entity owner() {
        if (ownerId == null || !(level() instanceof ServerLevel sl)) return null;
        return sl.getEntity(ownerId);
    }

    /** Who may be damaged by an effect that belongs to `owner`. */
    public static boolean canHit(Entity owner, LivingEntity t) {
        if (t instanceof Player p && (p.isCreative() || p.isSpectator())) return false;
        if (!t.isAlive()) return false;
        boolean bossSide = owner instanceof ForgottenOneEntity || owner instanceof SpiritSheepEntity;
        if (t instanceof ForgottenOneEntity || t instanceof SpiritSheepEntity) return !bossSide;
        if (bossSide) return !(t instanceof GreySheepEntity);
        if (owner instanceof Player p) {
            if (t instanceof Player || t instanceof GreySheepEntity) return false;
            if (t instanceof TamableAnimal ta && ta.isTame()) return false;
            if (t instanceof Enemy) return true;
            return t instanceof Mob m && m.getTarget() == p;
        }
        return true;
    }

    private DamageSource source() {
        Entity o = owner();
        if (o instanceof Player p) return damageSources().playerAttack(p);
        if (o instanceof LivingEntity le) return damageSources().mobAttack(le);
        return damageSources().magic();
    }

    private void damageTarget(LivingEntity e, float dmg, double kbH, double kbV) {
        if (dmg <= 0) return;
        e.hurt(source(), dmg);
        Vec3 d = e.position().subtract(position()).multiply(1, 0, 1);
        if (d.lengthSqr() < 1.0E-4) d = new Vec3(0, 0, 1);
        d = d.normalize();
        e.setDeltaMovement(e.getDeltaMovement().add(d.x * kbH, kbV, d.z * kbH));
        e.hurtMarked = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        ServerLevel sl = (ServerLevel) level();
        int t = tickCount;
        int life = life();
        float R = radius();
        Entity own = owner();
        switch (kind()) {
            case RING -> {
                float r = R * t / (float) life;
                double band = Math.max(1.4, R / (double) life * 1.3);
                AABB box = new AABB(getX() - r - 3, getY() - 1.5, getZ() - r - 3, getX() + r + 3, getY() + 3, getZ() + r + 3);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box)) {
                    if (hit.contains(e.getId()) || !canHit(own, e)) continue;
                    double d = Math.sqrt(Mth.square(e.getX() - getX()) + Mth.square(e.getZ() - getZ()));
                    if (Math.abs(d - r) <= band + e.getBbWidth() * 0.5 && e.getY() < getY() + 1.0) {
                        hit.add(e.getId());
                        damageTarget(e, damage, 1.3, 0.65);
                    }
                }
            }
            case PILLAR -> {
                if (t == delay()) {
                    AABB box = new AABB(getX() - R, getY() - 3, getZ() - R, getX() + R, getY() + 30, getZ() + R);
                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box)) {
                        if (!canHit(own, e)) continue;
                        double d = Math.sqrt(Mth.square(e.getX() - getX()) + Mth.square(e.getZ() - getZ()));
                        if (d <= R + e.getBbWidth() * 0.5) damageTarget(e, damage, 0.4, 0.9);
                    }
                    sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1, getZ(), 40, R * 0.4, 1.5, R * 0.4, 0.25);
                    sl.playSound(null, getX(), getY(), getZ(), ModSounds.ZAP.get(), SoundSource.HOSTILE, 2.0F, 0.7F + random.nextFloat() * 0.4F);
                }
            }
            case WAVE -> {
                float r = 3 + (R - 3) * t / (float) life;
                double band = Math.max(3.0, R / (double) life * 1.8);
                AABB box = new AABB(getX() - r - 4, getY() - 3, getZ() - r - 4, getX() + r + 4, getY() + 18, getZ() + r + 4);
                Vec3 src = new Vec3(getX(), getY() + 6, getZ());
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box)) {
                    if (hit.contains(e.getId()) || !canHit(own, e)) continue;
                    double d = Math.sqrt(Mth.square(e.getX() - getX()) + Mth.square(e.getZ() - getZ()));
                    if (Math.abs(d - r) > band) continue;
                    hit.add(e.getId());
                    Vec3 dst = e.position().add(0, e.getBbHeight() * 0.5, 0);
                    BlockHitResult br = sl.clip(new ClipContext(src, dst, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
                    boolean covered = br.getType() != HitResult.Type.MISS;
                    if (!covered && e.getY() < getY() + 16) damageTarget(e, damage, 2.2, 0.9);
                }
            }
            case ORB -> {
                Vec3 from = position();
                Vec3 to = from.add(getDeltaMovement());
                BlockHitResult br = sl.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
                if (br.getType() != HitResult.Type.MISS) {
                    burst(br.getLocation());
                    discard();
                    return;
                }
                List<LivingEntity> list = sl.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(Math.max(0.8, R * 0.5)));
                for (LivingEntity e : list) {
                    if (!canHit(own, e)) continue;
                    damageTarget(e, damage, 0.8, 0.4);
                    burst(position());
                    discard();
                    return;
                }
                setPos(to);
            }
            case BEAM -> {
                if (t == 1) {
                    Vec3 dir = Vec3.directionFromRotation(getXRot(), getYRot());
                    Vec3 end = position().add(dir.scale(R));
                    AABB box = new AABB(position(), end).inflate(3);
                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box)) {
                        if (!canHit(own, e)) continue;
                        Vec3 c = e.position().add(0, e.getBbHeight() * 0.5, 0);
                        double proj = Mth.clamp(c.subtract(position()).dot(dir), 0, R);
                        Vec3 closest = position().add(dir.scale(proj));
                        if (closest.distanceTo(c) <= 1.6 + e.getBbWidth() * 0.5 + e.getBbHeight() * 0.25) damageTarget(e, damage, 0.6, 0.35);
                    }
                }
            }
            default -> {}
        }
        if (t >= life) discard();
    }

    private void burst(Vec3 p) {
        if (!(level() instanceof ServerLevel sl)) return;
        FxEntity.spawn(sl, FLASH, p, color(), 2.6F, 9, 0, null);
        sl.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 12, 0.3, 0.3, 0.3, 0.12);
        sl.playSound(null, p.x, p.y, p.z, ModSounds.ZAP.get(), SoundSource.HOSTILE, 1.2F, 1.2F);
    }
}
