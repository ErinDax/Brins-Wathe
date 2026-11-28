package cn.erindax.brinswathe.client.mixin.ui;

import dev.doctor4t.wathe.client.gui.LobbyPlayersRenderer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(LobbyPlayersRenderer.class)
public abstract class LobbyThankYouHideMixin {
    @Inject(
        method = "renderHud",
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V",
            ordinal = 0,
            shift = At.Shift.AFTER
        ),
        cancellable = true
    )
    private static void brinHideWatheThankYou(
        Font font,
        LocalPlayer player,
        GuiGraphics graphics,
        CallbackInfo ci
    ) {
        ci.cancel();
    }
}
