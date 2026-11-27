package cn.erindax.brinswathe.mixin.system;

import cn.erindax.brinswathe.mode.RoleWeights;
import com.mojang.brigadier.context.CommandContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "dev.doctor4t.wathe.command.GameSettingsCommand", remap = false)
public class GameSettingsWeightsMixin {
    @Inject(method = "lambda$register$4", at = @At("HEAD"), cancellable = true)
    private static void brinSetWeights(CommandContext<?> context, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(RoleWeights.applyFromCommand(context));
    }
}
