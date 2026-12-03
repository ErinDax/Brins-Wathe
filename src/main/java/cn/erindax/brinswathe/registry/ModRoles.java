package cn.erindax.brinswathe.registry;


import cn.erindax.brinswathe.compat.NoelleAccess;
import cn.erindax.brinswathe.component.PlayerComponentResets;
import cn.erindax.brinswathe.component.SniperComponent;
import cn.erindax.brinswathe.config.ModConfig;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.Role.MoodType;
import dev.doctor4t.wathe.api.WatheRoles;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.index.WatheItems;
import java.util.HashMap;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import org.agmas.harpymodloader.Harpymodloader;
import org.agmas.harpymodloader.events.ModdedRoleAssigned;
import org.agmas.harpymodloader.events.ResetPlayerEvent;
import org.BsXinQin.kinswathe.KinsWatheConfig;
import org.BsXinQin.kinswathe.KinsWatheItems;
import org.BsXinQin.kinswathe.KinsWatheRoles;
import org.BsXinQin.kinswathe.roles.hacker.HackerPhoneComponent;

public class ModRoles {
    private static final HashMap<String, Role> ROLES = new HashMap<>();

    public static Role PUPPETEER = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "puppeteer"),
            0x8B0000,
            false,
            true,
            MoodType.FAKE,
            WatheRoles.KILLER.getMaxSprintTime(),
            true
        )
    );

    public static Role STUNT_DOUBLE = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "stunt_double"),
            0x4477CC,
            true,
            false,
            MoodType.REAL,
            WatheRoles.CIVILIAN.getMaxSprintTime(),
            false
        )
    );

    public static Role MEDIUM = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "medium"),
            0x9370DB,
            true,
            false,
            MoodType.REAL,
            WatheRoles.CIVILIAN.getMaxSprintTime(),
            false
        )
    );

    public static Role CONSPIRATOR = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "conspirator"),
            0x00CED1,
            true,
            false,
            MoodType.REAL,
            WatheRoles.CIVILIAN.getMaxSprintTime(),
            false
        )
    );

    public static Role WATCHMAN = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "watchman"),
            0x228B22,
            true,
            false,
            MoodType.REAL,
            WatheRoles.CIVILIAN.getMaxSprintTime(),
            false
        )
    );

    public static Role TRAPPER = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "beastcatcher"),
            0x8B4513,
            false,
            true,
            MoodType.FAKE,
            WatheRoles.KILLER.getMaxSprintTime(),
            true
        )
    );

    public static Role NIGHTMARE = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "nightmare"),
            0x4B0082,
            false,
            false,
            MoodType.FAKE,
            -1,
            true
        )
    );

    public static Role ILLUSIONIST = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "illusionist"),
            0xFF69B4,
            false,
            true,
            MoodType.FAKE,
            WatheRoles.KILLER.getMaxSprintTime(),
            true
        )
    );

    public static Role SNIPER = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "sniper"),
            0x556B2F,
            false,
            true,
            MoodType.FAKE,
            WatheRoles.KILLER.getMaxSprintTime(),
            true
        )
    );

    public static Role BERSERKER = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "berserker"),
            0xFF4500,
            false,
            false,
            MoodType.FAKE,
            -1,
            true
        )
    );

    public static Role ARCHIVIST = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "archivist"),
            0x8FBC8F,
            true,
            false,
            MoodType.REAL,
            WatheRoles.CIVILIAN.getMaxSprintTime(),
            false
        )
    );

    public static Role BONEHARVESTER = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "boneharvester"),
            0xD2B48C,
            false,
            true,
            MoodType.FAKE,
            -1,
            true
        )
    );

    public static Role COMPENSATOR = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "compensator"),
            0xCD853F,
            false,
            false,
            MoodType.FAKE,
            WatheRoles.CIVILIAN.getMaxSprintTime(),
            true
        )
    );

    public static Role GAMBLER = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "gambler"),
            0xFFD700,
            false,
            false,
            MoodType.FAKE,
            WatheRoles.CIVILIAN.getMaxSprintTime(),
            true
        )
    );

    public static Role PENITENT = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "penitent"),
            0x8B0000,
            false,
            false,
            MoodType.FAKE,
            -1,
            true
        )
    );

    public static Role TERRORIST = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "terrorist"),
            0x6B5A2B,
            false,
            false,
            MoodType.FAKE,
            WatheRoles.CIVILIAN.getMaxSprintTime(),
            true
        )
    );

    public static Role BOMBER = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "bomber"),
            0xFF8C00,
            false,
            true,
            MoodType.FAKE,
            WatheRoles.KILLER.getMaxSprintTime(),
            true
        )
    );

    public static Role ZHANGSHI = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "zhangshi"),
            0xC0392B,
            false,
            true,
            MoodType.FAKE,
            WatheRoles.KILLER.getMaxSprintTime(),
            true
        )
    );

    public static Role MORTICIAN = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "mortician"),
            0x708090,
            false,
            true,
            MoodType.FAKE,
            WatheRoles.KILLER.getMaxSprintTime(),
            true
        )
    );

    public static Role AVENGER = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "avenger"),
            0xB22222,
            true,
            false,
            MoodType.REAL,
            WatheRoles.CIVILIAN.getMaxSprintTime(),
            false
        )
    );

    public static Role STALKER = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "stalker"),
            0xC71585,
            true,
            false,
            MoodType.REAL,
            WatheRoles.CIVILIAN.getMaxSprintTime(),
            false
        )
    );

    public static Role COWBOY = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "cowboy"),
            0xB8860B,
            true,
            false,
            MoodType.REAL,
            WatheRoles.CIVILIAN.getMaxSprintTime(),
            false
        )
    );

    public static Role VALENTINA = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "valentina"),
            0x87CEEB,
            true,
            false,
            MoodType.REAL,
            WatheRoles.CIVILIAN.getMaxSprintTime(),
            false
        )
    );

    public static Role SUBVERTER = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "subverter"),
            0xFF7F50,
            false,
            false,
            MoodType.FAKE,
            WatheRoles.CIVILIAN.getMaxSprintTime(),
            true
        )
    );

    public static Role INSPECTOR = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "inspector"),
            0x3CB371,
            true,
            false,
            MoodType.REAL,
            WatheRoles.CIVILIAN.getMaxSprintTime(),
            false
        )
    );

    public static Role ZHUIMU = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "zhuimu"),
            0x5F9EA0,
            true,
            false,
            MoodType.REAL,
            WatheRoles.CIVILIAN.getMaxSprintTime(),
            false
        )
    );

    public static Role SPY = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "spy"),
            0x9ACD32,
            false,
            false,
            MoodType.FAKE,
            WatheRoles.CIVILIAN.getMaxSprintTime(),
            true
        )
    );

    public static Role GRAPPLER = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "grappler"),
            0xB0C4DE,
            false,
            true,
            MoodType.FAKE,
            WatheRoles.KILLER.getMaxSprintTime(),
            true
        )
    );

    public static Role HALF_SPIRIT = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "half_spirit"),
            0x7FFFD4,
            false,
            true,
            MoodType.FAKE,
            WatheRoles.KILLER.getMaxSprintTime(),
            true
        )
    );

    public static Role PRIEST = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "priest"),
            0xFFE8A3,
            true,
            false,
            MoodType.REAL,
            WatheRoles.CIVILIAN.getMaxSprintTime(),
            false
        )
    );

    public static Role LIANGZI = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "liangzi"),
            0xE08A3C,
            true,
            false,
            MoodType.REAL,
            WatheRoles.CIVILIAN.getMaxSprintTime(),
            false
        )
    );

    public static Role ARMS_DEALER = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "arms_dealer"),
            0xD46A2E,
            false,
            false,
            MoodType.FAKE,
            WatheRoles.CIVILIAN.getMaxSprintTime(),
            true
        )
    );

    public static Role COPYCAT = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "copycat"),
            0xBA55D3,
            true,
            false,
            MoodType.REAL,
            WatheRoles.CIVILIAN.getMaxSprintTime(),
            false
        )
    );

    public static Role GHOST_ATTENDANT = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "ghost_attendant"),
            0x7FD4E6,
            true,
            false,
            MoodType.REAL,
            WatheRoles.CIVILIAN.getMaxSprintTime(),
            false
        )
    );

    public static Role FARMER = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "farmer"),
            0x9CCC65,
            true,
            false,
            MoodType.REAL,
            WatheRoles.CIVILIAN.getMaxSprintTime(),
            false
        )
    );

    public static Role ICE_MAGE = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "ice_mage"),
            0x66CCFF,
            false,
            true,
            MoodType.FAKE,
            WatheRoles.KILLER.getMaxSprintTime(),
            true
        )
    );

    public static Role LAODA = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "laoda"),
            0xFDB927,
            true,
            false,
            MoodType.REAL,
            WatheRoles.CIVILIAN.getMaxSprintTime(),
            false
        )
    );

    public static Role TOUR_GUIDE = registerRole(
        new Role(
            ResourceLocation.fromNamespaceAndPath("brin", "tour_guide"),
            0x8E3B8E,
            false,
            true,
            MoodType.FAKE,
            WatheRoles.KILLER.getMaxSprintTime(),
            true
        )
    );

    public static HashMap<String, Role> getRoles() {
        return ROLES;
    }

    public static void init() {
        Harpymodloader.setRoleMaximum(PUPPETEER, 1);
        Harpymodloader.setRoleMaximum(STUNT_DOUBLE, 1);
        Harpymodloader.setRoleMaximum(MEDIUM, 1);
        Harpymodloader.setRoleMaximum(CONSPIRATOR, 1);
        Harpymodloader.setRoleMaximum(WATCHMAN, 1);
        Harpymodloader.setRoleMaximum(TRAPPER, 1);
        Harpymodloader.setRoleMaximum(NIGHTMARE, 1);
        Harpymodloader.setRoleMaximum(ILLUSIONIST, 1);
        Harpymodloader.setRoleMaximum(BERSERKER, 1);
        Harpymodloader.setRoleMaximum(ARCHIVIST, 1);
        Harpymodloader.setRoleMaximum(BONEHARVESTER, 1);
        Harpymodloader.setRoleMaximum(COMPENSATOR, 1);
        Harpymodloader.setRoleMaximum(GAMBLER, 1);
        Harpymodloader.setRoleMaximum(PENITENT, 1);
        Harpymodloader.setRoleMaximum(SNIPER, 1);
        Harpymodloader.setRoleMaximum(TERRORIST, 1);
        Harpymodloader.setRoleMaximum(ZHANGSHI, 1);
        Harpymodloader.setRoleMaximum(BOMBER, 1);
        Harpymodloader.setRoleMaximum(MORTICIAN, 1);
        Harpymodloader.setRoleMaximum(AVENGER, 1);
        Harpymodloader.setRoleMaximum(STALKER, 1);
        Harpymodloader.setRoleMaximum(COWBOY, 1);
        Harpymodloader.setRoleMaximum(VALENTINA, 1);
        Harpymodloader.setRoleMaximum(SUBVERTER, 1);
        Harpymodloader.setRoleMaximum(INSPECTOR, 1);
        Harpymodloader.setRoleMaximum(ZHUIMU, 1);
        Harpymodloader.setRoleMaximum(SPY, 1);
        Harpymodloader.setRoleMaximum(GRAPPLER, 1);
        Harpymodloader.setRoleMaximum(HALF_SPIRIT, 1);
        Harpymodloader.setRoleMaximum(PRIEST, 1);
        Harpymodloader.setRoleMaximum(LIANGZI, 1);
        Harpymodloader.setRoleMaximum(ARMS_DEALER, 1);
        Harpymodloader.setRoleMaximum(COPYCAT, 1);
        Harpymodloader.setRoleMaximum(GHOST_ATTENDANT, 1);
        Harpymodloader.setRoleMaximum(FARMER, 1);
        Harpymodloader.setRoleMaximum(ICE_MAGE, 1);
        Harpymodloader.setRoleMaximum(LAODA, 1);
        Harpymodloader.setRoleMaximum(TOUR_GUIDE, 1);

        ModdedRoleAssigned.EVENT.register((player, role) -> {
            if (NoelleAccess.EXECUTIONER_ID.equals(role.identifier())) {
                NoelleAccess.resetExecutionerWon(player);
            }
            if (ROLES.containsValue(role)) {
                Integer initialBalance = ModConfig.initialBalance(configRoleId(role));
                if (initialBalance != null) {
                    PlayerShopComponent.KEY.get(player).setBalance(initialBalance);
                } else if (role.equals(ARCHIVIST)) {
                    PlayerShopComponent.KEY.get(player).setBalance(0);
                }
            }
            PlayerComponentResets.onRoleAssigned(player, role);
            giveHackerPhone(player, role);
        });

        ResetPlayerEvent.EVENT.register(PlayerComponentResets::resetAll);
    }

    public static Role registerRole(Role role) {
        WatheRoles.registerRole(role);
        ROLES.put(configRoleId(role), role);
        return role;
    }

    public static String configRoleId(Role role) {
        String roleId = role.identifier().getPath();
        return "beastcatcher".equals(roleId) ? "beast_trapper" : roleId;
    }

    private static void giveHackerPhone(Player player, Role role) {
        if (!ROLES.containsValue(role) || !role.canUseKiller()) return;
        if (player.getServer() == null || hasHackerPhone(player)) return;

        GameWorldComponent game = GameWorldComponent.KEY.get(player.level());
        boolean hackerPresent = player.getServer().getPlayerList().getPlayers().stream()
            .anyMatch(other -> game.isRole(other, KinsWatheRoles.HACKER));
        if (!hackerPresent) return;

        HackerPhoneComponent phone = HackerPhoneComponent.KEY.get(player);
        player.addItem(phone.getPhone());
    }

    private static final int TRAIN_ROOM_COUNT = 7;
    private static final int ROOM_KEY_COLOUR = 0xFF8C00;

    public static void ensureWatchmanRoomKey(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).is(WatheItems.KEY)) return;
        }
        player.addItem(roomKey(player.getRandom().nextInt(TRAIN_ROOM_COUNT) + 1));
    }
    private static ItemStack roomKey(int roomNumber) {
        ItemStack stack = new ItemStack(WatheItems.KEY);
        stack.set(DataComponents.LORE, new ItemLore(List.of(
            Component.literal("Room " + roomNumber)
                .withStyle(style -> style.withItalic(false).withColor(ROOM_KEY_COLOUR))
        )));
        return stack;
    }
    public static void initializeSniper(Player player) {
        SniperComponent component = SniperComponent.KEY.get(player);
        if (component != null) {
            component.reset();
            component.startOpeningLock(openingCooldownSeconds());
        }
    }
    private static int openingCooldownSeconds() {
        return Math.max(0, KinsWatheConfig.HANDLER.instance().StartingCooldown);
    }
    private static boolean hasHackerPhone(Player player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(KinsWatheItems.PHONE)) return true;
        }
        return false;
    }
    public static String getRoleId(GameWorldComponent game, Player player) {
        for (var entry : ROLES.entrySet()) {
            if (game.isRole(player, entry.getValue())) return entry.getKey();
        }
        return null;
    }
    public static boolean ignoresOpeningSafeTime(GameWorldComponent game, Player player) {
        return game != null && player != null && game.isRole(player, SUBVERTER);
    }
}
