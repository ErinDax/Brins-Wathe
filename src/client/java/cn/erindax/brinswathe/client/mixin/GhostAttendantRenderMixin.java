package cn.erindax.brinswathe.client.mixin;

import cn.erindax.brinswathe.component.GhostAttendantComponent;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
public final class GhostAttendantRenderMixin {
    private GhostAttendantRenderMixin() {
    }

    @Environment(EnvType.CLIENT)
    @Mixin(PlayerRenderer.class)
    public abstract static class ModelProps {
        @Inject(method = "setModelProperties", at = @At("TAIL"))
        private void brinShowFullWraithBody(AbstractClientPlayer player, CallbackInfo ci) {
            if (!GhostAttendantComponent.isVisibleWraith(player)) return;
            PlayerModel<AbstractClientPlayer> model = ((PlayerRenderer) (Object) this).getModel();
            model.setAllVisible(true);
            model.hat.visible = player.isModelPartShown(PlayerModelPart.HAT);
            model.jacket.visible = player.isModelPartShown(PlayerModelPart.JACKET);
            model.leftPants.visible = player.isModelPartShown(PlayerModelPart.LEFT_PANTS_LEG);
            model.rightPants.visible = player.isModelPartShown(PlayerModelPart.RIGHT_PANTS_LEG);
            model.leftSleeve.visible = player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE);
            model.rightSleeve.visible = player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);
        }
    }

    @Environment(EnvType.CLIENT)
    @Mixin(LivingEntityRenderer.class)
    public abstract static class GhostTint {
        @ModifyConstant(
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            constant = @Constant(intValue = 654311423)
        )
        private int brinGhostWraithTint(int original, LivingEntity entity) {
            if (entity instanceof Player player && GhostAttendantComponent.isVisibleWraith(player)) {
                return 0x7AD8F4FF;
            }
            return original;
        }
    }
}
