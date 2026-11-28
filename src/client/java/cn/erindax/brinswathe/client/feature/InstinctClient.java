package cn.erindax.brinswathe.client.feature;


import cn.erindax.brinswathe.client.mode.SecretMurderClient;
import cn.erindax.brinswathe.compat.NoelleAccess;
import cn.erindax.brinswathe.component.NightmareComponent;
import cn.erindax.brinswathe.network.InstinctSnapshotS2CPacket;
import cn.erindax.brinswathe.registry.ModModifiers;
import cn.erindax.brinswathe.registry.ModRoles;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.client.WatheClient;
import dev.doctor4t.wathe.game.GameConstants;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class InstinctClient {
    private static final double BOX_HALF = 0.32;
    private static final double BOX_HEIGHT = 1.9;
    private static final double VISIBILITY_RANGE_SQUARED = 4194304.0;
    private static List<InstinctSnapshotS2CPacket.Entry> snapshots = List.of();
    @Nullable
    private static Boolean keyDownOverride;
    private static boolean probingRoleInstinct;

    private InstinctClient() {
    }

    public static void init() {
        WorldRenderEvents.LAST.register(InstinctClient::render);
    }

    public static void apply(List<InstinctSnapshotS2CPacket.Entry> entries) {
        snapshots = entries == null ? List.of() : List.copyOf(entries);
    }

    public static void clear() {
        snapshots = List.of();
    }

    public static List<InstinctSnapshotS2CPacket.Entry> snapshots() {
        return snapshots;
    }

    @Nullable
    public static Boolean instinctKeyOverride() {
        return keyDownOverride;
    }

    public static boolean isProbingRoleInstinct() {
        return probingRoleInstinct;
    }

    public static boolean hasRoleInstinct(@Nullable LocalPlayer player, @Nullable GameWorldComponent game) {
        if (player == null || game == null || !game.isRunning() || WatheClient.instinctKeybind == null) {
            return false;
        }
        if (!WatheClient.isPlayerAliveAndInSurvival()) {
            return false;
        }
        boolean whenDown;
        boolean whenUp;
        probingRoleInstinct = true;
        try {
            keyDownOverride = Boolean.TRUE;
            whenDown = WatheClient.isInstinctEnabled();
            keyDownOverride = Boolean.FALSE;
            whenUp = WatheClient.isInstinctEnabled();
        } finally {
            keyDownOverride = null;
            probingRoleInstinct = false;
        }
        if (whenDown && !whenUp) {
            return true;
        }
        Role role = game.getRole(player);
        if (role != null
            && "noellesroles".equals(role.identifier().getNamespace())
            && "bartender".equals(role.identifier().getPath())) {
            return false;
        }
        return game.canUseKillerFeatures(player)
            || ModModifiers.hasModifier(player, ModModifiers.MICEYES)
            || ModModifiers.hasModifier(player, ModModifiers.EAGLE_EYE)
            || NoelleAccess.isRole(game, player, NoelleAccess.JESTER_ID)
            || game.isRole(player, ModRoles.PENITENT)
            || NightmareComponent.isNightmareHour(game, player)
            || (role != null
                && "stupid_express".equals(role.identifier().getNamespace())
                && "thief".equals(role.identifier().getPath()));
    }

    public static InstinctSnapshotS2CPacket.Entry lookedAt(
        Vec3 eye,
        Vec3 end,
        Player viewer
    ) {
        InstinctSnapshotS2CPacket.Entry best = null;
        double bestDist = Double.MAX_VALUE;
        for (InstinctSnapshotS2CPacket.Entry snapshot : snapshots) {
            if (shouldSkip(Minecraft.getInstance(), snapshot)) continue;
            if (highlightColor(snapshot) == -1) continue;
            AABB box = box(snapshot).inflate(0.15);
            Optional<Vec3> hit = box.clip(eye, end);
            if (hit.isEmpty()) continue;
            double dist = eye.distanceToSqr(hit.get());
            if (dist < bestDist) {
                bestDist = dist;
                best = snapshot;
            }
        }
        return best;
    }

    private static void render(WorldRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null || client.getCameraEntity() == null) return;
        if (!WatheClient.isInstinctEnabled()) return;
        var pose = context.matrixStack();
        MultiBufferSource consumers = context.consumers();
        if (pose == null || consumers == null) return;

        Vec3 camera = context.camera().getPosition();
        var buffer = consumers.getBuffer(RenderType.lines());
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        RenderSystem.disableDepthTest();
        for (InstinctSnapshotS2CPacket.Entry snapshot : snapshots) {
            if (shouldSkip(client, snapshot)) continue;
            int color = highlightColor(snapshot);
            if (color == -1) continue;
            float red = (color >> 16 & 0xFF) / 255.0F;
            float green = (color >> 8 & 0xFF) / 255.0F;
            float blue = (color & 0xFF) / 255.0F;
            AABB box = box(snapshot);
            LevelRenderer.renderLineBox(pose, buffer, box, red, green, blue, 1.0F);
        }
        pose.popPose();
        RenderSystem.enableDepthTest();
    }

    private static boolean shouldSkip(Minecraft client, InstinctSnapshotS2CPacket.Entry snapshot) {
        if (snapshot.spectatorOrCreative()) return true;
        if (snapshot.uuid().equals(client.player.getUUID())) return true;
        Entity camera = client.getCameraEntity();
        if (camera == null || camera.distanceToSqr(snapshot.position()) > VISIBILITY_RANGE_SQUARED) return true;
        ClientPacketListener connection = client.getConnection();
        PlayerInfo info = connection == null ? null : connection.getPlayerInfo(snapshot.uuid());
        if (info == null || info.getGameMode() == GameType.SPECTATOR) return true;
        Player loaded = client.level.getPlayerByUUID(snapshot.uuid());
        return loaded != null && loaded.isAlive();
    }

    private static AABB box(InstinctSnapshotS2CPacket.Entry snapshot) {
        return new AABB(
            snapshot.x() - BOX_HALF,
            snapshot.y(),
            snapshot.z() - BOX_HALF,
            snapshot.x() + BOX_HALF,
            snapshot.y() + BOX_HEIGHT,
            snapshot.z() + BOX_HALF
        );
    }

    private static int highlightColor(InstinctSnapshotS2CPacket.Entry snapshot) {
        if (SecretMurderClient.isLocalSecretKiller()) return SecretMurderClient.highlight(snapshot.uuid());
        if (snapshot.canUseKillerFeatures()) return Mth.hsvToRgb(0.0F, 1.0F, 0.6F);
        if (!snapshot.innocent()) return -1;
        if (snapshot.mood() < GameConstants.DEPRESSIVE_MOOD_THRESHOLD) return 0x171DC6;
        if (snapshot.mood() < GameConstants.MID_MOOD_THRESHOLD) return 0x1FAFAF;
        return 0x4EDD35;
    }
}
