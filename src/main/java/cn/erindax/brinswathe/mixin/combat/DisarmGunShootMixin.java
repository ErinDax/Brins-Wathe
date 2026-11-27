package cn.erindax.brinswathe.mixin.combat;

import cn.erindax.brinswathe.role.Disarm;
import dev.doctor4t.wathe.util.GunShootPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GunShootPayload.Receiver.class)
public abstract class DisarmGunShootMixin {
    @Inject(
        method = "receive(Ldev/doctor4t/wathe/util/GunShootPayload;Lnet/fabricmc/fabric/api/networking/v1/ServerPlayNetworking$Context;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void brinRejectDisarmedShot(GunShootPayload payload, ServerPlayNetworking.Context context, CallbackInfo ci) {
        if (Disarm.isDisarmed(context.player())) ci.cancel();
    }
}
