package cn.erindax.brinswathe.network;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public record ArmsDealerTradeS2CPacket(
    UUID dealerId,
    String dealerName,
    int secondsLeft,
    List<Offer> offers
) implements CustomPacketPayload {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("brinswathe", "arms_dealer_trade");
    public static final Type<ArmsDealerTradeS2CPacket> TYPE = new Type<>(ID);
    public static final StreamCodec<RegistryFriendlyByteBuf, ArmsDealerTradeS2CPacket> STREAM_CODEC = StreamCodec.of(
        ArmsDealerTradeS2CPacket::write,
        ArmsDealerTradeS2CPacket::read
    );
    private static final int MAX_OFFERS = 64;

    public record Offer(int slot, ItemStack stack, int price) {
    }

    public static ArmsDealerTradeS2CPacket closed(UUID dealerId) {
        return new ArmsDealerTradeS2CPacket(dealerId, "", 0, List.of());
    }

    public boolean isClosed() {
        return this.secondsLeft <= 0 || this.offers.isEmpty();
    }

    private static void write(RegistryFriendlyByteBuf buf, ArmsDealerTradeS2CPacket packet) {
        buf.writeUUID(packet.dealerId);
        buf.writeUtf(packet.dealerName, 64);
        buf.writeVarInt(packet.secondsLeft);
        int count = Math.min(packet.offers.size(), MAX_OFFERS);
        buf.writeVarInt(count);
        for (int index = 0; index < count; index++) {
            Offer offer = packet.offers.get(index);
            buf.writeVarInt(offer.slot());
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, offer.stack());
            buf.writeVarInt(offer.price());
        }
    }

    private static ArmsDealerTradeS2CPacket read(RegistryFriendlyByteBuf buf) {
        UUID dealerId = buf.readUUID();
        String dealerName = buf.readUtf(64);
        int secondsLeft = buf.readVarInt();
        int count = Math.min(buf.readVarInt(), MAX_OFFERS);
        List<Offer> offers = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            int slot = buf.readVarInt();
            ItemStack stack = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
            int price = buf.readVarInt();
            offers.add(new Offer(slot, stack, price));
        }
        return new ArmsDealerTradeS2CPacket(dealerId, dealerName, secondsLeft, List.copyOf(offers));
    }

    @Override
    @NotNull
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
