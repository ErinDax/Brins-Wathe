package cn.erindax.brinswathe.client.mixin.ui;

import cn.erindax.brinswathe.client.ability.AbilityHudRenderer;
import cn.erindax.brinswathe.client.BrinsWatheClient;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(Gui.class)
public abstract class AbilityHudMixin {
    private static final float BLIND_FADE_IN_TICKS = 10.0F;
    private static final float BLIND_FADE_OUT_TICKS = 15.0F;
    private static final float BLIND_MAX_ALPHA = 255.0F;

    @Shadow
    @Nullable
    private Component title;
    @Shadow
    @Nullable
    private Component subtitle;
    @Shadow
    private int titleTime;
    @Shadow
    private int titleFadeInTime;
    @Shadow
    private int titleStayTime;
    @Shadow
    private int titleFadeOutTime;

    @Shadow
    public abstract Font getFont();

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V", at = @At("TAIL"))
    private void brinOnRenderHud(GuiGraphics context, DeltaTracker tickCounter, CallbackInfo ci) {
        AbilityHudRenderer.render(context);
        brinRenderBlindnessOverlay(context, tickCounter);
    }

    private void brinRenderBlindnessOverlay(GuiGraphics context, DeltaTracker tickCounter) {
        int remaining = BrinsWatheClient.getBlindFlashRemaining();
        if (remaining <= 0) return;
        int total = Math.max(BrinsWatheClient.getBlindFlashTotal(), 1);
        float partial = tickCounter.getGameTimeDeltaPartialTick(true);
        float remainingF = Math.max(0.0F, remaining - partial);
        float elapsedF = Math.max(0.0F, total - remainingF);
        float fadeIn = elapsedF / BLIND_FADE_IN_TICKS;
        float fadeOut = remainingF / BLIND_FADE_OUT_TICKS;
        float alphaRatio = Math.min(1.0F, Math.min(fadeIn, fadeOut));
        int alpha = (int) (alphaRatio * BLIND_MAX_ALPHA);
        if (alpha <= 0) return;
        context.fill(0, 0, context.guiWidth(), context.guiHeight(), alpha << 24);
        brinRenderTitleOverBlindness(context, tickCounter);
    }

    private void brinRenderTitleOverBlindness(GuiGraphics context, DeltaTracker tickCounter) {
        if (this.title == null || this.titleTime <= 0) return;
        float remaining = (float) this.titleTime - tickCounter.getGameTimeDeltaPartialTick(false);
        int fade = 255;
        if (this.titleFadeInTime > 0 && this.titleTime > this.titleFadeOutTime + this.titleStayTime) {
            float elapsed = (float) (this.titleFadeInTime + this.titleStayTime + this.titleFadeOutTime) - remaining;
            fade = (int) (elapsed * 255.0F / (float) this.titleFadeInTime);
        }
        if (this.titleFadeOutTime > 0 && this.titleTime <= this.titleFadeOutTime) {
            fade = (int) (remaining * 255.0F / (float) this.titleFadeOutTime);
        }
        fade = Mth.clamp(fade, 0, 255);
        if (fade <= 8) return;
        Font font = this.getFont();
        int color = 0xFFFFFF | (fade << 24);
        context.pose().pushPose();
        context.pose().translate(context.guiWidth() / 2.0F, context.guiHeight() / 2.0F, 0.0F);
        context.pose().pushPose();
        context.pose().scale(4.0F, 4.0F, 4.0F);
        int titleWidth = font.width(this.title);
        context.drawString(font, this.title, -titleWidth / 2, -10, color, true);
        context.pose().popPose();
        if (this.subtitle != null) {
            context.pose().pushPose();
            context.pose().scale(2.0F, 2.0F, 2.0F);
            int subtitleWidth = font.width(this.subtitle);
            context.drawString(font, this.subtitle, -subtitleWidth / 2, 5, color, true);
            context.pose().popPose();
        }
        context.pose().popPose();
    }
}
