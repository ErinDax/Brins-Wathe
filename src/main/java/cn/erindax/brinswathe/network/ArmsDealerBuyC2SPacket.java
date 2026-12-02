package cn.erindax.brinswathe.network;

import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public record ArmsDealerBuyC2SPacket(UUID dealerId, int slot, ResourceLocation itemId, int price) implements CustomPacketPayload {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("brinswathe", "arms_dealer_buy");
    public static final Type<ArmsDealerBuyC2SPacket> TYPE = new Type<>(ID);
    public static final StreamCodec<RegistryFriendlyByteBuf, ArmsDealerBuyC2SPacket> STREAM_CODEC =
        StreamCodec.of(ArmsDealerBuyC2SPacket::write, ArmsDealerBuyC2SPacket::read);

    private static void write(RegistryFriendlyByteBuf buf, ArmsDealerBuyC2SPacket packet) {
        buf.writeUUID(packet.dealerId);
        buf.writeVarInt(packet.slot);
        buf.writeResourceLocation(packet.itemId);
        buf.writeVarInt(packet.price);
    }

    private static ArmsDealerBuyC2SPacket read(RegistryFriendlyByteBuf buf) {
        return new ArmsDealerBuyC2SPacket(buf.readUUID(), buf.readVarInt(), buf.readResourceLocation(), buf.readVarInt());
    }

    @Override
    @NotNull
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
