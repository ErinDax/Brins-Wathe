package cn.erindax.brinswathe.mixin.role;

import cn.erindax.brinswathe.feature.AfkKickManager;
import cn.erindax.brinswathe.registry.ModRoles;
import cn.erindax.brinswathe.component.GhostAttendantComponent;
import cn.erindax.brinswathe.role.Subversion;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public final class GhostAttendantMixin {
    private GhostAttendantMixin() {
    }

    @Mixin(value = GameFunctions.class, remap = false)
    public abstract static class Death {
        @Inject(
            method = "killPlayer(Lnet/minecraft/world/entity/player/Player;ZLnet/minecraft/world/entity/player/Player;Lnet/minecraft/resources/ResourceLocation;)V",
            at = @At("RETURN")
        )
        private static void brinTurnIntoWraith(
            Player victim,
            boolean spawnBody,
            Player killer,
            ResourceLocation deathReason,
            CallbackInfo ci
        ) {
            if (!(victim instanceof ServerPlayer serverPlayer) || serverPlayer.level().isClientSide) return;
            if (GameFunctions.isPlayerAliveAndSurvival(serverPlayer) || !serverPlayer.isSpectator()) return;
            if (GameConstants.DeathReasons.FELL_OUT_OF_TRAIN.equals(deathReason)) return;
            if (AfkKickManager.isExecuting(serverPlayer) || Subversion.isPunishing(serverPlayer)) return;
            GameWorldComponent game = GameWorldComponent.KEY.get(serverPlayer.level());
            if (game == null || !game.isRunning() || !game.isRole(serverPlayer, ModRoles.GHOST_ATTENDANT)) return;
            GhostAttendantComponent comp = GhostAttendantComponent.KEY.get(serverPlayer);
            if (comp != null && !comp.isWraith()) {
                comp.activateWraith(serverPlayer);
            }
        }
    }

    @Mixin(ServerPlayer.class)
    public abstract static class ServerSpectator {
        @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
        private void brinPossessOnSpectatorAttack(Entity target, CallbackInfo ci) {
            ServerPlayer self = (ServerPlayer) (Object) this;
            if (!GhostAttendantComponent.isWraith(self)) return;
            ci.cancel();
            GhostAttendantComponent.tryPossess(self, target);
        }

        @Inject(method = "setCamera", at = @At("HEAD"), cancellable = true)
        private void brinRestrictWraithCamera(@Nullable Entity entityToSpectate, CallbackInfo ci) {
            ServerPlayer self = (ServerPlayer) (Object) this;
            if (!GhostAttendantComponent.isWraith(self)) return;
            if (entityToSpectate == null || entityToSpectate == self) return;
            GhostAttendantComponent comp = GhostAttendantComponent.KEY.get(self);
            if (comp == null || !entityToSpectate.getUUID().equals(comp.possessedTarget())) {
                ci.cancel();
            }
        }
    }

    @Mixin(Entity.class)
    public abstract static class VisibleWraith {
        @Inject(method = "isInvisibleTo", at = @At("HEAD"), cancellable = true)
        private void brinShowVisibleWraith(Player viewer, CallbackInfoReturnable<Boolean> cir) {
            if ((Object) this instanceof Player player && GhostAttendantComponent.isVisibleWraith(player)) {
                cir.setReturnValue(false);
            }
        }
    }
}
