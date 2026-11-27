package cn.erindax.brinswathe.component;

import cn.erindax.brinswathe.KnifeSkins;
import cn.erindax.brinswathe.ModRoles;
import cn.erindax.brinswathe.config.Tunable;
import cn.erindax.brinswathe.role.CowboyDuel;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.index.WatheItems;
import dev.doctor4t.wathe.util.ShopEntry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.BsXinQin.kinswathe.KinsWatheItems;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ClientTickingComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

public class ArmsDealerComponent implements AutoSyncedComponent, ServerTickingComponent, ClientTickingComponent {
    public static final ComponentKey<ArmsDealerComponent> KEY = ComponentRegistry.getOrCreate(
        ResourceLocation.fromNamespaceAndPath("brinswathe", "arms_dealer"),
        ArmsDealerComponent.class
    );

    private static final String ROTATION_TAG = "BrinArmsDealerWeapon";

    private final Player player;
    private boolean rotationStarted;
    private String currentWeaponId = "";
    private int cooldownTicks;
    private long lastRotateGameTime = -1L;

    public ArmsDealerComponent(Player player) {
        this.player = player;
    }

    public static List<Item> rotationPool() {
        return List.of(
            WatheItems.KNIFE,
            WatheItems.REVOLVER,
            WatheItems.GRENADE,
            KinsWatheItems.BLOWGUN,
            KinsWatheItems.POISON_INJECTOR,
            WatheItems.POISON_VIAL,
            WatheItems.SCORPION
        );
    }

    public boolean isRotationStarted() {
        return this.rotationStarted;
    }

    public int cooldownTicks() {
        return this.cooldownTicks;
    }

    public static boolean isRotationStarted(Player player) {
        ArmsDealerComponent comp = KEY.get(player);
        return comp != null && comp.rotationStarted;
    }

    public static boolean isRotationWeapon(ItemStack stack) {
        if (stack.isEmpty()) return false;
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        return customData != null && customData.copyTag().getBoolean(ROTATION_TAG);
    }

    public static boolean ownsRotationWeapon(Player player) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.items.size(); i++) {
            if (isRotationWeapon(inv.items.get(i))) return true;
        }
        return !inv.offhand.isEmpty() && isRotationWeapon(inv.offhand.getFirst());
    }

    public static boolean isCurrentWeapon(Player player, Item item) {
        ArmsDealerComponent comp = KEY.get(player);
        return comp != null && comp.rotationStarted && comp.currentWeapon() == item;
    }

    @Nullable
    public Item currentWeapon() {
        if (this.currentWeaponId == null || this.currentWeaponId.isEmpty()) return null;
        ResourceLocation id = ResourceLocation.tryParse(this.currentWeaponId);
        if (id == null) return null;
        Item item = BuiltInRegistries.ITEM.get(id);
        return item == Items.AIR ? null : item;
    }

    public boolean startRotation(ServerPlayer serverPlayer) {
        if (this.rotationStarted) return false;
        Item first = pickNextWeapon(serverPlayer.getRandom(), null);
        ItemStack stack = createRotationStack(serverPlayer, first);
        if (!ShopEntry.insertStackInFreeSlot(serverPlayer, stack)) return false;
        this.rotationStarted = true;
        this.currentWeaponId = BuiltInRegistries.ITEM.getKey(first).toString();
        this.cooldownTicks = 0;
        this.lastRotateGameTime = -1L;
        serverPlayer.inventoryMenu.broadcastChanges();
        this.sync();
        serverPlayer.displayClientMessage(
            Component.translatable("message.brinswathe.arms_dealer.started", stack.getHoverName())
                .withColor(ModRoles.ARMS_DEALER.color()),
            true
        );
        return true;
    }

    public static void rotateWeapon(ServerPlayer serverPlayer) {
        GameWorldComponent game = GameWorldComponent.KEY.get(serverPlayer.level());
        if (game == null
            || !game.isRunning()
            || !game.isRole(serverPlayer, ModRoles.ARMS_DEALER)
            || !GameFunctions.isPlayerAliveAndSurvival(serverPlayer)) {
            return;
        }
        ArmsDealerComponent comp = KEY.get(serverPlayer);
        if (comp == null || !comp.rotationStarted) return;
        comp.rotateInternal(serverPlayer);
    }

    public static void restoreMissedGrenade(ServerPlayer serverPlayer, InteractionHand hand) {
        GameWorldComponent game = GameWorldComponent.KEY.get(serverPlayer.level());
        if (game == null
            || !game.isRunning()
            || !game.isRole(serverPlayer, ModRoles.ARMS_DEALER)
            || !GameFunctions.isPlayerAliveAndSurvival(serverPlayer)) {
            return;
        }
        ArmsDealerComponent comp = KEY.get(serverPlayer);
        if (comp == null || !comp.rotationStarted) return;
        if (comp.lastRotateGameTime == serverPlayer.level().getGameTime()
            && comp.currentWeapon() != WatheItems.GRENADE) {
            return;
        }
        if (!ownsRotationWeapon(serverPlayer)) {
            ItemStack restored = createRotationStack(serverPlayer, WatheItems.GRENADE);
            if (serverPlayer.getItemInHand(hand).isEmpty()) {
                serverPlayer.setItemInHand(hand, restored);
            } else {
                ShopEntry.insertStackInFreeSlot(serverPlayer, restored);
            }
        }
        int cdTicks = Tunable.ARMS_DEALER_ROTATION_COOLDOWN_SECONDS.ticks();
        if (cdTicks > 0) {
            serverPlayer.getCooldowns().addCooldown(WatheItems.GRENADE, cdTicks);
            comp.cooldownTicks = cdTicks;
            comp.sync();
        }
        serverPlayer.inventoryMenu.broadcastChanges();
    }

    private void rotateInternal(ServerPlayer serverPlayer) {
        long now = serverPlayer.level().getGameTime();
        if (this.lastRotateGameTime == now) return;
        this.lastRotateGameTime = now;

        if (serverPlayer.isUsingItem()) serverPlayer.stopUsingItem();

        Item previous = this.currentWeapon();
        Item next = pickNextWeapon(serverPlayer.getRandom(), previous);
        ItemStack nextStack = createRotationStack(serverPlayer, next);

        Inventory inv = serverPlayer.getInventory();
        int targetSlot = -1;
        boolean targetOffhand = false;
        for (int i = 0; i < inv.items.size(); i++) {
            if (isRotationWeapon(inv.items.get(i))) {
                if (targetSlot < 0) targetSlot = i;
                inv.items.set(i, ItemStack.EMPTY);
            }
        }
        if (!inv.offhand.isEmpty() && isRotationWeapon(inv.offhand.getFirst())) {
            if (targetSlot < 0) targetOffhand = true;
            inv.offhand.set(0, ItemStack.EMPTY);
        }

        if (targetSlot >= 0) {
            inv.items.set(targetSlot, nextStack);
        } else if (targetOffhand) {
            inv.offhand.set(0, nextStack);
        } else if (inv.selected >= 0 && inv.selected < 9 && inv.items.get(inv.selected).isEmpty()) {
            inv.items.set(inv.selected, nextStack);
        } else if (!ShopEntry.insertStackInFreeSlot(serverPlayer, nextStack)) {
            int fallback = inv.selected >= 0 && inv.selected < 9 ? inv.selected : 0;
            inv.items.set(fallback, nextStack);
        }

        this.currentWeaponId = BuiltInRegistries.ITEM.getKey(next).toString();
        int cdTicks = Tunable.ARMS_DEALER_ROTATION_COOLDOWN_SECONDS.ticks();
        this.cooldownTicks = Math.max(0, cdTicks);
        if (cdTicks > 0) {
            for (Item poolItem : rotationPool()) {
                serverPlayer.getCooldowns().addCooldown(poolItem, cdTicks);
            }
        }
        serverPlayer.inventoryMenu.broadcastChanges();
        this.sync();

        serverPlayer.playNotifySound(SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 0.8F, 1.2F);
        serverPlayer.displayClientMessage(
            Component.translatable(
                "message.brinswathe.arms_dealer.rotated",
                nextStack.getHoverName(),
                Tunable.ARMS_DEALER_ROTATION_COOLDOWN_SECONDS.intValue()
            ).withColor(ModRoles.ARMS_DEALER.color()),
            true
        );
    }

    private static Item pickNextWeapon(RandomSource random, @Nullable Item exclude) {
        List<Item> pool = rotationPool();
        List<Item> candidates = new ArrayList<>(pool.size());
        for (Item item : pool) {
            if (item != Items.AIR && item != exclude) candidates.add(item);
        }
        if (candidates.isEmpty()) return WatheItems.KNIFE;
        return candidates.get(random.nextInt(candidates.size()));
    }

    private static ItemStack createRotationStack(ServerPlayer owner, Item item) {
        ItemStack stack = item.getDefaultInstance();
        stack.setCount(1);
        KnifeSkins.stampOwnerAndSkin(owner, stack);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean(ROTATION_TAG, true));
        return stack;
    }

    @Override
    public void serverTick() {
        if (CowboyDuel.isActive()) return;
        if (this.cooldownTicks > 0) {
            this.cooldownTicks--;
            if (this.cooldownTicks == 0) this.sync();
        }
    }

    @Override
    public void clientTick() {
        if (CowboyDuel.isActive()) return;
        if (this.cooldownTicks > 0) this.cooldownTicks--;
    }

    public void reset() {
        this.rotationStarted = false;
        this.currentWeaponId = "";
        this.cooldownTicks = 0;
        this.lastRotateGameTime = -1L;
        this.sync();
    }

    public void sync() {
        KEY.sync(this.player);
    }

    @Override
    public void readFromNbt(@NotNull CompoundTag tag, HolderLookup.Provider registryAccess) {
        this.rotationStarted = tag.getBoolean("rotationStarted");
        this.currentWeaponId = tag.getString("currentWeaponId");
        this.cooldownTicks = tag.getInt("cooldownTicks");
    }

    @Override
    public void writeToNbt(@NotNull CompoundTag tag, HolderLookup.Provider registryAccess) {
        tag.putBoolean("rotationStarted", this.rotationStarted);
        tag.putString("currentWeaponId", this.currentWeaponId == null ? "" : this.currentWeaponId);
        tag.putInt("cooldownTicks", this.cooldownTicks);
    }
}
