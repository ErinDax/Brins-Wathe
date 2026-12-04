package cn.erindax.brinswathe.mixin.role;

import cn.erindax.brinswathe.compat.NoelleAccess;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.WatheRoles;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = GameFunctions.class, priority = 1900)
public abstract class InitiateKeepMixin {
    @WrapMethod(method = "killPlayer(Lnet/minecraft/world/entity/player/Player;ZLnet/minecraft/world/entity/player/Player;Lnet/minecraft/resources/ResourceLocation;)V")
    private static void brinKeepSurvivingInitiate(
        Player victim,
        boolean spawnBody,
        Player killer,
        ResourceLocation deathReason,
        Operation<Void> original
    ) {
        List<ServerPlayer> kept = brinHideSurvivingInitiates(victim, killer);
        if (kept.isEmpty()) {
            original.call(victim, spawnBody, killer, deathReason);
            return;
        }
        GameWorldComponent game = GameWorldComponent.KEY.get(victim.level());
        Role initiate = NoelleAccess.findRole(NoelleAccess.INITIATE_ID);
        try {
            original.call(victim, spawnBody, killer, deathReason);
        } finally {
            Map<UUID, Role> roles = game.getRoles();
            for (ServerPlayer player : kept) roles.put(player.getUUID(), initiate);
            game.sync();
        }
        for (ServerPlayer player : kept) {
            if (!GameFunctions.isPlayerAliveAndSurvival(player)) continue;
            if (NoelleAccess.initiateCount(game, player) > 1) continue;
            player.displayClientMessage(Component.translatable("message.brinswathe.initiate.choose_role"), false);
        }
    }

    @Unique
    private static List<ServerPlayer> brinHideSurvivingInitiates(Player victim, Player killer) {
        if (killer == null || !(victim instanceof ServerPlayer serverVictim)) return List.of();
        GameWorldComponent game = GameWorldComponent.KEY.get(victim.level());
        if (!game.isRunning()) return List.of();
        Role initiate = NoelleAccess.findRole(NoelleAccess.INITIATE_ID);
        if (initiate == null) return List.of();
        boolean victimInitiate = game.isRole(victim, initiate);
        boolean killerInitiate = game.isRole(killer, initiate);
        if (victimInitiate == killerInitiate) return List.of();
        Player involved = victimInitiate ? victim : killer;
        List<ServerPlayer> kept = new ArrayList<>();
        for (ServerPlayer player : serverVictim.server.getPlayerList().getPlayers()) {
            if (player == involved || player.level() != victim.level()) continue;
            if (!GameFunctions.isPlayerAliveAndSurvival(player) || !game.isRole(player, initiate)) continue;
            kept.add(player);
        }
        Map<UUID, Role> roles = game.getRoles();
        for (ServerPlayer player : kept) roles.put(player.getUUID(), WatheRoles.CIVILIAN);
        return kept;
    }
}
