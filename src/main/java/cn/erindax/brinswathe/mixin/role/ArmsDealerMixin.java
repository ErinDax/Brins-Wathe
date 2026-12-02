package cn.erindax.brinswathe.mixin.role;

import cn.erindax.brinswathe.role.ArmsDealer;
import dev.doctor4t.wathe.block.FoodPlatterBlock;
import dev.doctor4t.wathe.block.TrimmedBedBlock;
import dev.doctor4t.wathe.index.WatheItems;
import dev.doctor4t.wathe.util.GunShootPayload;
import dev.doctor4t.wathe.util.KnifeStabPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.BsXinQin.kinswathe.packet.items.BlowgunC2SPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public final class ArmsDealerMixin {
    private ArmsDealerMixin() {
    }

    @Mixin(KnifeStabPayload.Receiver.class)
    public abstract static class KnifeStab {
        @Inject(
            method = "receive(Ldev/doctor4t/wathe/util/KnifeStabPayload;Lnet/fabricmc/fabric/api/networking/v1/ServerPlayNetworking$Context;)V",
            at = @At("HEAD"),
            cancellable = true
        )
        private void brinRejectArmsDealerStab(KnifeStabPayload payload, ServerPlayNetworking.Context context, CallbackInfo ci) {
            if (ArmsDealer.isRestricted(context.player())) ci.cancel();
        }
    }

    @Mixin(GunShootPayload.Receiver.class)
    public abstract static class GunShoot {
        @Inject(
            method = "receive(Ldev/doctor4t/wathe/util/GunShootPayload;Lnet/fabricmc/fabric/api/networking/v1/ServerPlayNetworking$Context;)V",
            at = @At("HEAD"),
            cancellable = true
        )
        private void brinRejectArmsDealerShot(GunShootPayload payload, ServerPlayNetworking.Context context, CallbackInfo ci) {
            if (ArmsDealer.isRestricted(context.player())) ci.cancel();
        }
    }

    @Mixin(BlowgunC2SPacket.Receiver.class)
    public abstract static class Blowgun {
        @Inject(
            method = "receive(Lorg/BsXinQin/kinswathe/packet/items/BlowgunC2SPacket;Lnet/fabricmc/fabric/api/networking/v1/ServerPlayNetworking$Context;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
        )
        private void brinRejectArmsDealerBlowgun(
            BlowgunC2SPacket payload,
            ServerPlayNetworking.Context context,
            CallbackInfo ci
        ) {
            if (ArmsDealer.isRestricted(context.player())) ci.cancel();
        }
    }

    @Mixin(FoodPlatterBlock.class)
    public abstract static class Platter {
        @Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
        private void brinGuardPoisonVial(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            BlockHitResult hit,
            CallbackInfoReturnable<InteractionResult> cir
        ) {
            ItemStack mainHand = player.getMainHandItem();
            if (!mainHand.is(WatheItems.POISON_VIAL)) return;
            if (player.getCooldowns().isOnCooldown(WatheItems.POISON_VIAL) || ArmsDealer.denies(player, mainHand)) {
                cir.setReturnValue(InteractionResult.FAIL);
            }
        }
    }

    @Mixin(TrimmedBedBlock.class)
    public abstract static class Bed {
        @Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
        private void brinGuardScorpion(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            BlockHitResult hit,
            CallbackInfoReturnable<InteractionResult> cir
        ) {
            ItemStack mainHand = player.getMainHandItem();
            if (!mainHand.is(WatheItems.SCORPION)) return;
            if (player.getCooldowns().isOnCooldown(WatheItems.SCORPION) || ArmsDealer.denies(player, mainHand)) {
                cir.setReturnValue(InteractionResult.FAIL);
            }
        }
    }
}
