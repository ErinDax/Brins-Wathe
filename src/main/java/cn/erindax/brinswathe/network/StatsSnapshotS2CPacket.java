package cn.erindax.brinswathe.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public record StatsSnapshotS2CPacket(String json) implements CustomPacketPayload {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("brinswathe", "stats_snapshot");
    public static final Type<StatsSnapshotS2CPacket> TYPE = new Type<>(ID);
    public static final StreamCodec<RegistryFriendlyByteBuf, StatsSnapshotS2CPacket> STREAM_CODEC =
        StreamCodec.of(StatsSnapshotS2CPacket::write, StatsSnapshotS2CPacket::read);
    private static final int MAX_LENGTH = 262144;

    private static void write(RegistryFriendlyByteBuf buf, StatsSnapshotS2CPacket packet) {
        buf.writeUtf(packet.json, MAX_LENGTH);
    }

    private static StatsSnapshotS2CPacket read(RegistryFriendlyByteBuf buf) {
        return new StatsSnapshotS2CPacket(buf.readUtf(MAX_LENGTH));
    }

    @Override
    @NotNull
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
