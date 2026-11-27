package cn.erindax.brinswathe.mixin.system;

import cn.erindax.brinswathe.modifier.Punishment;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class SwapperTrackMixin {
    @Inject(method = "moveTo(DDD)V", at = @At("HEAD"))
    private void brinTrackSwap(double x, double y, double z, CallbackInfo ci) {
        Punishment.onMoved((ServerPlayer) (Object) this);
    }
}
