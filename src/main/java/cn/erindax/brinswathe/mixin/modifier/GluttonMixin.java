package cn.erindax.brinswathe.mixin.modifier;

import cn.erindax.brinswathe.registry.ModModifiers;
import cn.erindax.brinswathe.registry.ModRoles;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public abstract class GluttonMixin {
    @Inject(method = "getUseDuration", at = @At("RETURN"), cancellable = true)
    private void brinGluttonEatsFaster(ItemStack stack, LivingEntity entity, CallbackInfoReturnable<Integer> cir) {
        if (!(entity instanceof Player player)) return;
        if (!ModModifiers.hasModifier(player, ModModifiers.GLUTTON)
            && !GameWorldComponent.KEY.get(player.level()).isRole(player, ModRoles.LIANGZI)) return;
        UseAnim anim = stack.getUseAnimation();
        if (anim != UseAnim.EAT && anim != UseAnim.DRINK) return;
        if (cir.getReturnValueI() >= 1) cir.setReturnValue(1);
    }
}
