package cn.erindax.brinswathe.client.role;

import cn.erindax.brinswathe.client.BrinsWatheClient;
import cn.erindax.brinswathe.component.MuzzlerAbilityComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

@Environment(EnvType.CLIENT)
public final class MuzzlerSilenceClient {
    public static final PlayerSkin BLACK_SKIN = new PlayerSkin(
        ResourceLocation.fromNamespaceAndPath("brinswathe", "textures/entity/black_silhouette.png"),
        null,
        null,
        null,
        PlayerSkin.Model.WIDE,
        true
    );
    private static boolean wasDeafened;

    private MuzzlerSilenceClient() {
    }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(MuzzlerSilenceClient::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            if (!wasDeafened) return;
            wasDeafened = false;
            refreshMasterVolume(client);
        }));
    }

    public static boolean isBlackoutActive(@Nullable Level level) {
        Minecraft client = Minecraft.getInstance();
        return level != null
            && client.player != null
            && !GameFunctions.isPlayerSpectatingOrCreative(client.player)
            && !BrinsWatheClient.isCowboyDuelHidingIdentities()
            && MuzzlerAbilityComponent.isAnyActive(level);
    }

    public static boolean isLocalDeafened() {
        Minecraft client = Minecraft.getInstance();
        return client.player != null
            && !BrinsWatheClient.isCowboyDuelHidingIdentities()
            && MuzzlerAbilityComponent.isDeafened(client.player);
    }

    private static void tick(Minecraft client) {
        boolean deafened = isLocalDeafened();
        if (deafened == wasDeafened) return;
        wasDeafened = deafened;
        refreshMasterVolume(client);
    }

    private static void refreshMasterVolume(Minecraft client) {
        if (client.options == null || client.getSoundManager() == null) return;
        client.getSoundManager().updateSourceVolume(
            SoundSource.MASTER,
            client.options.getSoundSourceVolume(SoundSource.MASTER)
        );
    }
}
