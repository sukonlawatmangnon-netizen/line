package com.forgottengreat.event;

import com.forgottengreat.*;
import com.forgottengreat.entity.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Server-side story logic: spawning the one sheep, counting kills, the ending ceremony. */
public class GreatManager {
    private static EndingState ending;

    private static class EndingState {
        ServerLevel level;
        Vec3 center;
        int t;
    }

    public static void reset() { ending = null; }

    // ------------------------------------------------------------ chat helpers
    public static void say(ServerLevel l, Vec3 pos, String speaker, String color, String text) {
        Component c = Component.literal("§8<" + color + speaker + "§8> §f" + text);
        for (ServerPlayer p : l.players()) {
            if (p.position().distanceToSqr(pos) < 200 * 200) p.sendSystemMessage(c);
        }
    }

    public static void title(ServerLevel l, Vec3 pos, Component main, Component sub, int in, int stay, int out) {
        for (ServerPlayer p : l.players()) {
            if (p.position().distanceToSqr(pos) > 200 * 200) continue;
            p.connection.send(new ClientboundSetTitlesAnimationPacket(in, stay, out));
            p.connection.send(new ClientboundSetSubtitleTextPacket(sub));
            p.connection.send(new ClientboundSetTitleTextPacket(main));
        }
    }

    // ------------------------------------------------------------ the sheep
    public static GreySheepEntity spawnSheep(ServerLevel l, Vec3 pos, GreatData d) {
        GreySheepEntity s = new GreySheepEntity(ModEntities.GREY_SHEEP.get(), l);
        s.moveTo(pos.x, pos.y, pos.z, l.random.nextFloat() * 360F, 0F);
        d.sheep = s.getUUID();
        d.lastSeen = l.getServer().getTickCount();
        d.setDirty();
        l.addFreshEntity(s);
        return s;
    }

    public static void onLogin(ServerPlayer p) {
        GreatData d = GreatData.get(p.getServer());
        if (!d.spawned) {
            d.owner = p.getUUID();
            d.spawned = true;
            d.setDirty();
            ServerLevel l = p.serverLevel();
            Vec3 pos = p.position().add(2, 0, 2);
            GreySheepEntity s = spawnSheep(l, pos, d);
            if (!l.noCollision(s)) s.moveTo(p.getX(), p.getY(), p.getZ());
            p.sendSystemMessage(Component.literal("§7แกะเทาตัวหนึ่งเดินตามเจ้ามา... ชื่อของมันคือ §6§lอยากยิ่งใหญ่"));
            p.sendSystemMessage(Component.literal("§8(ลูบหัวมันด้วยมือเปล่า, ป้อนข้าวสาลี... และอย่าทำร้ายมันเด็ดขาด)"));
        }
    }

    public static void onSheepDied(ServerLevel l, GreySheepEntity old, boolean byPlayer) {
        GreatData d = GreatData.get(l.getServer());
        if (d.bossSpawned) return;
        if (byPlayer) d.kills++;
        d.setDirty();
        Vec3 p = old.position();
        GreySheepEntity ns = spawnSheep(l, p, d);
        l.sendParticles(ParticleTypes.SOUL, p.x, p.y + 1, p.z, 20, 0.5, 0.6, 0.5, 0.08);
        l.sendParticles(ParticleTypes.END_ROD, p.x, p.y + 1, p.z, 10, 0.4, 0.6, 0.4, 0.1);
        l.playSound(null, p.x, p.y, p.z, ModSounds.BLEAT.get(), SoundSource.NEUTRAL, 1.5F, 0.6F);
        if (!byPlayer) return;
        Component c;
        if (d.kills == 5) {
            title(l, p, Component.literal("§4§l5 / 10"), Component.literal("§7แววตาของมันเปลี่ยนไป... แต่ยังไม่มีอะไรเกิดขึ้น"), 5, 60, 20);
            c = Component.literal("§4💔 ครบ 5 ครั้งแล้ว... อยากยิ่งใหญ่ฟื้นคืนมาอีกครั้ง พร้อมแววตาที่ไม่เหมือนเดิม");
        } else {
            c = Component.literal("§c💔 ความไว้ใจของ §6อยากยิ่งใหญ่ §cลดลง... (" + d.kills + "/10)");
        }
        for (ServerPlayer sp : l.players()) if (sp.position().distanceToSqr(p) < 100 * 100) sp.sendSystemMessage(c);
    }

    public static void spawnBoss(ServerLevel l, Vec3 p, float yaw) {
        GreatData d = GreatData.get(l.getServer());
        d.bossSpawned = true;
        d.kills = Math.max(10, d.kills);
        d.sheep = null;
        d.setDirty();
        ForgottenOneEntity b = new ForgottenOneEntity(ModEntities.FORGOTTEN_ONE.get(), l);
        b.moveTo(p.x, p.y, p.z, yaw, 0F);
        b.startIntro();
        l.addFreshEntity(b);
    }

    public static void forceBoss(ServerLevel l, Vec3 p) {
        spawnBoss(l, p, 0F);
    }

    /** every 2 seconds: keep exactly one sheep near its owner */
    public static void maintain(MinecraftServer s) {
        GreatData d = GreatData.get(s);
        if (!d.spawned || d.bossSpawned || d.owner == null || ending != null) return;
        ServerPlayer owner = s.getPlayerList().getPlayer(d.owner);
        if (owner == null || !owner.isAlive()) return;
        Entity found = null;
        if (d.sheep != null) {
            for (ServerLevel l : s.getAllLevels()) {
                Entity e = l.getEntity(d.sheep);
                if (e != null) { found = e; break; }
            }
        }
        if (found instanceof GreySheepEntity gs && gs.isAlive()) {
            if (gs.level() != owner.level() && !gs.isBetraying()) {
                float hp = gs.getHealth();
                gs.discard();
                GreySheepEntity ns = spawnSheep(owner.serverLevel(), owner.position().add(1, 0, 1), d);
                ns.setHealth(hp);
            }
            return;
        }
        if (s.getTickCount() - d.lastSeen > 200) {
            spawnSheep(owner.serverLevel(), owner.position().add(1, 0, 1), d);
        }
    }

    // ------------------------------------------------------------ ending
    public static void startEnding(ServerLevel l, Vec3 center) {
        GreatData d = GreatData.get(l.getServer());
        if (ending != null || d.endingDone || d.kills > 0 || d.bossSpawned || !d.spawned) return;
        EndingState e = new EndingState();
        e.level = l;
        e.center = center;
        ending = e;
    }

    private static GreySheepEntity endSheep(EndingState e, GreatData d) {
        Entity s = d.sheep == null ? null : e.level.getEntity(d.sheep);
        if (s instanceof GreySheepEntity g && g.isAlive()) return g;
        ServerPlayer owner = d.owner == null ? null : e.level.getServer().getPlayerList().getPlayer(d.owner);
        Vec3 pos = owner != null && owner.level() == e.level ? owner.position().add(2, 0, 2) : e.center;
        return spawnSheep(e.level, pos, d);
    }

    public static void tick(MinecraftServer s) {
        if (s.getTickCount() % 40 == 0) maintain(s);
        if (ending == null) return;
        EndingState e = ending;
        GreatData d = GreatData.get(s);
        ServerLevel l = e.level;
        int t = e.t++;
        GreySheepEntity sheep = endSheep(e, d);
        Vec3 sp = sheep.position();
        String N = "อยากยิ่งใหญ่";
        if (t == 0) {
            for (ServerPlayer p : l.players()) p.playNotifySound(ModSounds.ENDING.get(), SoundSource.MUSIC, 1.0F, 1.0F);
            title(l, e.center, Component.literal("§6✦ จุดจบของการเดินทาง ✦"), Component.literal("§7เจ้าของมังกรแห่งเอนด์ ล่วงลับแล้ว..."), 20, 80, 30);
        }
        if (t == 100) say(l, sp, N, "§e§l", "เจ้ามาถึงจุดจบของโลกใบนี้แล้ว… และเจ้าไม่เคยทำร้ายข้าเลยสักครั้ง");
        if (t == 210) say(l, sp, N, "§e§l", "ข้าไม่ใช่แกะธรรมดา… ข้าคือผู้พิทักษ์ผืนป่าโบราณ ที่โลกหลงลืมไปแล้ว");
        if (t == 320) {
            say(l, sp, N, "§6§l", "เพราะเจ้าเชื่อใจข้า… ข้าจะมอบพลังแห่งอนาคตให้เจ้า");
            sheep.setNoAi(true);
            sheep.setNoGravity(true);
        }
        if (t > 320 && t < 440) {
            sheep.setDeltaMovement(0, 0.045, 0);
            if (t % 3 == 0) l.sendParticles(ParticleTypes.END_ROD, sp.x, sp.y + 1, sp.z, 5, 0.8, 0.8, 0.8, 0.15);
            if (t == 325) FxEntity.spawn(l, FxEntity.CHARGE, sp.add(0, 1, 0), 0x70E0FF, 12F, 110, 0, null);
            if (t % 35 == 0) FxEntity.spawn(l, FxEntity.RING, sp.add(0, -3, 0), 0x80F0FF, 14F, 30, 0, null);
            if (t % 20 == 0) sheep.playSound(ModSounds.CHIME.get(), 3F, 0.6F + (t - 320) * 0.006F);
        }
        if (t == 440) {
            sheep.setDeltaMovement(Vec3.ZERO);
            FxEntity.spawn(l, FxEntity.PILLAR, sp.add(0, -8, 0), 0x90F0FF, 3.2F, 110, 2, 0F, null, null, 0);
            FxEntity.spawn(l, FxEntity.FLASH, sp.add(0, 1, 0), 0xFFFFFF, 30F, 26, 0, null);
            FxEntity.spawn(l, FxEntity.WAVE, sp.add(0, -5, 0), 0x90F0FF, 70F, 60, 0, 0F, null, null, 0);
            FxEntity.spawn(l, FxEntity.RING, sp.add(0, -5, 0), 0xFFFFFF, 70F, 60, 0, null);
            for (int i = 0; i < 14; i++) {
                double a = i * Math.PI * 2 / 14;
                firework(l, sp.add(Math.cos(a) * 9, 2 + (i % 3) * 3, Math.sin(a) * 9), i % 2 == 0 ? 0x66E0FF : 0xFFE680);
            }
            for (ServerPlayer p : l.players()) {
                p.playNotifySound(ModSounds.CHIME.get(), SoundSource.MASTER, 2F, 1F);
                p.playNotifySound(ModSounds.WAVE.get(), SoundSource.MASTER, 2F, 0.7F);
                give(p, new ItemStack(ModItems.FUTURE_HELMET.get()));
                give(p, new ItemStack(ModItems.FUTURE_CHESTPLATE.get()));
                give(p, new ItemStack(ModItems.FUTURE_LEGGINGS.get()));
                give(p, new ItemStack(ModItems.FUTURE_BOOTS.get()));
            }
            title(l, e.center, Component.literal("§b§lเกราะแห่งอนาคต"), Component.literal("§7ARMOR OF THE FUTURE — บินได้ • ปล่อยพลังได้ (กด R)"), 10, 100, 30);
        }
        if (t == 520) {
            sheep.setNoGravity(false);
            sheep.setNoAi(false);
            say(l, sheep.position(), N, "§6§l", "ไปเถอะ… ข้าจะอยู่เคียงข้างเจ้าเสมอ ไม่ว่าเจ้าจะไปที่ใด");
        }
        if (t == 620) {
            for (ServerPlayer p : l.players()) p.sendSystemMessage(Component.literal("§6§l✦ THE END ✦ §7— แต่การผจญภัยของเจ้ายังไม่สิ้นสุด..."));
            title(l, e.center, Component.literal("§f§lTHE END"), Component.literal("§7อยากยิ่งใหญ่ ยังคงอยู่เคียงข้างเจ้า"), 20, 100, 40);
            d.endingDone = true;
            d.setDirty();
            ending = null;
        }
    }

    private static void give(ServerPlayer p, ItemStack st) {
        if (!p.getInventory().add(st)) {
            ItemEntity ie = p.drop(st, false);
            if (ie != null) ie.setNoPickUpDelay();
        }
    }

    public static void firework(ServerLevel l, Vec3 p, int color) {
        ItemStack st = new ItemStack(Items.FIREWORK_ROCKET);
        CompoundTag fw = st.getOrCreateTagElement("Fireworks");
        fw.putByte("Flight", (byte) 1);
        ListTag ex = new ListTag();
        CompoundTag e = new CompoundTag();
        e.putByte("Type", (byte) 1);
        e.putIntArray("Colors", new int[]{color, 0xFFFFFF});
        e.putIntArray("FadeColors", new int[]{0x88CCFF});
        e.putBoolean("Trail", true);
        e.putBoolean("Flicker", true);
        ex.add(e);
        fw.put("Explosions", ex);
        l.addFreshEntity(new FireworkRocketEntity(l, p.x, p.y, p.z, st));
    }
}
