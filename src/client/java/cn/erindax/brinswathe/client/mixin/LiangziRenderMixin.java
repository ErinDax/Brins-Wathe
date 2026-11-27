package cn.erindax.brinswathe.client.mixin;

import cn.erindax.brinswathe.client.BrinsWatheClient;
import cn.erindax.brinswathe.client.role.MuzzlerSilenceClient;
import cn.erindax.brinswathe.component.LiangziComponent;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(PlayerRenderer.class)
public abstract class LiangziRenderMixin {
    @Inject(
        method = "scale(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;F)V",
        at = @At("TAIL")
    )
    private void brinScaleLiangziWidth(
        AbstractClientPlayer player,
        PoseStack poseStack,
        float partialTick,
        CallbackInfo ci
    ) {
        if (BrinsWatheClient.isCowboyDuelHidingIdentities()) return;
        if (MuzzlerSilenceClient.isBlackoutActive(player.level())) return;
        float widthScale = LiangziComponent.widthScale(player);
        if (widthScale != 1.0F) {
            poseStack.scale(widthScale, 1.0F, widthScale);
        }
    }
}
