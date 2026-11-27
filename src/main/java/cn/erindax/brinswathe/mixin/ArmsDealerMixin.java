package cn.erindax.brinswathe.mixin;

import cn.erindax.brinswathe.component.ArmsDealerComponent;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import dev.doctor4t.wathe.block.FoodPlatterBlock;
import dev.doctor4t.wathe.block.TrimmedBedBlock;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.index.WatheItems;
import dev.doctor4t.wathe.item.GrenadeItem;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.BsXinQin.kinswathe.KinsWatheItems;
import org.BsXinQin.kinswathe.items.PoisonInjectorItem;
import org.BsXinQin.kinswathe.packet.items.BlowgunC2SPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public final class ArmsDealerMixin {
    private ArmsDealerMixin() {
    }

    @Mixin(value = GameFunctions.class, remap = false)
    public abstract static class Kill {
        @Inject(
            method = "killPlayer(Lnet/minecraft/world/entity/player/Player;ZLnet/minecraft/world/entity/player/Player;Lnet/minecraft/resources/ResourceLocation;)V",
            at = @At("RETURN")
        )
        private static void brinRotateOnKill(
            Player victim,
            boolean spawnBody,
            Player attacker,
            ResourceLocation deathReason,
            CallbackInfo ci
        ) {
            if (!(attacker instanceof ServerPlayer killer) || killer.level().isClientSide) return;
            if (killer.equals(victim) || GameFunctions.isPlayerAliveAndSurvival(victim)) return;
            if (GameConstants.DeathReasons.FELL_OUT_OF_TRAIN.equals(deathReason)) return;
            if (GameConstants.DeathReasons.POISON.equals(deathReason)
                && !ArmsDealerComponent.isCurrentWeapon(killer, KinsWatheItems.POISON_INJECTOR)) {
                return;
            }
            ArmsDealerComponent.rotateWeapon(killer);
        }
    }

    @Mixin(GrenadeItem.class)
    public abstract static class Grenade {
        @Inject(method = "use", at = @At("HEAD"))
        private void brinCaptureRotationGrenade(
            Level level,
            Player player,
            InteractionHand hand,
            CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir,
            @Share("rotationGrenade") LocalBooleanRef rotationGrenade
        ) {
            rotationGrenade.set(!level.isClientSide
                && player instanceof ServerPlayer
                && ArmsDealerComponent.isRotationWeapon(player.getItemInHand(hand)));
        }

        @Inject(method = "use", at = @At("RETURN"))
        private void brinRestoreMissedGrenade(
            Level level,
            Player player,
            InteractionHand hand,
            CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir,
            @Share("rotationGrenade") LocalBooleanRef rotationGrenade
        ) {
            if (rotationGrenade.get() && player instanceof ServerPlayer serverPlayer) {
                ArmsDealerComponent.restoreMissedGrenade(serverPlayer, hand);
            }
        }
    }

    @Mixin(PoisonInjectorItem.class)
    public abstract static class Injector {
        @Inject(method = "interactLivingEntity", at = @At("HEAD"))
        private void brinCaptureRotationInjector(
            ItemStack stack,
            Player player,
            LivingEntity target,
            InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir,
            @Share("rotationInjector") LocalBooleanRef rotationInjector
        ) {
            rotationInjector.set(!player.level().isClientSide
                && player instanceof ServerPlayer
                && target instanceof Player other
                && other != player
                && GameFunctions.isPlayerAliveAndSurvival(other)
                && ArmsDealerComponent.isRotationWeapon(stack));
        }

        @Inject(method = "interactLivingEntity", at = @At("RETURN"))
        private void brinRotateOnInjectorHit(
            ItemStack stack,
            Player player,
            LivingEntity target,
            InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir,
            @Share("rotationInjector") LocalBooleanRef rotationInjector
        ) {
            if (rotationInjector.get()
                && cir.getReturnValue().consumesAction()
                && player instanceof ServerPlayer serverPlayer) {
                ArmsDealerComponent.rotateWeapon(serverPlayer);
            }
        }
    }

    @Mixin(BlowgunC2SPacket.Receiver.class)
    public abstract static class Blowgun {
        @Inject(
            method = "receive(Lorg/BsXinQin/kinswathe/packet/items/BlowgunC2SPacket;Lnet/fabricmc/fabric/api/networking/v1/ServerPlayNetworking$Context;)V",
            at = @At("TAIL"),
            remap = false
        )
        private void brinRotateOnBlowgunHit(
            BlowgunC2SPacket payload,
            ServerPlayNetworking.Context context,
            CallbackInfo ci
        ) {
            ServerPlayer shooter = context.player();
            if (!ArmsDealerComponent.isCurrentWeapon(shooter, KinsWatheItems.BLOWGUN)) return;
            if (!ArmsDealerComponent.ownsRotationWeapon(shooter)) return;
            Entity entity = shooter.serverLevel().getEntity(payload.target());
            if (!(entity instanceof Player target) || target == shooter) return;
            if (target.distanceTo(shooter) > 15.0F) return;
            if (!GameFunctions.isPlayerAliveAndSurvival(target)) return;
            ArmsDealerComponent.rotateWeapon(shooter);
        }
    }

    @Mixin(FoodPlatterBlock.class)
    public abstract static class Platter {
        @Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
        private void brinGuardAndTrackPoisonVial(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            BlockHitResult hit,
            CallbackInfoReturnable<InteractionResult> cir,
            @Share("rotationPoison") LocalBooleanRef rotationPoison
        ) {
            ItemStack mainHand = player.getMainHandItem();
            if (mainHand.is(WatheItems.POISON_VIAL)
                && player.getCooldowns().isOnCooldown(WatheItems.POISON_VIAL)) {
                cir.setReturnValue(InteractionResult.FAIL);
                return;
            }
            rotationPoison.set(!level.isClientSide
                && player instanceof ServerPlayer
                && mainHand.is(WatheItems.POISON_VIAL)
                && ArmsDealerComponent.isRotationWeapon(mainHand));
        }

        @Inject(method = "useWithoutItem", at = @At("RETURN"))
        private void brinRotateAfterPoisonVial(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            BlockHitResult hit,
            CallbackInfoReturnable<InteractionResult> cir,
            @Share("rotationPoison") LocalBooleanRef rotationPoison
        ) {
            if (rotationPoison.get()
                && player instanceof ServerPlayer serverPlayer
                && !ArmsDealerComponent.ownsRotationWeapon(serverPlayer)) {
                ArmsDealerComponent.rotateWeapon(serverPlayer);
            }
        }
    }

    @Mixin(TrimmedBedBlock.class)
    public abstract static class Bed {
        @Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
        private void brinGuardAndTrackScorpion(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            BlockHitResult hit,
            CallbackInfoReturnable<InteractionResult> cir,
            @Share("rotationScorpion") LocalBooleanRef rotationScorpion
        ) {
            ItemStack mainHand = player.getMainHandItem();
            if (mainHand.is(WatheItems.SCORPION)
                && player.getCooldowns().isOnCooldown(WatheItems.SCORPION)) {
                cir.setReturnValue(InteractionResult.FAIL);
                return;
            }
            rotationScorpion.set(!level.isClientSide
                && player instanceof ServerPlayer
                && mainHand.is(WatheItems.SCORPION)
                && ArmsDealerComponent.isRotationWeapon(mainHand));
        }

        @Inject(method = "useWithoutItem", at = @At("RETURN"))
        private void brinRotateAfterScorpion(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            BlockHitResult hit,
            CallbackInfoReturnable<InteractionResult> cir,
            @Share("rotationScorpion") LocalBooleanRef rotationScorpion
        ) {
            if (rotationScorpion.get()
                && player instanceof ServerPlayer serverPlayer
                && !ArmsDealerComponent.ownsRotationWeapon(serverPlayer)) {
                ArmsDealerComponent.rotateWeapon(serverPlayer);
            }
        }
    }
}
