package cn.erindax.brinswathe.mixin.system;

import cn.erindax.brinswathe.registry.ModSounds;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "org.agmas.noellesroles.item.FakeKnifeItem")
public abstract class FakeKnifeSoundMixin {
    @WrapOperation(
        method = "method_7836",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;playSound(Lnet/minecraft/sounds/SoundEvent;FF)V"
        )
    )
    private void brinPlaySkinPrepareSound(
        Player user,
        SoundEvent sound,
        float volume,
        float pitch,
        Operation<Void> original
    ) {
        ItemStack stack = user.getUseItem();
        if (stack.isEmpty()) stack = user.getMainHandItem();
        if (ModSounds.playDynamicKnifePrepare(user, stack, volume, pitch)) return;
        original.call(user, ModSounds.knifePrepare(stack), ModSounds.knifePrepareVolume(stack), pitch);
    }
}
