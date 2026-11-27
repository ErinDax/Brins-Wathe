package cn.erindax.brinswathe.client.role;

import cn.erindax.brinswathe.component.StalkerComponent;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

@Environment(EnvType.CLIENT)
public final class StalkerTrackerHud {
    @Nullable
    private static UUID watchingTargetId;
    @Nullable
    private static CameraType previousCameraType;

    private StalkerTrackerHud() {
    }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(StalkerTrackerHud::tickCamera);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
            client.execute(() -> stopWatching(client))
        );
        HudRenderCallback.EVENT.register(StalkerTrackerHud::render);
    }

    private static void tickCamera(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null || client.level == null) {
            stopWatching(client);
            return;
        }
        GameWorldComponent game = GameWorldComponent.KEY.get(client.level);
        StalkerComponent comp = StalkerComponent.KEY.get(player);
        if (game == null
            || game.getGameStatus() != GameWorldComponent.GameStatus.ACTIVE
            || !GameFunctions.isPlayerAliveAndSurvival(player)
            || comp == null
            || !comp.isWatching()
            || comp.targetId() == null) {
            stopWatching(client);
            return;
        }
        Player target = client.level.getPlayerByUUID(comp.targetId());
        if (target == null || target == player || !GameFunctions.isPlayerAliveAndSurvival(target)) {
            stopWatching(client);
            return;
        }

        if (watchingTargetId == null) {
            previousCameraType = client.options.getCameraType();
        }
        watchingTargetId = target.getUUID();
        client.options.setCameraType(CameraType.FIRST_PERSON);
        if (client.getCameraEntity() != target) {
            client.setCameraEntity(target);
        }

        player.setSprinting(false);
        player.setDeltaMovement(0.0D, player.getDeltaMovement().y, 0.0D);
        var input = player.input;
        if (input != null) {
            input.forwardImpulse = 0.0F;
            input.leftImpulse = 0.0F;
            input.up = false;
            input.down = false;
            input.left = false;
            input.right = false;
            input.jumping = false;
        }
    }

    private static void stopWatching(Minecraft client) {
        if (watchingTargetId == null) return;
        watchingTargetId = null;
        if (client.player != null && client.getCameraEntity() != client.player) {
            client.setCameraEntity(client.player);
        }
        if (previousCameraType != null && client.options != null) {
            client.options.setCameraType(previousCameraType);
            previousCameraType = null;
        }
    }

    private static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null || client.level == null || client.options.hideGui) return;
        GameWorldComponent game = GameWorldComponent.KEY.get(client.level);
        if (game == null || game.getGameStatus() != GameWorldComponent.GameStatus.ACTIVE) return;
        if (!GameFunctions.isPlayerAliveAndSurvival(player)) return;

        StalkerComponent comp = StalkerComponent.KEY.get(player);
        if (comp == null) return;

        if (comp.isBeingMonitored()) {
            Component warning = Component.translatable("tip.brinswathe.stalker.being_watched");
            graphics.drawCenteredString(
                client.font,
                warning,
                graphics.guiWidth() / 2,
                graphics.guiHeight() - 56,
                0xFFFF4444
            );
        }

        if (watchingTargetId != null && comp.isWatching()) {
            int w = graphics.guiWidth();
            int h = graphics.guiHeight();
            int c = 0xAA66FFAA;
            graphics.fill(10, 10, 26, 12, c);
            graphics.fill(10, 10, 12, 26, c);
            graphics.fill(w - 26, 10, w - 10, 12, c);
            graphics.fill(w - 12, 10, w - 10, 26, c);
            graphics.fill(10, h - 12, 26, h - 10, c);
            graphics.fill(10, h - 26, 12, h - 10, c);
            graphics.fill(w - 26, h - 12, w - 10, h - 10, c);
            graphics.fill(w - 12, h - 26, w - 10, h - 10, c);
        }
    }
}
