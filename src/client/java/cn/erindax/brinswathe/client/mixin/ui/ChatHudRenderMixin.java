package cn.erindax.brinswathe.client.mixin.ui;

import cn.erindax.brinswathe.client.feature.ChatHudGate;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;

@Environment(EnvType.CLIENT)
@Mixin(value = ChatComponent.class, priority = 2000)
public abstract class ChatHudRenderMixin {
    @WrapMethod(method = "render")
    private void brinAlwaysRenderChat(
        GuiGraphics graphics,
        int tickCount,
        int mouseX,
        int mouseY,
        boolean focused,
        Operation<Void> original
    ) {
        ChatHudGate.enter();
        try {
            original.call(graphics, tickCount, mouseX, mouseY, focused);
        } finally {
            ChatHudGate.exit();
        }
    }
}
