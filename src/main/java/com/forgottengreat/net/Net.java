package com.forgottengreat.net;

import com.forgottengreat.ForgottenGreat;
import com.forgottengreat.item.Abilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

public class Net {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ForgottenGreat.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    public static class AbilityPacket {
        public static void encode(AbilityPacket p, FriendlyByteBuf b) { }
        public static AbilityPacket decode(FriendlyByteBuf b) { return new AbilityPacket(); }
        public static void handle(AbilityPacket p, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer sp = ctx.get().getSender();
                if (sp != null) Abilities.armorKey(sp);
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static void register() {
        CHANNEL.registerMessage(0, AbilityPacket.class, AbilityPacket::encode, AbilityPacket::decode, AbilityPacket::handle);
    }
}
