package cn.erindax.brinswathe.client.role;

import cn.erindax.brinswathe.network.TourGuideSpinS2CPacket;
import cn.erindax.brinswathe.registry.ModRoles;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

@Environment(EnvType.CLIENT)
public final class TourGuideClient {
    private static final float SPIN_DEGREES = 18.0F;
    private static int spinTicks;

    private TourGuideClient() {
    }

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(TourGuideSpinS2CPacket.TYPE, (payload, context) ->
            context.client().execute(() -> spinTicks = Math.max(0, payload.ticks())));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> spinTicks = 0));
        ClientTickEvents.END_CLIENT_TICK.register(TourGuideClient::tick);
    }

    public static boolean showsWhisper() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return false;
        GameWorldComponent game = GameWorldComponent.KEY.get(player.level());
        return !game.isRole(player, ModRoles.TOUR_GUIDE) && !game.getAllWithRole(ModRoles.TOUR_GUIDE).isEmpty();
    }

    private static void tick(Minecraft client) {
        if (spinTicks <= 0) return;
        LocalPlayer player = client.player;
        if (player == null
            || !GameFunctions.isPlayerAliveAndSurvival(player)
            || !GameWorldComponent.KEY.get(player.level()).isRunning()) {
            spinTicks = 0;
            return;
        }
        spinTicks--;
        player.setYRot(player.getYRot() + SPIN_DEGREES);
        if (player.onGround()) player.jumpFromGround();
    }
}
