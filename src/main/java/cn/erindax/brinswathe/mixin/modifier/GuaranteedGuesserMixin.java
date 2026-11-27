package cn.erindax.brinswathe.mixin.modifier;

import cn.erindax.brinswathe.mode.HarpyRoles;
import cn.erindax.brinswathe.modifier.IcModifiers;
import cn.erindax.brinswathe.registry.ModModifiers;
import cn.erindax.brinswathe.registry.ModRoles;
import cn.erindax.brinswathe.component.LiangziComponent;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.agmas.harpymodloader.Harpymodloader;
import org.agmas.harpymodloader.component.WorldModifierComponent;
import org.agmas.harpymodloader.config.HarpyModLoaderConfig;
import org.agmas.harpymodloader.events.ModifierAssigned;
import org.agmas.harpymodloader.modded_murder.ModdedMurderGameMode;
import org.agmas.harpymodloader.modifiers.Modifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModdedMurderGameMode.class)
public abstract class GuaranteedGuesserMixin {
    @Inject(
        method = "assignModifiers",
        at = @At(
            value = "INVOKE",
            target = "Ljava/util/HashMap;clear()V",
            ordinal = 0,
            shift = At.Shift.AFTER,
            remap = false
        )
    )
    private void brinAssignGuaranteedGuesser(
        int desiredRoleCount,
        ServerLevel world,
        GameWorldComponent gameWorld,
        List<ServerPlayer> players,
        CallbackInfo ci
    ) {
        Modifier guesser = IcModifiers.findRegistered(ModModifiers.GUESSER);
        if (guesser == null) return;
        if (HarpyModLoaderConfig.HANDLER.instance().disabledModifiers.contains(guesser.identifier().toString())) return;
        Integer maximum = Harpymodloader.MODIFIER_MAX.get(guesser.identifier());
        if (maximum != null && maximum <= 0) return;
        List<UUID> forcedGuessers = Harpymodloader.FORCED_MODDED_MODIFIER.get(guesser);
        if (forcedGuessers != null && !forcedGuessers.isEmpty()) return;

        Set<UUID> forcedPlayers = new HashSet<>();
        for (List<UUID> ids : Harpymodloader.FORCED_MODDED_MODIFIER.values()) {
            if (ids != null) forcedPlayers.addAll(ids);
        }
        List<ServerPlayer> candidates = new ArrayList<>();
        for (ServerPlayer player : players) {
            if (forcedPlayers.contains(player.getUUID())) continue;
            if (brinCanReceive(guesser, gameWorld, player)) candidates.add(player);
        }
        if (candidates.isEmpty()) return;

        ServerPlayer selected = candidates.get(world.getRandom().nextInt(candidates.size()));
        WorldModifierComponent.KEY.get(world).addModifier(selected.getUUID(), guesser);
        ModifierAssigned.EVENT.invoker().assignModifier(selected, guesser);
    }

    @Inject(method = "assignModifiers", at = @At("RETURN"), remap = false)
    private void brinAssignLiangziModifiers(
        int desiredRoleCount,
        ServerLevel world,
        GameWorldComponent gameWorld,
        List<ServerPlayer> players,
        CallbackInfo ci
    ) {
        for (ServerPlayer player : players) {
            if (gameWorld.isRole(player, ModRoles.LIANGZI)) {
                LiangziComponent.grantForcedModifiers(player);
            }
        }
    }

    @Inject(method = "lambda$assignModifiers$1", at = @At("HEAD"), cancellable = true)
    private static void brinSkipRandomGuesserAfterGuaranteed(
        int desiredRoleCount,
        List<ServerPlayer> players,
        GameWorldComponent gameWorld,
        int killerOnlyCount,
        WorldModifierComponent worldModifiers,
        Modifier modifier,
        CallbackInfo ci
    ) {
        if (!ModModifiers.GUESSER.equals(modifier.identifier())) return;
        if (!worldModifiers.getAllWithModifier(modifier).isEmpty()) ci.cancel();
    }

    @Unique
    private static boolean brinCanReceive(Modifier modifier, GameWorldComponent gameWorld, ServerPlayer player) {
        Role role = gameWorld.getRole(player);
        if (role == null) return false;
        if (modifier.canOnlyBeAppliedTo != null && !modifier.canOnlyBeAppliedTo.contains(role)) return false;
        if (modifier.cannotBeAppliedTo != null && modifier.cannotBeAppliedTo.contains(role)) return false;
        boolean killer = gameWorld.canUseKillerFeatures(player);
        if (modifier.killerOnly && !killer) return false;
        if (modifier.civilianOnly && killer) return false;
        return !HarpyRoles.isModifierBlacklisted(role, modifier);
    }
}
