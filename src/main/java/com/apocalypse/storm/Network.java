package com.apocalypse.storm;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

public final class Network {
    public static final int ATTACK = 0, FREQUENCY = 1, POWER = 2, ENABLED = 3;

    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ApocalypseStorm.MODID, "main"), () -> "2", "2"::equals, "2"::equals);

    public record Action(int type, int value) { }

    public static void register() {
        CHANNEL.registerMessage(0, Action.class,
                (Action m, FriendlyByteBuf b) -> { b.writeInt(m.type()); b.writeInt(m.value()); },
                (FriendlyByteBuf b) -> new Action(b.readInt(), b.readInt()),
                Network::handle);
    }

    public static void send(int type, int value) {
        CHANNEL.sendToServer(new Action(type, value));
    }

    private static void handle(Action m, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player == null) return;
            if (m.type() == ATTACK) StormEvents.attack(player);
            else StormEvents.setting(player, m.type(), m.value());
        });
        context.get().setPacketHandled(true);
    }
}
