package cn.erindax.brinswathe.mixin.role;

import cn.erindax.brinswathe.registry.ModRoles;
import cn.erindax.brinswathe.component.SniperComponent;
import cn.erindax.brinswathe.config.ModConfig;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameFunctions.class)
public abstract class SniperKillTrackingMixin {
    @Inject(
        method = "killPlayer(Lnet/minecraft/world/entity/player/Player;ZLnet/minecraft/world/entity/player/Player;Lnet/minecraft/resources/ResourceLocation;)V",
        at = @At("RETURN")
    )
    private static void brinSniperConsumeShotFlag(
        Player victim,
        boolean spawnBody,
        Player attacker,
        ResourceLocation deathReason,
        CallbackInfo callback
    ) {
        if (attacker == null || attacker.level().isClientSide) return;
        SniperComponent sniper = SniperComponent.KEY.get(attacker);
        if (sniper == null) return;
        sniper.consumeShotKillPending();
        if (attacker.equals(victim)) return;
        if (GameFunctions.isPlayerAliveAndSurvival(victim)) return;
        GameWorldComponent game = GameWorldComponent.KEY.get(attacker.level());
        if (!game.isRole(attacker, ModRoles.SNIPER)) return;
        if (sniper.isOpeningLocked()) return;
        sniper.addRecoveryProgress(ModConfig.sniperKillTaskProgress(), ModConfig.sniperTasksToReset());
    }
}
