package cn.erindax.brinswathe.client.role;

import cn.erindax.brinswathe.client.feature.RpsHud;
import cn.erindax.brinswathe.client.gui.ArmsDealerTradeScreen;
import cn.erindax.brinswathe.network.ArmsDealerTradeS2CPacket;
import cn.erindax.brinswathe.registry.ModRoles;
import com.mojang.blaze3d.platform.InputConstants;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import java.util.List;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public final class ArmsDealerTradeClient {
    private static KeyMapping openBind;
    @Nullable
    private static UUID dealerId;
    private static String dealerName = "";
    private static List<ArmsDealerTradeS2CPacket.Offer> offers = List.of();
    private static int ticksLeft;
    private static int version;

    private ArmsDealerTradeClient() {
    }

    public static void init() {
        openBind = KeyBindingHelper.registerKeyBinding(new KeyMapping(
            "key.brinswathe.arms_dealer_trade",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Y,
            "key.categories.brinswathe"
        ));
        ClientPlayNetworking.registerGlobalReceiver(ArmsDealerTradeS2CPacket.TYPE, (payload, context) ->
            context.client().execute(() -> apply(payload)));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(ArmsDealerTradeClient::clear));
        ClientTickEvents.END_CLIENT_TICK.register(ArmsDealerTradeClient::tick);
        HudRenderCallback.EVENT.register(ArmsDealerTradeClient::render);
    }

    public static boolean isOpen() {
        Minecraft client = Minecraft.getInstance();
        if (dealerId == null || ticksLeft <= 0 || offers.isEmpty() || client.player == null) return false;
        return GameFunctions.isPlayerAliveAndSurvival(client.player)
            && GameWorldComponent.KEY.get(client.player.level()).canUseKillerFeatures(client.player);
    }

    @Nullable
    public static UUID dealerId() {
        return dealerId;
    }

    public static String dealerName() {
        return dealerName;
    }

    public static List<ArmsDealerTradeS2CPacket.Offer> offers() {
        return offers;
    }

    public static int secondsLeft() {
        return (ticksLeft + 19) / 20;
    }

    public static int version() {
        return version;
    }

    private static void apply(ArmsDealerTradeS2CPacket packet) {
        if (packet.isClosed()) {
            if (packet.dealerId().equals(dealerId)) clear();
            return;
        }
        if (!packet.dealerId().equals(dealerId) || !sameOffers(offers, packet.offers())) version++;
        dealerId = packet.dealerId();
        dealerName = packet.dealerName();
        offers = packet.offers();
        ticksLeft = packet.secondsLeft() * 20;
    }

    private static void clear() {
        dealerId = null;
        dealerName = "";
        offers = List.of();
        ticksLeft = 0;
        version++;
    }

    private static boolean sameOffers(
        List<ArmsDealerTradeS2CPacket.Offer> current,
        List<ArmsDealerTradeS2CPacket.Offer> next
    ) {
        if (current.size() != next.size()) return false;
        for (int index = 0; index < current.size(); index++) {
            ArmsDealerTradeS2CPacket.Offer left = current.get(index);
            ArmsDealerTradeS2CPacket.Offer right = next.get(index);
            if (left.slot() != right.slot()
                || left.price() != right.price()
                || !ItemStack.isSameItemSameComponents(left.stack(), right.stack())) {
                return false;
            }
        }
        return true;
    }

    private static void tick(Minecraft client) {
        if (ticksLeft > 0 && --ticksLeft <= 0) clear();
        if (openBind == null) return;
        while (openBind.consumeClick()) {
            if (client.screen == null && isOpen()) client.setScreen(new ArmsDealerTradeScreen());
        }
    }

    private static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        if (client.options.hideGui || !isOpen()) return;
        Font font = client.font;
        Component title = Component.translatable("hud.brinswathe.arms_dealer.offer", dealerName, secondsLeft());
        Component hint = Component.translatable("hud.brinswathe.arms_dealer.offer_hint", openBind.getTranslatedKeyMessage());
        int width = Math.max(font.width(title), font.width(hint)) + 24;
        int height = 42;
        int x = (graphics.guiWidth() - width) / 2;
        int y = RpsHud.isVisible() ? 66 : 18;
        int accent = 0xFF000000 | ModRoles.ARMS_DEALER.color();
        graphics.flush();
        graphics.fill(x, y, x + width, y + height, 0xC0101018);
        graphics.fill(x, y, x + width, y + 1, accent);
        graphics.fill(x, y + height - 1, x + width, y + height, accent);
        graphics.drawString(font, title, x + 12, y + 8, 0xFFF8F0D8, false);
        graphics.drawString(font, hint, x + 12, y + 22, 0xFFD0D0D0, false);
        graphics.flush();
    }
}
