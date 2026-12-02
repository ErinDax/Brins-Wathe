package cn.erindax.brinswathe.role;

import cn.erindax.brinswathe.component.ArmsDealerComponent;
import cn.erindax.brinswathe.config.ModConfig;
import cn.erindax.brinswathe.config.Tunable;
import cn.erindax.brinswathe.feature.BuySlots;
import cn.erindax.brinswathe.network.ArmsDealerTradeS2CPacket;
import cn.erindax.brinswathe.registry.ModRoles;
import cn.erindax.brinswathe.registry.ShopAccess;
import cn.erindax.brinswathe.skin.KnifeSkins;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.index.WatheItems;
import dev.doctor4t.wathe.index.WatheSounds;
import dev.doctor4t.wathe.util.ShopEntry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.BsXinQin.kinswathe.KinsWatheItems;
import org.BsXinQin.kinswathe.component.AbilityPlayerComponent;

public final class ArmsDealer {
    private static final ResourceLocation RESTRICTION_PHASE =
        ResourceLocation.fromNamespaceAndPath("brinswathe", "arms_dealer");

    private ArmsDealer() {
    }

    public static void init() {
        UseItemCallback.EVENT.addPhaseOrdering(RESTRICTION_PHASE, Event.DEFAULT_PHASE);
        UseItemCallback.EVENT.register(RESTRICTION_PHASE, (player, level, hand) -> {
            ItemStack stack = player.getItemInHand(hand);
            return denies(player, stack) ? InteractionResultHolder.fail(stack) : InteractionResultHolder.pass(stack);
        });
        UseEntityCallback.EVENT.addPhaseOrdering(RESTRICTION_PHASE, Event.DEFAULT_PHASE);
        UseEntityCallback.EVENT.register(RESTRICTION_PHASE, (player, level, hand, entity, hitResult) -> restrict(player, hand));
        AttackEntityCallback.EVENT.addPhaseOrdering(RESTRICTION_PHASE, Event.DEFAULT_PHASE);
        AttackEntityCallback.EVENT.register(RESTRICTION_PHASE, (player, level, hand, entity, hitResult) -> restrict(player, hand));
    }

    public static boolean isWeapon(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(WatheItems.KNIFE)
            || stack.is(WatheItems.REVOLVER)
            || stack.is(WatheItems.DERRINGER)
            || stack.is(WatheItems.GRENADE)
            || stack.is(WatheItems.POISON_VIAL)
            || stack.is(WatheItems.SCORPION)
            || stack.is(KinsWatheItems.BLOWGUN)
            || stack.is(KinsWatheItems.POISON_INJECTOR));
    }

    public static boolean isRestricted(Player player) {
        if (player == null || !GameFunctions.isPlayerAliveAndSurvival(player)) return false;
        return GameWorldComponent.KEY.get(player.level()).isRole(player, ModRoles.ARMS_DEALER);
    }

    public static boolean denies(Player player, ItemStack stack) {
        if (!isWeapon(stack) || !isRestricted(player)) return false;
        player.displayClientMessage(
            Component.translatable("message.brinswathe.arms_dealer.no_weapons").withColor(ModRoles.ARMS_DEALER.color()),
            true
        );
        return true;
    }

    public static boolean keepsOnDeath(Player player, ItemStack stack) {
        return isWeapon(stack) && GameWorldComponent.KEY.get(player.level()).isRole(player, ModRoles.ARMS_DEALER);
    }

    public static boolean canTrade(ServerPlayer dealer) {
        GameWorldComponent game = GameWorldComponent.KEY.get(dealer.level());
        return game.getGameStatus() == GameWorldComponent.GameStatus.ACTIVE
            && game.isRole(dealer, ModRoles.ARMS_DEALER)
            && GameFunctions.isPlayerAliveAndSurvival(dealer);
    }

    public static void handleTrade(ServerPlayer dealer, GameWorldComponent game, AbilityPlayerComponent ability) {
        if (!canTrade(dealer) || ability == null || ability.cooldown > 0) return;
        ArmsDealerComponent comp = ArmsDealerComponent.KEY.get(dealer);
        if (comp == null || comp.isTrading()) return;
        if (offers(dealer, game).isEmpty()) {
            notify(dealer, Component.translatable("message.brinswathe.arms_dealer.no_stock"));
            return;
        }
        List<ServerPlayer> killers = killers(dealer, game);
        if (killers.isEmpty()) {
            notify(dealer, Component.translatable("message.brinswathe.arms_dealer.no_killer"));
            return;
        }
        comp.startTrade(Tunable.ARMS_DEALER_TRADE_DURATION_SECONDS.ticks());
        ability.setAbilityCooldown(ModConfig.skillCooldownSeconds("arms_dealer"));
        dealer.playNotifySound(SoundEvents.VILLAGER_TRADE, SoundSource.PLAYERS, 1.0F, 1.0F);
        notify(dealer, Component.translatable(
            "message.brinswathe.arms_dealer.trade_started",
            Tunable.ARMS_DEALER_TRADE_DURATION_SECONDS.intValue()
        ));
        for (ServerPlayer killer : killers) {
            killer.playNotifySound(SoundEvents.VILLAGER_TRADE, SoundSource.PLAYERS, 1.0F, 1.2F);
        }
        broadcastTrade(dealer);
    }

    public static void broadcastTrade(ServerPlayer dealer) {
        ArmsDealerComponent comp = ArmsDealerComponent.KEY.get(dealer);
        if (comp == null || !comp.isTrading()) return;
        GameWorldComponent game = GameWorldComponent.KEY.get(dealer.level());
        List<ArmsDealerTradeS2CPacket.Offer> offers = offers(dealer, game);
        if (offers.isEmpty()) {
            comp.endTrade();
            return;
        }
        ArmsDealerTradeS2CPacket packet = new ArmsDealerTradeS2CPacket(
            dealer.getUUID(),
            dealer.getGameProfile().getName(),
            (comp.tradeTicks() + 19) / 20,
            offers
        );
        for (ServerPlayer killer : killers(dealer, game)) {
            ServerPlayNetworking.send(killer, packet);
        }
    }

    public static void closeTrade(ServerPlayer dealer) {
        ArmsDealerTradeS2CPacket packet = ArmsDealerTradeS2CPacket.closed(dealer.getUUID());
        for (ServerPlayer player : dealer.server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(player, packet);
        }
    }

    public static void buy(ServerPlayer buyer, UUID dealerId, int slot, ResourceLocation itemId, int expectedPrice) {
        if (CowboyDuel.isActive() || dealerId == null || itemId == null) return;
        GameWorldComponent game = GameWorldComponent.KEY.get(buyer.level());
        if (!GameFunctions.isPlayerAliveAndSurvival(buyer) || !game.canUseKillerFeatures(buyer)) return;
        buyer.resetLastActionTime();
        ServerPlayer dealer = buyer.server.getPlayerList().getPlayer(dealerId);
        ArmsDealerComponent comp = dealer == null ? null : ArmsDealerComponent.KEY.get(dealer);
        if (comp == null || !comp.isTrading() || !canTrade(dealer) || dealer.level() != buyer.level()) {
            fail(buyer, Component.translatable("message.brinswathe.arms_dealer.trade_closed"));
            ServerPlayNetworking.send(buyer, ArmsDealerTradeS2CPacket.closed(dealerId));
            return;
        }
        Inventory inventory = dealer.getInventory();
        if (slot < 0 || slot >= inventory.getContainerSize()) return;
        ItemStack stock = inventory.getItem(slot);
        int price = tradePrice(ShopAccess.getShopEntries(game, dealer), stock);
        if (price < 0 || price != expectedPrice || !itemId.equals(BuiltInRegistries.ITEM.getKey(stock.getItem()))) {
            fail(buyer, Component.translatable("message.brinswathe.arms_dealer.sold_out"));
            broadcastTrade(dealer);
            return;
        }
        PlayerShopComponent buyerShop = PlayerShopComponent.KEY.get(buyer);
        if (buyerShop.balance < price) {
            fail(buyer, Component.translatable("message.brinswathe.arms_dealer.not_enough_money", price));
            return;
        }
        ItemStack goods = stock.copyWithCount(1);
        CustomData.update(DataComponents.CUSTOM_DATA, goods, tag -> {
            tag.remove("wathe_skin");
            tag.remove("wathe_skin_owner");
        });
        KnifeSkins.stampOwnerAndSkin(buyer, goods);
        KnifeSkins.stampGunSkin(buyer, goods);
        boolean inserted;
        BuySlots.beginPurchase(buyer);
        try {
            inserted = ShopEntry.insertStackInFreeSlot(buyer, goods);
        } finally {
            BuySlots.endPurchase();
        }
        if (!inserted) {
            fail(buyer, Component.translatable("message.brinswathe.arms_dealer.hotbar_full"));
            return;
        }
        stock.shrink(1);
        if (stock.isEmpty()) inventory.setItem(slot, ItemStack.EMPTY);
        buyerShop.setBalance(buyerShop.balance - price);
        PlayerShopComponent.KEY.get(dealer).addToBalance(price);
        dealer.inventoryMenu.broadcastChanges();
        buyer.inventoryMenu.broadcastChanges();
        buyer.playNotifySound(WatheSounds.UI_SHOP_BUY, SoundSource.PLAYERS, 1.0F, 1.0F);
        dealer.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0F, 1.0F);
        notify(buyer, Component.translatable("message.brinswathe.arms_dealer.bought", goods.getHoverName(), price));
        notify(dealer, Component.translatable(
            "message.brinswathe.arms_dealer.sold",
            buyer.getDisplayName(),
            goods.getHoverName(),
            price
        ));
        broadcastTrade(dealer);
    }

    private static List<ArmsDealerTradeS2CPacket.Offer> offers(ServerPlayer dealer, GameWorldComponent game) {
        List<ShopEntry> shop = ShopAccess.getShopEntries(game, dealer);
        Inventory inventory = dealer.getInventory();
        List<ArmsDealerTradeS2CPacket.Offer> offers = new ArrayList<>();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            int price = tradePrice(shop, stack);
            if (price >= 0) offers.add(new ArmsDealerTradeS2CPacket.Offer(slot, stack.copyWithCount(1), price));
        }
        return offers;
    }

    private static int tradePrice(List<ShopEntry> shop, ItemStack stack) {
        if (shop == null || !isWeapon(stack)) return -1;
        for (ShopEntry entry : shop) {
            if (stack.is(entry.stack().getItem())) {
                return entry.price() * Tunable.ARMS_DEALER_TRADE_PRICE_PERCENT.intValue() / 100;
            }
        }
        return -1;
    }

    private static List<ServerPlayer> killers(ServerPlayer dealer, GameWorldComponent game) {
        List<ServerPlayer> killers = new ArrayList<>();
        for (ServerPlayer player : dealer.server.getPlayerList().getPlayers()) {
            if (player == dealer || player.level() != dealer.level()) continue;
            if (!GameFunctions.isPlayerAliveAndSurvival(player) || !game.canUseKillerFeatures(player)) continue;
            killers.add(player);
        }
        return killers;
    }

    private static InteractionResult restrict(Player player, InteractionHand hand) {
        return denies(player, player.getItemInHand(hand)) ? InteractionResult.FAIL : InteractionResult.PASS;
    }

    private static void notify(ServerPlayer player, Component message) {
        player.displayClientMessage(message.copy().withColor(ModRoles.ARMS_DEALER.color()), true);
    }

    private static void fail(ServerPlayer player, Component message) {
        player.displayClientMessage(message.copy().withColor(0xFF5555), true);
        player.playNotifySound(WatheSounds.UI_SHOP_BUY_FAIL, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}
