package cn.erindax.brinswathe.mode;

import cn.erindax.brinswathe.registry.ModRoles;
import cn.erindax.brinswathe.component.ModCustomWinnerComponent;
import cn.erindax.brinswathe.component.NightmareComponent;
import cn.erindax.brinswathe.component.PenitentComponent;
import dev.doctor4t.wathe.cca.GameRoundEndComponent;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.client.gui.RoleAnnouncementTexts;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.index.WatheItems;
import dev.doctor4t.wathe.util.ShopEntry;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;

public final class RoundWinners {
    private RoundWinners() {
    }

    public static void tickRunningGame(MinecraftServer server, GameWorldComponent gameWorld) {
        beginNightmareHourIfDue(server, gameWorld);
        checkNightmareWin(server, gameWorld);
        if (gameWorld.getGameStatus() != GameWorldComponent.GameStatus.ACTIVE) return;
        checkBerserkerWin(server, gameWorld);
        if (gameWorld.getGameStatus() != GameWorldComponent.GameStatus.ACTIVE) return;
        checkPenitentWin(server, gameWorld);
    }

    @Nullable
    private static ServerPlayer livingNightmare(MinecraftServer server, GameWorldComponent gameWorld) {
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            if (GameWorldComponent.KEY.get(sp.level()) != gameWorld) continue;
            if (gameWorld.isRole(sp, ModRoles.NIGHTMARE)
                && GameFunctions.isPlayerAliveAndSurvival(sp)
                && NightmareComponent.KEY.get(sp) != null) {
                return sp;
            }
        }
        return null;
    }

    public static boolean killerTeamWipedOut(MinecraftServer server, GameWorldComponent gameWorld) {
        List<UUID> killers = gameWorld.getAllKillerTeamPlayers();
        if (killers.isEmpty()) return false;
        for (UUID killerId : killers) {
            ServerPlayer killer = server.getPlayerList().getPlayer(killerId);
            if (killer != null && !GameFunctions.isPlayerEliminated(killer)) return false;
        }
        return true;
    }

    public static boolean beginNightmareHourIfDue(MinecraftServer server, GameWorldComponent gameWorld) {
        if (gameWorld.getGameStatus() != GameWorldComponent.GameStatus.ACTIVE) return false;
        ServerPlayer nightmare = livingNightmare(server, gameWorld);
        if (nightmare == null) return false;
        NightmareComponent component = NightmareComponent.KEY.get(nightmare);
        if (component.isNightmareHour()) return true;
        if (!killerTeamWipedOut(server, gameWorld)) return false;
        component.beginNightmareHour();
        ShopEntry.insertStackInFreeSlot(nightmare, WatheItems.KNIFE.getDefaultInstance());
        nightmare.displayClientMessage(
            Component.translatable("message.brinswathe.nightmare.hour").withColor(ModRoles.NIGHTMARE.color()),
            false
        );
        nightmare.displayClientMessage(
            Component.translatable("message.brinswathe.nightmare.hour.overlay").withColor(ModRoles.NIGHTMARE.color()),
            true
        );
        nightmare.playNotifySound(SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.6F, 0.7F);
        return true;
    }

    public static boolean claimNightmareHourWin(MinecraftServer server, GameWorldComponent gameWorld) {
        ServerPlayer nightmare = livingNightmare(server, gameWorld);
        if (nightmare == null) return false;
        NightmareComponent component = NightmareComponent.KEY.get(nightmare);
        if (!component.isNightmareHour()) return false;
        endWithCustomWinner(nightmare, "nightmare", ModRoles.NIGHTMARE.color());
        return true;
    }

    public static void checkNightmareWin(MinecraftServer server, GameWorldComponent gameWorld) {
        if (gameWorld.getGameStatus() != GameWorldComponent.GameStatus.ACTIVE) return;
        ServerPlayer nightmarePlayer = livingNightmare(server, gameWorld);
        if (nightmarePlayer == null) return;
        NightmareComponent nightmareComp = NightmareComponent.KEY.get(nightmarePlayer);
        Set<UUID> alivePlayers = new HashSet<>();
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            if (GameFunctions.isPlayerAliveAndSurvival(sp) && !sp.equals(nightmarePlayer)) {
                alivePlayers.add(sp.getUUID());
            }
        }
        if (alivePlayers.isEmpty()) {
            if (nightmareComp.isNightmareHour()) {
                endWithCustomWinner(nightmarePlayer, "nightmare", ModRoles.NIGHTMARE.color());
            }
            return;
        }
        if (nightmareComp.markedPlayers.containsAll(alivePlayers)) {
            endWithCustomWinner(nightmarePlayer, "nightmare", ModRoles.NIGHTMARE.color());
        }
    }

    public static boolean checkBerserkerWin(MinecraftServer server, GameWorldComponent gameWorld) {
        ServerPlayer berserkerPlayer = null;
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            if (GameWorldComponent.KEY.get(sp.level()) == gameWorld
                && gameWorld.isRole(sp, ModRoles.BERSERKER)
                && GameFunctions.isPlayerAliveAndSurvival(sp)) {
                berserkerPlayer = sp;
                break;
            }
        }
        if (berserkerPlayer == null) return false;
        int aliveCount = 0;
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            if (GameWorldComponent.KEY.get(sp.level()) == gameWorld
                && GameFunctions.isPlayerAliveAndSurvival(sp)) {
                aliveCount++;
            }
        }
        if (aliveCount == 1) {
            endWithCustomWinner(berserkerPlayer, "berserker", ModRoles.BERSERKER.color());
        }
        return true;
    }

    public static boolean checkPenitentWin(MinecraftServer server, GameWorldComponent gameWorld) {
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            if (!gameWorld.isRole(sp, ModRoles.PENITENT)) continue;
            PenitentComponent comp = PenitentComponent.KEY.get(sp);
            if (comp != null && comp.hasCompletedTargets()) {
                endWithCustomWinner(sp, "penitent", ModRoles.PENITENT.color());
                return true;
            }
        }
        return false;
    }

    public static void endWithCustomWinner(ServerPlayer winner, String winningTextId, int color) {
        ModCustomWinnerComponent winnerComponent = ModCustomWinnerComponent.KEY.get(winner.level());
        winnerComponent.setWinningTextId(winningTextId);
        winnerComponent.setWinners(List.of(winner.getUUID()));
        winnerComponent.setColor(color);
        winnerComponent.sync();
        GameRoundEndComponent roundEndComponent = GameRoundEndComponent.KEY.get(winner.level());
        roundEndComponent.setRoundEndData(
            winner.serverLevel().players(),
            GameFunctions.WinStatus.KILLERS
        );
        List<GameRoundEndComponent.RoundEndData> playerRows = roundEndComponent.getPlayers();
        for (int index = 0; index < playerRows.size(); index++) {
            GameRoundEndComponent.RoundEndData row = playerRows.get(index);
            boolean wasDead = "nightmare".equals(winningTextId)
                ? !row.player().getId().equals(winner.getUUID())
                : row.wasDead();
            RoleAnnouncementTexts.RoleAnnouncementText category =
                row.player().getId().equals(winner.getUUID())
                    ? RoleAnnouncementTexts.VIGILANTE
                    : RoleAnnouncementTexts.CIVILIAN;
            playerRows.set(index, new GameRoundEndComponent.RoundEndData(
                row.player(),
                category,
                wasDead
            ));
        }
        roundEndComponent.sync();
        GameFunctions.stopGame(winner.serverLevel());
    }
}
