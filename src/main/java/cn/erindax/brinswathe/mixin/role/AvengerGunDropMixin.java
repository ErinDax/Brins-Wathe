package cn.erindax.brinswathe.mixin.role;

import cn.erindax.brinswathe.registry.ModRoles;
import cn.erindax.brinswathe.component.ArmsDealerComponent;
import cn.erindax.brinswathe.role.CowboyDuel;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.index.WatheItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = dev.doctor4t.wathe.game.GameFunctions.class, remap = false)
public abstract class AvengerGunDropMixin {
    @Inject(method = "shouldDropOnDeath", at = @At("HEAD"), cancellable = true)
    private static void brinKeepDuelGun(
        ItemStack stack,
        Player player,
        CallbackInfoReturnable<Boolean> cir
    ) {
        if (player == null || stack.isEmpty()) return;
        if (CowboyDuel.isDuelGun(stack)
            || ArmsDealerComponent.isRotationWeapon(stack)
            || (stack.is(WatheItems.REVOLVER)
                && GameWorldComponent.KEY.get(player.level()).isRole(player, ModRoles.ARMS_DEALER))) {
            cir.setReturnValue(false);
        }
    }
}
