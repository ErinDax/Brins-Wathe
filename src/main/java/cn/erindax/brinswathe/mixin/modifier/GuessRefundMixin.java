package cn.erindax.brinswathe.mixin.modifier;

import cn.erindax.brinswathe.modifier.GuessRefund;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "org.agmas.noellesroles.AbilityPlayerComponent", remap = false)
public abstract class GuessRefundMixin {
    @Shadow
    @Final
    private Player player;
    @Shadow
    public int cooldown;

    @Inject(method = "sync", at = @At("HEAD"))
    private void brinRefundBlockedGuess(CallbackInfo ci) {
        this.cooldown = GuessRefund.refunded(this.player, this.cooldown);
    }
}
