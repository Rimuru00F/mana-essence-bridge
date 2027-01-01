package com.frostfirebloom.manaessencebridge;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public final class LanternActionPacket {
    private final boolean storm;

    public LanternActionPacket(boolean storm) {
        this.storm = storm;
    }

    static void encode(LanternActionPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.storm);
    }

    static LanternActionPacket decode(FriendlyByteBuf buffer) {
        return new LanternActionPacket(buffer.readBoolean());
    }

    static void handle(LanternActionPacket packet, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ServerPlayer player = ctx.getSender();
        if (player != null) ctx.enqueueWork(() -> SoulLanternEvents.INSTANCE.activate(player, packet.storm));
        ctx.setPacketHandled(true);
    }
}
