package cn.erindax.brinswathe.mixin.system;

import cn.erindax.brinswathe.skin.KnifeSkins;
import dev.doctor4t.wathe.item.RevolverItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "dev.doctor4t.wathe.index.WatheCosmetics", remap = false)
public interface WatheCosmeticsSkinMixin {
    @Inject(method = "getSkin", at = @At("HEAD"), cancellable = true)
    private static void brinReadNbtSkin(ItemStack stack, CallbackInfoReturnable<String> cir) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return;
        var nbt = data.copyTag();
        if (nbt.contains("wathe_skin")) {
            String raw = nbt.getString("wathe_skin");
            String resolved = stack.getItem() instanceof RevolverItem
                ? KnifeSkins.resolveGunSkinName(raw)
                : KnifeSkins.resolveKnifeSkinName(raw);
            cir.setReturnValue(resolved == null || resolved.isBlank() ? raw : resolved);
        }
    }
}
