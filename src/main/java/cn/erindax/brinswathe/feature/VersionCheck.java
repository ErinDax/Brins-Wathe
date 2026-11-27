package cn.erindax.brinswathe.feature;


import cn.erindax.brinswathe.BrinsWathe;
import cn.erindax.brinswathe.network.VersionPacket;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.network.ConfigurationTask;

import java.util.function.Consumer;

public final class VersionCheck {
    public static final String VERSION = FabricLoader.getInstance().getModContainer(BrinsWathe.MOD_ID)
        .orElseThrow().getMetadata().getVersion().getFriendlyString();
    private static final ConfigurationTask.Type TASK_TYPE = new ConfigurationTask.Type(BrinsWathe.MOD_ID + ":version_check");

    private VersionCheck() {
    }

    public static void init() {
        PayloadTypeRegistry.configurationS2C().register(VersionPacket.TYPE, VersionPacket.STREAM_CODEC);
        PayloadTypeRegistry.configurationC2S().register(VersionPacket.TYPE, VersionPacket.STREAM_CODEC);
        ServerConfigurationConnectionEvents.CONFIGURE.register((handler, server) -> {
            if (ServerConfigurationNetworking.canSend(handler, VersionPacket.TYPE)) {
                handler.addTask(new Task());
            } else {
                handler.disconnect(mismatch());
            }
        });
        ServerConfigurationNetworking.registerGlobalReceiver(VersionPacket.TYPE, (payload, context) -> {
            if (VERSION.equals(payload.version())) {
                context.server().execute(() -> context.networkHandler().completeTask(TASK_TYPE));
            } else {
                context.networkHandler().disconnect(mismatch());
            }
        });
    }

    private static Component mismatch() {
        return Component.translatableWithFallback("disconnect.brinswathe.version_mismatch",
            "Brin's Wathe 版本与服务端不一致\n请换成服务端的版本: %s", VERSION);
    }

    private record Task() implements ConfigurationTask {
        @Override
        public void start(Consumer<Packet<?>> sender) {
            sender.accept(ServerConfigurationNetworking.createS2CPacket(new VersionPacket(VERSION)));
        }

        @Override
        public Type type() {
            return TASK_TYPE;
        }
    }
}
