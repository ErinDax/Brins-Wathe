package cn.erindax.brinswathe.role;

import cn.erindax.brinswathe.config.Tunable;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

public final class BoneharvesterCorpseManager {
    public static final Map<UUID, Integer> delayedCorpseAppearances = new ConcurrentHashMap<>();

    public static void processDelayedCorpses(MinecraftServer server) {
        if (delayedCorpseAppearances.isEmpty()) return;
        boolean gameActive = false;
        for (var level : server.getAllLevels()) {
            if (GameWorldComponent.KEY.get(level).getGameStatus() == GameWorldComponent.GameStatus.ACTIVE) {
                gameActive = true;
                break;
            }
        }
        if (!gameActive) {
            for (var level : server.getAllLevels()) {
                for (var entity : level.getAllEntities()) {
                    if (entity instanceof PlayerBodyEntity body) body.setInvisible(false);
                }
            }
            delayedCorpseAppearances.clear();
            return;
        }
        List<UUID> toRemove = new ArrayList<>();
        for (var entry : delayedCorpseAppearances.entrySet()) {
            UUID playerUuid = entry.getKey();
            int remaining = entry.getValue() - 1;
            boolean found = false;
            for (var level : server.getAllLevels()) {
                for (var e : level.getAllEntities()) {
                    if (e instanceof PlayerBodyEntity body && playerUuid.equals(body.getPlayerUuid())) {
                        if (remaining > 0) {
                            body.setInvisible(true);
                            entry.setValue(remaining);
                        } else {
                            body.setInvisible(false);
                            toRemove.add(playerUuid);
                        }
                        found = true;
                        break;
                    }
                }
                if (found) break;
            }
            if (!found) {
                if (remaining > 0) entry.setValue(remaining);
                else toRemove.add(playerUuid);
            }
        }
        for (UUID uuid : toRemove) {
            delayedCorpseAppearances.remove(uuid);
        }
    }

    public static void markCorpseDelayed(Player victim) {
        int delayTicks = Tunable.BONEHARVESTER_CORPSE_DELAY_SECONDS.ticks();
        if (delayTicks <= 0) return;
        UUID playerUuid = victim.getUUID();
        delayedCorpseAppearances.put(playerUuid, delayTicks);

        if (!(victim.level() instanceof ServerLevel serverLevel)) return;
        for (var entity : serverLevel.getAllEntities()) {
            if (entity instanceof PlayerBodyEntity body && playerUuid.equals(body.getPlayerUuid())) {
                body.setInvisible(true);
                return;
            }
        }
    }

    private BoneharvesterCorpseManager() {
    }
}
