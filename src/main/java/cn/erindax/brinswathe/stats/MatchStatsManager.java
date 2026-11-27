package cn.erindax.brinswathe.stats;

import cn.erindax.brinswathe.BrinsWathe;
import cn.erindax.brinswathe.ModRoles;
import cn.erindax.brinswathe.component.ModCustomWinnerComponent;
import cn.erindax.brinswathe.component.RoundRecapComponent;
import cn.erindax.brinswathe.network.StatsSnapshotS2CPacket;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.cca.GameRoundEndComponent;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.BsXinQin.kinswathe.KinsWatheRoles;
import org.BsXinQin.kinswathe.component.CustomWinnerComponent;
import org.agmas.harpymodloader.component.WorldModifierComponent;
import org.agmas.harpymodloader.modifiers.Modifier;
import org.jetbrains.annotations.Nullable;

public final class MatchStatsManager {
    public static final String TEAM_CIVILIAN = "civilian";
    public static final String TEAM_KILLER = "killer";
    public static final String TEAM_NEUTRAL = "neutral";

    private static final Path FILE_PATH =
        FabricLoader.getInstance().getConfigDir().resolve("brinswathe-match-stats.json");
    private static final Gson PRETTY_GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Gson COMPACT_GSON = new Gson();
    private static final int MAX_STORED_MATCHES = 50;
    private static final int MAX_SYNC_MATCHES = 25;

    private static StoreData store = new StoreData();
    private static boolean roundActive;
    private static long roundStartEpochMs;
    private static String activeGameModeId = "";
    private static final Map<UUID, ParticipantSnapshot> roundParticipants = new LinkedHashMap<>();
    private static final Map<UUID, Integer> roundKills = new LinkedHashMap<>();
    private static final Map<UUID, Integer> roundDeaths = new LinkedHashMap<>();
    private static final Map<UUID, Integer> roundTasks = new LinkedHashMap<>();

    private MatchStatsManager() {
    }

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            clearRoundRuntime();
            load();
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> clearRoundRuntime());
    }

    public static synchronized void onRoundStart(Level world, GameWorldComponent game) {
        if (world.isClientSide) return;
        clearRoundRuntime();
        roundActive = true;
        roundStartEpochMs = System.currentTimeMillis();
        activeGameModeId = game.getGameMode() == null || game.getGameMode().identifier == null
            ? ""
            : game.getGameMode().identifier.toString();
        WorldModifierComponent modifiers = WorldModifierComponent.KEY.get(world);
        for (Player player : world.players()) {
            Role role = game.getRole(player);
            if (role == null) continue;
            rememberParticipant(player.getUUID(), player.getGameProfile().getName(), role, modifiers);
        }
    }

    public static synchronized void onPlayerKilled(
        Player victim,
        @Nullable Player killer,
        @Nullable ResourceLocation reason
    ) {
        if (!roundActive || victim.level().isClientSide) return;
        if (GameFunctions.isPlayerAliveAndSurvival(victim)) return;
        GameWorldComponent game = GameWorldComponent.KEY.get(victim.level());
        WorldModifierComponent modifiers = WorldModifierComponent.KEY.get(victim.level());
        if (game != null) {
            rememberParticipant(victim.getUUID(), victim.getGameProfile().getName(), game.getRole(victim), modifiers);
            if (killer != null) {
                rememberParticipant(killer.getUUID(), killer.getGameProfile().getName(), game.getRole(killer), modifiers);
            }
        }
        roundDeaths.merge(victim.getUUID(), 1, Integer::sum);
        if (killer != null && !killer.equals(victim)) {
            roundKills.merge(killer.getUUID(), 1, Integer::sum);
        }
    }

    public static synchronized void onTaskCompleted(Player player) {
        if (!roundActive || player.level().isClientSide) return;
        GameWorldComponent game = GameWorldComponent.KEY.get(player.level());
        if (game == null || !game.isRunning()) return;
        roundTasks.merge(player.getUUID(), 1, Integer::sum);
    }

    public static synchronized void onRoundEnd(
        Level level,
        GameRoundEndComponent roundEnd,
        List<ServerPlayer> onlinePlayers,
        GameFunctions.WinStatus winStatus
    ) {
        if (!roundActive) return;
        roundActive = false;
        GameWorldComponent game = GameWorldComponent.KEY.get(level);
        if (game == null) {
            clearRoundRuntime();
            return;
        }
        WorldModifierComponent modifiers = WorldModifierComponent.KEY.get(level);
        for (ServerPlayer player : onlinePlayers) {
            Role role = game.getRole(player);
            if (role != null) {
                rememberParticipant(player.getUUID(), player.getGameProfile().getName(), role, modifiers);
            }
        }

        long now = System.currentTimeMillis();
        int durationSeconds = roundStartEpochMs > 0L
            ? (int) Math.max(0L, (now - roundStartEpochMs) / 1000L)
            : 0;
        String modeId = !activeGameModeId.isEmpty()
            ? activeGameModeId
            : (game.getGameMode() == null || game.getGameMode().identifier == null
                ? ""
                : game.getGameMode().identifier.toString());
        String outcome = resolveOutcome(level, winStatus);

        Map<UUID, Boolean> deadByUuid = new LinkedHashMap<>();
        for (GameRoundEndComponent.RoundEndData row : roundEnd.getPlayers()) {
            UUID id = row.player().getId();
            deadByUuid.put(id, row.wasDead());
            Role role = game.getRole(id);
            rememberParticipant(id, row.player().getName(), role, modifiers);
        }

        List<MatchPlayerEntry> playerEntries = new ArrayList<>();
        for (Map.Entry<UUID, ParticipantSnapshot> item : roundParticipants.entrySet()) {
            UUID id = item.getKey();
            ParticipantSnapshot snap = item.getValue();
            if (snap.roleId == null || snap.roleId.isEmpty()) continue;

            boolean won = roundEnd.didWin(id);
            boolean wasDead = deadByUuid.getOrDefault(id, roundDeaths.getOrDefault(id, 0) > 0);
            boolean survived = !wasDead;
            int kills = roundKills.getOrDefault(id, 0);
            int deaths = roundDeaths.getOrDefault(id, wasDead ? 1 : 0);
            int tasks = roundTasks.getOrDefault(id, 0);

            MatchPlayerEntry entry = new MatchPlayerEntry();
            entry.uuid = id.toString();
            entry.name = snap.name;
            entry.roleId = snap.roleId;
            entry.team = snap.team;
            entry.modifiers = new ArrayList<>(snap.modifiers);
            entry.won = won;
            entry.survived = survived;
            entry.kills = kills;
            entry.tasks = tasks;
            playerEntries.add(entry);

            PlayerStats stats = store.players.computeIfAbsent(id.toString(), k -> new PlayerStats());
            stats.name = snap.name;
            stats.games++;
            if (won) stats.wins++;
            if (TEAM_KILLER.equals(snap.team)) {
                stats.killerGames++;
                if (won) stats.killerWins++;
            } else if (TEAM_CIVILIAN.equals(snap.team)) {
                stats.civilianGames++;
                if (won) stats.civilianWins++;
            } else {
                stats.neutralGames++;
                if (won) stats.neutralWins++;
            }
            stats.kills += kills;
            stats.deaths += deaths;
            stats.tasks += tasks;
            if (survived) stats.survivedRounds++;
            RoleStat roleStat = stats.roles.computeIfAbsent(snap.roleId, k -> new RoleStat());
            roleStat.games++;
            if (won) roleStat.wins++;
        }

        if (!playerEntries.isEmpty()) {
            MatchRecord record = new MatchRecord();
            record.timestampMs = now;
            record.durationSeconds = durationSeconds;
            record.gameModeId = modeId;
            record.outcome = outcome;
            record.players = playerEntries;
            record.events = collectRecapEvents(level);

            store.history.addFirst(record);
            while (store.history.size() > MAX_STORED_MATCHES) {
                store.history.removeLast();
            }
            save();
        }
        clearRoundRuntime();
    }

    public static synchronized void sendSnapshot(ServerPlayer viewer) {
        if (!ServerPlayNetworking.canSend(viewer, StatsSnapshotS2CPacket.TYPE)) return;
        ClientPayload payload = new ClientPayload();
        payload.viewerUuid = viewer.getUUID().toString();
        PlayerStats existing = store.players.get(payload.viewerUuid);
        payload.stats = existing != null ? existing : emptyStats(viewer.getGameProfile().getName());
        int count = Math.min(MAX_SYNC_MATCHES, store.history.size());
        payload.history = new ArrayList<>(store.history.subList(0, count));
        ServerPlayNetworking.send(viewer, new StatsSnapshotS2CPacket(COMPACT_GSON.toJson(payload)));
    }

    private static PlayerStats emptyStats(String name) {
        PlayerStats stats = new PlayerStats();
        stats.name = name;
        return stats;
    }

    private static List<MatchEventEntry> collectRecapEvents(Level level) {
        List<MatchEventEntry> list = new ArrayList<>();
        RoundRecapComponent recap = RoundRecapComponent.KEY.get(level);
        if (recap == null) return list;
        for (RoundRecapComponent.Event ev : recap.events()) {
            MatchEventEntry item = new MatchEventEntry();
            item.type = ev.type();
            item.actor = ev.actor();
            item.actorRoleId = ev.actorRoleId();
            item.target = ev.target();
            item.targetRoleId = ev.targetRoleId();
            item.reason = ev.reason();
            list.add(item);
        }
        return list;
    }

    private static String resolveOutcome(Level level, GameFunctions.WinStatus winStatus) {
        ModCustomWinnerComponent brinCustom = ModCustomWinnerComponent.KEY.get(level);
        if (brinCustom != null && brinCustom.hasCustomWinner() && brinCustom.getWinningTextId() != null) {
            return "brin:" + brinCustom.getWinningTextId();
        }
        CustomWinnerComponent kinsCustom = CustomWinnerComponent.KEY.getNullable(level);
        if (kinsCustom != null && kinsCustom.hasCustomWinner() && kinsCustom.getWinningTextId() != null) {
            return "kins:" + kinsCustom.getWinningTextId();
        }
        return winStatus == null ? "NONE" : winStatus.name();
    }

    private static void rememberParticipant(
        UUID id,
        String name,
        @Nullable Role role,
        @Nullable WorldModifierComponent modifiers
    ) {
        ParticipantSnapshot current = roundParticipants.computeIfAbsent(id, k -> new ParticipantSnapshot());
        if (name != null && !name.isEmpty()) current.name = name;
        if (role != null) {
            current.roleId = role.identifier().toString();
            current.team = classifyTeam(role);
        }
        if (modifiers != null) {
            List<Modifier> held = modifiers.getModifiers().get(id);
            if (held != null && !held.isEmpty()) {
                List<String> ids = new ArrayList<>(held.size());
                for (Modifier mod : held) {
                    if (mod != null && mod.identifier() != null) {
                        ids.add(mod.identifier().toString());
                    }
                }
                if (!ids.isEmpty()) current.modifiers = ids;
            }
        }
    }

    public static String classifyTeam(@Nullable Role role) {
        if (role == null) return TEAM_CIVILIAN;
        if (role.canUseKiller()) return TEAM_KILLER;
        if (ModRoles.SPY.equals(role)
            || ModRoles.GAMBLER.equals(role)
            || ModRoles.SUBVERTER.equals(role)
            || ModRoles.NIGHTMARE.equals(role)
            || ModRoles.PENITENT.equals(role)
            || KinsWatheRoles.NEUTRAL_ROLES.contains(role)
            || KinsWatheRoles.KILLER_NEUTRAL_ROLES.contains(role)
            || !role.isInnocent()) {
            return TEAM_NEUTRAL;
        }
        return TEAM_CIVILIAN;
    }

    private static void clearRoundRuntime() {
        roundActive = false;
        roundStartEpochMs = 0L;
        activeGameModeId = "";
        roundParticipants.clear();
        roundKills.clear();
        roundDeaths.clear();
        roundTasks.clear();
    }

    private static synchronized void load() {
        if (!Files.exists(FILE_PATH)) {
            store = new StoreData();
            return;
        }
        try (Reader reader = Files.newBufferedReader(FILE_PATH, StandardCharsets.UTF_8)) {
            StoreData loaded = PRETTY_GSON.fromJson(reader, StoreData.class);
            store = loaded != null ? loaded.sanitized() : new StoreData();
        } catch (Exception e) {
            BrinsWathe.LOGGER.warn("Failed to read match stats file: {}", e.getMessage());
            store = new StoreData();
        }
    }

    private static synchronized void save() {
        try {
            Files.createDirectories(FILE_PATH.getParent());
            Path temp = FILE_PATH.resolveSibling(FILE_PATH.getFileName() + ".tmp");
            try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                PRETTY_GSON.toJson(store, writer);
            }
            Files.move(temp, FILE_PATH, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            BrinsWathe.LOGGER.warn("Failed to save match stats file: {}", e.getMessage());
        }
    }

    private static final class ParticipantSnapshot {
        String name = "";
        String roleId = "";
        String team = TEAM_CIVILIAN;
        List<String> modifiers = new ArrayList<>();
    }

    public static final class StoreData {
        public Map<String, PlayerStats> players = new LinkedHashMap<>();
        public List<MatchRecord> history = new ArrayList<>();

        StoreData sanitized() {
            if (this.players == null) this.players = new LinkedHashMap<>();
            if (this.history == null) this.history = new ArrayList<>();
            for (PlayerStats ps : this.players.values()) {
                if (ps != null && ps.roles == null) ps.roles = new LinkedHashMap<>();
            }
            return this;
        }
    }

    public static final class ClientPayload {
        public String viewerUuid = "";
        public PlayerStats stats = new PlayerStats();
        public List<MatchRecord> history = new ArrayList<>();
    }

    public static final class PlayerStats {
        public String name = "";
        public int games;
        public int wins;
        public int civilianGames;
        public int civilianWins;
        public int killerGames;
        public int killerWins;
        public int neutralGames;
        public int neutralWins;
        public int kills;
        public int deaths;
        public int tasks;
        public int survivedRounds;
        public Map<String, RoleStat> roles = new LinkedHashMap<>();
    }

    public static final class RoleStat {
        public int games;
        public int wins;
    }

    public static final class MatchRecord {
        public long timestampMs;
        public int durationSeconds;
        public String gameModeId = "";
        public String outcome = "";
        public List<MatchPlayerEntry> players = new ArrayList<>();
        public List<MatchEventEntry> events = new ArrayList<>();
    }

    public static final class MatchPlayerEntry {
        public String uuid = "";
        public String name = "";
        public String roleId = "";
        public String team = TEAM_CIVILIAN;
        public List<String> modifiers = new ArrayList<>();
        public boolean won;
        public boolean survived;
        public int kills;
        public int tasks;
    }

    public static final class MatchEventEntry {
        public int type;
        public String actor = "";
        public String actorRoleId = "";
        public String target = "";
        public String targetRoleId = "";
        public String reason = "";
    }
}
