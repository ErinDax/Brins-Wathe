package cn.erindax.brinswathe.client.feature;

import cn.erindax.brinswathe.feature.VersionCheck;
import cn.erindax.brinswathe.network.VersionPacket;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;

public final class VersionCheckClient {
    private VersionCheckClient() {
    }

    public static void init() {
        ClientConfigurationNetworking.registerGlobalReceiver(VersionPacket.TYPE, (payload, context) ->
            context.responseSender().sendPacket(new VersionPacket(VersionCheck.VERSION)));
    }
}
