package cn.erindax.brinswathe.client.mixin.role;

import cn.erindax.brinswathe.client.role.DisguiseClient;
import cn.erindax.brinswathe.client.role.MuzzlerSilenceClient;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.doctor4t.wathe.client.gui.RoleNameRenderer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Environment(EnvType.CLIENT)
@Mixin(RoleNameRenderer.class)
public abstract class DisguisedNameTagMixin {
    @WrapOperation(
        method = "renderHud",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getDisplayName()Lnet/minecraft/network/chat/Component;"
        )
    )
    private static Component brinDisguisedName(Player player, Operation<Component> original) {
        if (MuzzlerSilenceClient.isBlackoutActive(player.level())) {
            return Component.literal("??????").withStyle(ChatFormatting.OBFUSCATED, ChatFormatting.DARK_GRAY);
        }
        Component disguised = DisguiseClient.disguisedName(player);
        return disguised == null ? original.call(player) : disguised;
    }
}
