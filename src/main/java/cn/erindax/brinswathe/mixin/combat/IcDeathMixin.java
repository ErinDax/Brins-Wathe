package cn.erindax.brinswathe.mixin.combat;

import cn.erindax.brinswathe.feature.AfkKickManager;
import cn.erindax.brinswathe.compat.NoelleAccess;
import cn.erindax.brinswathe.combat.ShieldPierce;
import cn.erindax.brinswathe.command.PlayerCommands;
import cn.erindax.brinswathe.component.GhostAttendantComponent;
import cn.erindax.brinswathe.component.LiangziComponent;
import cn.erindax.brinswathe.role.Copycat;
import cn.erindax.brinswathe.role.Priest;
import cn.erindax.brinswathe.role.Subversion;
import cn.erindax.brinswathe.role.CowboyDuel;
import cn.erindax.brinswathe.component.RoundRecapComponent;
import cn.erindax.brinswathe.component.PuppeteerControlComponent;
import cn.erindax.brinswathe.config.Tunable;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.WatheRoles;
import dev.doctor4t.wathe.api.event.AllowPlayerDeath;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameFunctions.class)
public abstract class IcDeathMixin {
    @Unique
    private static final ResourceLocation IGNITED =
        ResourceLocation.fromNamespaceAndPath("stupid_express", "ignited");

    @WrapOperation(
        method = "killPlayer(Lnet/minecraft/world/entity/player/Player;ZLnet/minecraft/world/entity/player/Player;Lnet/minecraft/resources/ResourceLocation;)V",
        at = @At(
            value = "INVOKE",
            target = "Ldev/doctor4t/wathe/api/event/AllowPlayerDeath;allowDeath(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/resources/ResourceLocation;)Z"
        )
    )
    private static boolean brinIcShieldAndBounty(
        AllowPlayerDeath invoker,
        Player victim,
        Player killer,
        ResourceLocation deathReason,
        Operation<Boolean> original
    ) {
        if (AfkKickManager.isExecuting(victim)
            || Subversion.isPunishing(victim)
            || Priest.isSacrificing(victim)
            || Copycat.isSacrificing(victim)
            || PlayerCommands.isKillme(victim)) return true;
        if (victim.level().isClientSide || CowboyDuel.isActive()) {
            return original.call(invoker, victim, killer, deathReason);
        }

        GameWorldComponent game = GameWorldComponent.KEY.get(victim.level());
        boolean selfDestruct = PuppeteerControlComponent.isSelfDestructKill(killer, deathReason);
        int armor = NoelleAccess.bartenderArmor(victim);
        boolean pierce = armor > 0 && (selfDestruct
            || brinPiercesShield(deathReason)
            || brinPiercesConductorArmor(game, victim, deathReason));
        if (pierce) NoelleAccess.setBartenderArmor(victim, 0);
        ShieldPierce stripped = selfDestruct ? ShieldPierce.strip(victim) : null;

        if (killer != null && game.isRole(victim, WatheRoles.KILLER)) {
            Role killerRole = game.getRole(killer);
            if (killerRole != null && !killerRole.canUseKiller()) {
                brinAddGold(killer, Tunable.KILL_KILLER_REWARD.intValue());
            }
        }

        boolean allowed = original.call(invoker, victim, killer, deathReason);
        if (stripped != null) {
            if (allowed) stripped.commit();
            else stripped.restore();
        }
        if (pierce && !allowed) {
            NoelleAccess.setBartenderArmor(victim, armor);
        } else if (armor > NoelleAccess.bartenderArmor(victim)) {
            if (!pierce && killer != null) brinAddGold(killer, Tunable.SHIELD_BREAK_REWARD.intValue());
            RoundRecapComponent.onShieldBroken(victim, killer, deathReason);
        }
        if (allowed && GhostAttendantComponent.tryBlockFatalDamage(game, victim, deathReason)) {
            return false;
        }
        if (allowed && LiangziComponent.tryImmuneFatalDamage(game, victim, killer, deathReason)) {
            return false;
        }
        return allowed;
    }

    @Unique
    private static boolean brinPiercesShield(ResourceLocation deathReason) {
        return GameConstants.DeathReasons.BAT.equals(deathReason) || IGNITED.equals(deathReason);
    }

    @Unique
    private static boolean brinPiercesConductorArmor(GameWorldComponent game, Player victim, ResourceLocation deathReason) {
        return GameConstants.DeathReasons.GUN.equals(deathReason)
            && NoelleAccess.isRole(game, victim, NoelleAccess.CONDUCTOR_ID);
    }

    @Unique
    private static void brinAddGold(Player player, int amount) {
        PlayerShopComponent shop = PlayerShopComponent.KEY.get(player);
        if (shop == null) return;
        shop.addToBalance(amount);
        shop.sync();
    }
}
