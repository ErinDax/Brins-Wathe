package cn.erindax.brinswathe.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public record TourGuideSpinS2CPacket(int ticks) implements CustomPacketPayload {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("brinswathe", "tour_guide_spin");
    public static final Type<TourGuideSpinS2CPacket> TYPE = new Type<>(ID);
    public static final StreamCodec<RegistryFriendlyByteBuf, TourGuideSpinS2CPacket> STREAM_CODEC =
        StreamCodec.of(TourGuideSpinS2CPacket::write, TourGuideSpinS2CPacket::read);

    private static void write(RegistryFriendlyByteBuf buf, TourGuideSpinS2CPacket packet) {
        buf.writeVarInt(packet.ticks);
    }

    private static TourGuideSpinS2CPacket read(RegistryFriendlyByteBuf buf) {
        return new TourGuideSpinS2CPacket(buf.readVarInt());
    }

    @Override
    @NotNull
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
