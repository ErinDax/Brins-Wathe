package cn.erindax.brinswathe.mixin.role;

import cn.erindax.brinswathe.component.MuzzlerAbilityComponent;
import cn.erindax.brinswathe.network.MusicPlayS2CPacket;
import cn.erindax.brinswathe.network.SkinSoundS2CPacket;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerCommonPacketListenerImpl.class)
public abstract class MuzzlerSilentMixin {
    @Inject(
        method = "send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void brinDropSoundsForDeafenedPlayer(
        Packet<?> packet,
        @Nullable PacketSendListener listener,
        CallbackInfo ci
    ) {
        if (!((Object) this instanceof ServerGamePacketListenerImpl game)) return;
        if (!MuzzlerAbilityComponent.isDeafened(game.player)) return;
        if (packet instanceof ClientboundSoundPacket || packet instanceof ClientboundSoundEntityPacket) {
            ci.cancel();
            return;
        }
        if (packet instanceof ClientboundCustomPayloadPacket custom) {
            CustomPacketPayload payload = custom.payload();
            if (payload instanceof SkinSoundS2CPacket || payload instanceof MusicPlayS2CPacket) {
                ci.cancel();
            }
        }
    }
}
