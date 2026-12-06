package com.forgottengreat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.UUID;

/** World-wide state of the one and only grey sheep. */
public class GreatData extends SavedData {
    public UUID owner;
    public UUID sheep;
    public boolean spawned;
    public int kills;
    public boolean bossSpawned;
    public boolean bossDefeated;
    public boolean endingDone;
    /** not saved */
    public long lastSeen;

    public static GreatData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(GreatData::load, GreatData::new, "forgottengreat_data");
    }

    public static GreatData load(CompoundTag t) {
        GreatData d = new GreatData();
        if (t.hasUUID("Owner")) d.owner = t.getUUID("Owner");
        if (t.hasUUID("Sheep")) d.sheep = t.getUUID("Sheep");
        d.spawned = t.getBoolean("Spawned");
        d.kills = t.getInt("Kills");
        d.bossSpawned = t.getBoolean("BossSpawned");
        d.bossDefeated = t.getBoolean("BossDefeated");
        d.endingDone = t.getBoolean("EndingDone");
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        if (owner != null) t.putUUID("Owner", owner);
        if (sheep != null) t.putUUID("Sheep", sheep);
        t.putBoolean("Spawned", spawned);
        t.putInt("Kills", kills);
        t.putBoolean("BossSpawned", bossSpawned);
        t.putBoolean("BossDefeated", bossDefeated);
        t.putBoolean("EndingDone", endingDone);
        return t;
    }
}
