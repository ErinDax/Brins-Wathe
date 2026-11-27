package cn.erindax.brinswathe.mixin.role;

import cn.erindax.brinswathe.role.BoneharvesterCorpseManager;
import cn.erindax.brinswathe.registry.ModRoles;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameFunctions.class)
public abstract class BoneharvesterKillMixin {

    @Inject(
        method = "killPlayer(Lnet/minecraft/world/entity/player/Player;ZLnet/minecraft/world/entity/player/Player;Lnet/minecraft/resources/ResourceLocation;)V",
        at = @At("RETURN")
    )
    private static void brinBoneharvesterDelayedCorpse(
        Player victim,
        boolean spawnBody,
        Player attacker,
        ResourceLocation deathReason,
        CallbackInfo ci
    ) {
        if (!spawnBody || attacker == null || victim.level().isClientSide) return;
        if (attacker.equals(victim)) return;
        if (!GameFunctions.isPlayerEliminated(victim)) return;

        GameWorldComponent gameWorld = GameWorldComponent.KEY.get(attacker.level());
        if (!gameWorld.isRole(attacker, ModRoles.BONEHARVESTER)) return;

        BoneharvesterCorpseManager.markCorpseDelayed(victim);
    }
}
