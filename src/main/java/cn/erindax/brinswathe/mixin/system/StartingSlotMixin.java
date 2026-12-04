package cn.erindax.brinswathe.mixin.system;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import org.BsXinQin.kinswathe.KinsWatheGameSettings;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(KinsWatheGameSettings.class)
public abstract class StartingSlotMixin {
    @WrapOperation(
        method = "*",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/world/entity/player/Inventory;selected:I",
            opcode = Opcodes.PUTFIELD
        )
    )
    private static void brinSelectFirstEmptySlot(Inventory inventory, int slot, Operation<Void> original) {
        int chosen = brinFirstEmptySlot(inventory, slot);
        original.call(inventory, chosen);
        if (inventory.player instanceof ServerPlayer player && player.connection != null) {
            player.connection.send(new ClientboundSetCarriedItemPacket(chosen));
        }
    }

    @Unique
    private static int brinFirstEmptySlot(Inventory inventory, int fallback) {
        for (int index = 0; index < Inventory.getSelectionSize(); index++) {
            if (inventory.getItem(index).isEmpty()) return index;
        }
        return fallback;
    }
}
