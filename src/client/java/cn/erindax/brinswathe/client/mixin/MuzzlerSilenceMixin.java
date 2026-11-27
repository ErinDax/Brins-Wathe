package cn.erindax.brinswathe.client.mixin;

import cn.erindax.brinswathe.client.role.MuzzlerSilenceClient;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public final class MuzzlerSilenceMixin {
    private MuzzlerSilenceMixin() {
    }

    @Environment(EnvType.CLIENT)
    @Mixin(SoundManager.class)
    public abstract static class SoundManagerMute {
        @Inject(method = "play", at = @At("HEAD"), cancellable = true)
        private void brinMutePlay(SoundInstance sound, CallbackInfo ci) {
            if (MuzzlerSilenceClient.isLocalDeafened()) ci.cancel();
        }

        @Inject(method = "playDelayed", at = @At("HEAD"), cancellable = true)
        private void brinMutePlayDelayed(SoundInstance sound, int delay, CallbackInfo ci) {
            if (MuzzlerSilenceClient.isLocalDeafened()) ci.cancel();
        }
    }

    @Environment(EnvType.CLIENT)
    @Mixin(SoundEngine.class)
    public abstract static class SoundEngineMute {
        @Inject(
            method = "calculateVolume(FLnet/minecraft/sounds/SoundSource;)F",
            at = @At("HEAD"),
            cancellable = true
        )
        private void brinMuteActiveChannels(float volume, SoundSource source, CallbackInfoReturnable<Float> cir) {
            if (MuzzlerSilenceClient.isLocalDeafened()) cir.setReturnValue(0.0F);
        }
    }

    @Environment(EnvType.CLIENT)
    @Mixin(LivingEntityRenderer.class)
    public abstract static class PlayerLayers<T extends LivingEntity, M extends EntityModel<T>> {
        @WrapOperation(
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(
                value = "INVOKE",
                target = "Lnet/minecraft/client/renderer/entity/layers/RenderLayer;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/Entity;FFFFFF)V"
            )
        )
        private void brinHideLayersOnBlackout(
            RenderLayer<T, M> layer,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            Entity entity,
            float limbSwing,
            float limbSwingAmount,
            float partialTicks,
            float ageInTicks,
            float netHeadYaw,
            float headPitch,
            Operation<Void> original
        ) {
            if (entity instanceof Player player
                && MuzzlerSilenceClient.isBlackoutActive(player.level())
                && !(layer instanceof ItemInHandLayer<?, ?>)) {
                return;
            }
            original.call(
                layer,
                poseStack,
                bufferSource,
                packedLight,
                entity,
                limbSwing,
                limbSwingAmount,
                partialTicks,
                ageInTicks,
                netHeadYaw,
                headPitch
            );
        }
    }
}
