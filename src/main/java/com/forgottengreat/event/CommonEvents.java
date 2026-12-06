package com.forgottengreat.event;

import com.forgottengreat.ForgottenGreat;
import com.forgottengreat.GreatData;
import com.forgottengreat.ModEntities;
import com.forgottengreat.item.SetBonus;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ForgottenGreat.MODID)
public class CommonEvents {

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) GreatManager.onLogin(sp);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.getServer() != null) GreatManager.tick(e.getServer());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppingEvent e) {
        GreatManager.reset();
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        if (p.tickCount % 20 == 0) SetBonus.tick(p);
        // the Armor of the Future grants creative-style flight
        boolean fut = SetBonus.wearsFull(p, true);
        var tag = p.getPersistentData();
        boolean had = tag.getBoolean("fg_flight");
        if (fut && !had) {
            tag.putBoolean("fg_flight", true);
            p.getAbilities().mayfly = true;
            p.getAbilities().setFlyingSpeed(0.12F);
            p.onUpdateAbilities();
        } else if (!fut && had) {
            tag.putBoolean("fg_flight", false);
            p.getAbilities().setFlyingSpeed(0.05F);
            if (!p.isCreative() && !p.isSpectator()) {
                p.getAbilities().mayfly = false;
                p.getAbilities().flying = false;
            }
            p.onUpdateAbilities();
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent e) {
        if (e.getEntity() instanceof Player p && (SetBonus.wearsFull(p, true) || SetBonus.wearsFull(p, false))) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof EnderDragon dragon && dragon.level() instanceof ServerLevel sl) {
            GreatManager.startEnding(sl, dragon.position());
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("greatsheep").requires(s -> s.hasPermission(2))
                .then(Commands.literal("respawn").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    GreatData d = GreatData.get(c.getSource().getServer());
                    d.owner = p.getUUID();
                    d.spawned = true;
                    d.bossSpawned = false;
                    GreatManager.spawnSheep(p.serverLevel(), p.position().add(1, 0, 1), d);
                    c.getSource().sendSuccess(() -> Component.literal("Sheep respawned"), true);
                    return 1;
                }))
                .then(Commands.literal("kills").then(Commands.argument("n", IntegerArgumentType.integer(0, 10)).executes(c -> {
                    GreatData d = GreatData.get(c.getSource().getServer());
                    d.kills = IntegerArgumentType.getInteger(c, "n");
                    d.setDirty();
                    c.getSource().sendSuccess(() -> Component.literal("Kill count = " + d.kills), true);
                    return 1;
                })))
                .then(Commands.literal("boss").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    GreatManager.forceBoss(p.serverLevel(), p.position().add(p.getLookAngle().scale(10)));
                    return 1;
                }))
                .then(Commands.literal("reset").executes(c -> {
                    GreatData d = GreatData.get(c.getSource().getServer());
                    d.spawned = false; d.kills = 0; d.bossSpawned = false; d.bossDefeated = false; d.endingDone = false; d.sheep = null; d.owner = null;
                    d.setDirty();
                    c.getSource().sendSuccess(() -> Component.literal("Reset. Relog to get a new sheep, or use /greatsheep respawn"), true);
                    return 1;
                })));
    }
}
