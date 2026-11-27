package cn.erindax.brinswathe.client;

import cn.erindax.brinswathe.client.gui.MatchStatsScreen;
import cn.erindax.brinswathe.network.StatsRequestC2SPacket;
import cn.erindax.brinswathe.network.StatsSnapshotS2CPacket;
import cn.erindax.brinswathe.stats.MatchStatsManager.ClientPayload;
import com.google.gson.Gson;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

@Environment(EnvType.CLIENT)
public final class MatchStatsClient {
    private static final Gson GSON = new Gson();
    @Nullable
    private static Screen pendingParent;

    private MatchStatsClient() {
    }

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(StatsSnapshotS2CPacket.TYPE, (payload, context) ->
            context.client().execute(() -> handleSnapshot(context.client(), payload.json()))
        );
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
            client.execute(() -> pendingParent = null)
        );
    }

    public static void requestOpen(@Nullable Screen parent) {
        if (!ClientPlayNetworking.canSend(StatsRequestC2SPacket.TYPE)) return;
        pendingParent = parent;
        ClientPlayNetworking.send(new StatsRequestC2SPacket());
    }

    private static void handleSnapshot(Minecraft client, String json) {
        ClientPayload data;
        try {
            data = GSON.fromJson(json, ClientPayload.class);
        } catch (Exception ignored) {
            data = null;
        }
        if (data == null) data = new ClientPayload();
        Screen parent = pendingParent;
        pendingParent = null;
        if (client.screen instanceof MatchStatsScreen existing) {
            existing.applyPayload(data);
            return;
        }
        client.setScreen(new MatchStatsScreen(parent, data));
    }
}
