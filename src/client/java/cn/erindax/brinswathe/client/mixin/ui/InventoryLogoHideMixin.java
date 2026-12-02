package cn.erindax.brinswathe.client.mixin.ui;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.doctor4t.wathe.client.gui.screen.ingame.LimitedInventoryScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Environment(EnvType.CLIENT)
@Mixin(LimitedInventoryScreen.class)
public abstract class InventoryLogoHideMixin {
    @WrapWithCondition(
        method = "drawBackground(Lnet/minecraft/client/gui/GuiGraphics;FII)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;innerBlit(Lnet/minecraft/resources/ResourceLocation;IIIIIFFFFFFFF)V"
        )
    )
    private boolean brinHideWatheLogo(
        GuiGraphics graphics,
        ResourceLocation texture,
        int x1,
        int x2,
        int y1,
        int y2,
        int z,
        float u1,
        float u2,
        float v1,
        float v2,
        float red,
        float green,
        float blue,
        float alpha
    ) {
        return !LimitedInventoryScreen.ID.equals(texture);
    }
}
