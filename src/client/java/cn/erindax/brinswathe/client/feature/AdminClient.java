package cn.erindax.brinswathe.client.feature;

import cn.erindax.brinswathe.admin.AdminPanel;
import cn.erindax.brinswathe.admin.AdminSnapshot;
import cn.erindax.brinswathe.client.gui.AdminListScreen;
import cn.erindax.brinswathe.client.gui.AdminScreen;
import cn.erindax.brinswathe.client.gui.PersonalSettingsScreen;
import cn.erindax.brinswathe.network.AdminActionC2SPacket;
import cn.erindax.brinswathe.network.AdminSaveC2SPacket;
import cn.erindax.brinswathe.network.AdminSnapshotS2CPacket;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

@Environment(EnvType.CLIENT)
public final class AdminClient {
    private static final int CHUNK_BYTES = 24000;

    private AdminClient() {
    }

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(AdminSnapshotS2CPacket.TYPE, (payload, context) ->
            receive(context.client(), payload));
    }

    public static JsonArray op(String... parts) {
        JsonArray op = new JsonArray();
        for (String part : parts) op.add(part);
        return op;
    }

    public static void save(List<JsonArray> ops) {
        save(ops, false);
    }

    public static void run(JsonArray op) {
        save(List.of(op), true);
    }

    private static void save(List<JsonArray> ops, boolean quiet) {
        if (ops.isEmpty() || !ClientPlayNetworking.canSend(AdminSaveC2SPacket.TYPE)) return;
        JsonArray chunk = new JsonArray();
        int bytes = 0;
        for (JsonArray op : ops) {
            int size = op.toString().getBytes(StandardCharsets.UTF_8).length + 1;
            if (chunk.size() > 0 && bytes + size > CHUNK_BYTES) {
                send(chunk, false, quiet);
                chunk = new JsonArray();
                bytes = 0;
            }
            chunk.add(op);
            bytes += size;
        }
        send(chunk, true, quiet);
    }

    public static void action(String action) {
        if (ClientPlayNetworking.canSend(AdminActionC2SPacket.TYPE)) {
            ClientPlayNetworking.send(new AdminActionC2SPacket(action));
        }
    }

    public static boolean canOpen(Minecraft client) {
        return client.player != null
            && client.player.hasPermissions(AdminPanel.PERMISSION)
            && ClientPlayNetworking.canSend(AdminActionC2SPacket.TYPE);
    }

    public static void open() {
        action(AdminPanel.ACTION_OPEN);
    }

    private static void send(JsonArray ops, boolean done, boolean quiet) {
        JsonObject root = new JsonObject();
        root.add("ops", ops);
        root.addProperty("done", done);
        root.addProperty("quiet", quiet);
        ClientPlayNetworking.send(new AdminSaveC2SPacket(root.toString()));
    }

    private static void receive(Minecraft client, AdminSnapshotS2CPacket payload) {
        AdminSnapshot snapshot;
        try {
            snapshot = AdminSnapshot.fromJson(payload.json());
        } catch (RuntimeException exception) {
            return;
        }
        if (client.screen instanceof AdminScreen hub) {
            hub.update(snapshot);
        } else if (client.screen instanceof AdminListScreen page) {
            page.hub().update(snapshot);
            page.onSnapshot(snapshot);
        } else if (payload.open()) {
            Screen parent = client.screen instanceof PersonalSettingsScreen ? client.screen : null;
            client.setScreen(new AdminScreen(snapshot, parent));
        }
    }
}
