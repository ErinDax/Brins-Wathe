package cn.erindax.brinswathe.client.mixin.system;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.doctor4t.wathe.client.WatheClient;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.entity.player.Inventory;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Environment(EnvType.CLIENT)
@Mixin(WatheClient.class)
public abstract class StartingSlotClientMixin {
    @WrapWithCondition(
        method = "*",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/world/entity/player/Inventory;selected:I",
            opcode = Opcodes.PUTFIELD
        )
    )
    private static boolean brinLetServerPickStartingSlot(Inventory inventory, int slot) {
        return false;
    }
}
