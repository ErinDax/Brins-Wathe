package cn.erindax.brinswathe.client.gui;

import cn.erindax.brinswathe.client.role.ArmsDealerTradeClient;
import cn.erindax.brinswathe.network.ArmsDealerBuyC2SPacket;
import cn.erindax.brinswathe.network.ArmsDealerTradeS2CPacket;
import cn.erindax.brinswathe.registry.ModRoles;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

@Environment(EnvType.CLIENT)
public final class ArmsDealerTradeScreen extends Screen {
    private static final int BUTTON_WIDTH = 180;
    private static final int ROW_HEIGHT = 24;
    private static final int ICON_SPACE = 22;
    private static final int MAX_ROWS = 6;
    private final List<Row> rows = new ArrayList<>();
    private int version = -1;
    private int top;

    public ArmsDealerTradeScreen() {
        super(Component.translatable("screen.brinswathe.arms_dealer.title", ArmsDealerTradeClient.dealerName()));
    }

    @Override
    protected void init() {
        this.rebuild();
    }

    @Override
    public void tick() {
        if (!ArmsDealerTradeClient.isOpen()) {
            this.onClose();
            return;
        }
        if (this.version != ArmsDealerTradeClient.version()) {
            this.rebuild();
        } else {
            this.updateButtons();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(
            this.font,
            Component.translatable("screen.brinswathe.arms_dealer.title", ArmsDealerTradeClient.dealerName()),
            this.width / 2,
            this.top - 30,
            ModRoles.ARMS_DEALER.color()
        );
        graphics.drawCenteredString(
            this.font,
            Component.translatable("screen.brinswathe.arms_dealer.info", ArmsDealerTradeClient.secondsLeft(), this.balance()),
            this.width / 2,
            this.top - 16,
            0xD0D0D0
        );
        for (Row row : this.rows) {
            graphics.renderItem(row.offer().stack(), row.iconX(), row.iconY());
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void rebuild() {
        this.clearWidgets();
        this.rows.clear();
        this.version = ArmsDealerTradeClient.version();
        List<ArmsDealerTradeS2CPacket.Offer> offers = ArmsDealerTradeClient.offers();
        int columns = Math.max(1, (offers.size() + MAX_ROWS - 1) / MAX_ROWS);
        int perColumn = Math.max(1, (offers.size() + columns - 1) / columns);
        int columnWidth = ICON_SPACE + BUTTON_WIDTH + 8;
        int left = (this.width - (columns * columnWidth - 8)) / 2;
        this.top = this.height / 2 - (perColumn * ROW_HEIGHT + 28) / 2;
        for (int index = 0; index < offers.size(); index++) {
            ArmsDealerTradeS2CPacket.Offer offer = offers.get(index);
            int x = left + (index / perColumn) * columnWidth;
            int y = this.top + (index % perColumn) * ROW_HEIGHT;
            Button button = Button.builder(
                    Component.translatable("gui.brinswathe.arms_dealer.offer", offer.stack().getHoverName(), offer.price()),
                    pressed -> this.buy(offer)
                )
                .bounds(x + ICON_SPACE, y, BUTTON_WIDTH, 20)
                .build();
            this.addRenderableWidget(button);
            this.rows.add(new Row(offer, button, x + 2, y + 2));
        }
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, pressed -> this.onClose())
            .bounds(this.width / 2 - 60, this.top + perColumn * ROW_HEIGHT + 8, 120, 20)
            .build());
        this.updateButtons();
    }

    private void updateButtons() {
        int balance = this.balance();
        for (Row row : this.rows) {
            row.button().active = balance >= row.offer().price();
        }
    }

    private int balance() {
        if (this.minecraft == null || this.minecraft.player == null) return 0;
        PlayerShopComponent shop = PlayerShopComponent.KEY.get(this.minecraft.player);
        return shop == null ? 0 : shop.balance;
    }

    private void buy(ArmsDealerTradeS2CPacket.Offer offer) {
        UUID dealerId = ArmsDealerTradeClient.dealerId();
        if (dealerId == null) return;
        ClientPlayNetworking.send(new ArmsDealerBuyC2SPacket(
            dealerId,
            offer.slot(),
            BuiltInRegistries.ITEM.getKey(offer.stack().getItem()),
            offer.price()
        ));
    }

    private record Row(ArmsDealerTradeS2CPacket.Offer offer, Button button, int iconX, int iconY) {
    }
}
