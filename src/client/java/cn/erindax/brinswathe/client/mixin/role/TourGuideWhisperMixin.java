package cn.erindax.brinswathe.client.mixin.role;

import cn.erindax.brinswathe.client.role.TourGuideClient;
import dev.doctor4t.wathe.api.WatheGameModes;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.client.gui.RoundTextRenderer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(RoundTextRenderer.class)
public abstract class TourGuideWhisperMixin {
    @Shadow(remap = false)
    private static int welcomeTime;

    @Inject(method = "renderHud", at = @At("HEAD"))
    private static void brinRenderTourGuideWhisper(Font font, LocalPlayer player, GuiGraphics graphics, CallbackInfo ci) {
        if (welcomeTime <= 0 || welcomeTime > 60 || player == null) return;
        if (GameWorldComponent.KEY.get(player.level()).getGameMode() == WatheGameModes.LOOSE_ENDS) return;
        if (!TourGuideClient.showsWhisper()) return;
        Component line = Component.translatable("hud.brinswathe.tour_guide.whisper");
        graphics.pose().pushPose();
        graphics.pose().translate(graphics.guiWidth() / 2.0F, graphics.guiHeight() / 2.0F + 33.5F, 0.0F);
        graphics.pose().scale(0.85F, 0.85F, 1.0F);
        graphics.drawString(font, line, -font.width(line) / 2, 0, 0xB08AC8);
        graphics.pose().popPose();
    }
}
