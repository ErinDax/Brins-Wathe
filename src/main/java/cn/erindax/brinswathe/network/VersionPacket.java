package cn.erindax.brinswathe.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public record VersionPacket(String version) implements CustomPacketPayload {
    public static final ResourceLocation ID =
        ResourceLocation.fromNamespaceAndPath("brinswathe", "version");
    public static final Type<VersionPacket> TYPE = new Type<>(ID);
    public static final StreamCodec<FriendlyByteBuf, VersionPacket> STREAM_CODEC =
        StreamCodec.of((buf, packet) -> buf.writeUtf(packet.version, 256), buf -> new VersionPacket(buf.readUtf(256)));

    @Override
    @NotNull
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
