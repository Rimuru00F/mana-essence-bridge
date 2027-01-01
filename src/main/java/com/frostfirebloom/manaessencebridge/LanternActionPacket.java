package com.frostfirebloom.manaessencebridge;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public final class LanternActionPacket {
    private final boolean storm;

    public LanternActionPacket(boolean storm) {
        this.storm = storm;
    }

    static void encode(LanternActionPacket packet, PacketBuffer buffer) {
        buffer.writeBoolean(packet.storm);
    }

    static LanternActionPacket decode(PacketBuffer buffer) {
        return new LanternActionPacket(buffer.readBoolean());
    }

    static void handle(LanternActionPacket packet, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ServerPlayerEntity player = ctx.getSender();
        if (player != null) ctx.enqueueWork(() -> SoulLanternEvents.INSTANCE.activate(player, packet.storm));
        ctx.setPacketHandled(true);
    }
}
