package cn.erindax.brinswathe.mixin.system;

import cn.erindax.brinswathe.registry.ModRoles;
import cn.erindax.brinswathe.component.MediumComponent;
import cn.erindax.brinswathe.config.Tunable;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;

import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.OutgoingChatMessage;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(PlayerList.class)
public abstract class ChatRangeMixin {
    @Shadow
    public abstract List<ServerPlayer> getPlayers();
    @Inject(method = "broadcastChatMessage(Lnet/minecraft/network/chat/PlayerChatMessage;Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/network/chat/ChatType$Bound;)V",
            at = @At("HEAD"), cancellable = true)
    private void brinFilterChatRange(PlayerChatMessage msg, ServerPlayer sender, ChatType.Bound bound, CallbackInfo ci) {
        ci.cancel();

        GameWorldComponent gameWorld = GameWorldComponent.KEY.get(sender.level());
        boolean isMedium = gameWorld.isRole(sender, ModRoles.MEDIUM);
        boolean senderSpectating = GameFunctions.isPlayerSpectatingOrCreative(sender);
        sender.getServer().logChatMessage(msg.decoratedContent(), bound, null);
        OutgoingChatMessage outgoing = OutgoingChatMessage.create(msg);
        boolean fullyFiltered = false;
        for (ServerPlayer recipient : this.getPlayers()) {
            boolean isSender = recipient.equals(sender);
            if (!isSender && !brinCanHear(sender, senderSpectating, recipient, isMedium)) continue;
            boolean shouldFilter = sender.shouldFilterMessageTo(recipient);
            recipient.sendChatMessage(outgoing, shouldFilter, bound);
            if (shouldFilter && msg.isFullyFiltered()) {
                fullyFiltered = true;
            }
        }
        if (fullyFiltered) {
            sender.sendSystemMessage(PlayerList.CHAT_FILTERED_FULL);
        }
    }

    @Unique
    private static boolean brinCanHear(ServerPlayer sender, boolean senderSpectating, ServerPlayer recipient, boolean isMedium) {
        boolean recipientSpectating = GameFunctions.isPlayerSpectatingOrCreative(recipient);
        if (recipientSpectating) return true;
        if (senderSpectating) {
            MediumComponent medium = MediumComponent.KEY.get(recipient);
            return medium != null && medium.inTrainChannel;
        }
        if (isMedium) return false;
        if (recipient.level() != sender.level()) return false;
        double range = Tunable.LIVING_CHAT_RANGE.doubleValue();
        return sender.distanceToSqr(recipient) <= range * range;
    }
}
