package cn.erindax.brinswathe.command;

import cn.erindax.brinswathe.config.IcFlags;
import cn.erindax.brinswathe.compat.NoelleAccess;
import cn.erindax.brinswathe.mode.Welcome;
import cn.erindax.brinswathe.stats.MatchStatsManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.client.gui.RoleAnnouncementTexts;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.index.WatheItems;
import dev.doctor4t.wathe.util.AnnounceWelcomePayload;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.agmas.harpymodloader.Harpymodloader;
import org.agmas.harpymodloader.events.ModdedRoleAssigned;

public final class PlayerCommands {
    private static final ResourceLocation VOODOO_DEATH =
        ResourceLocation.fromNamespaceAndPath("noellesroles", "voodoo");
    private static final List<String> WANT_BE_ROLES = List.of("vulture", "executioner", "jester");
    private static UUID killmeExecuting;

    private PlayerCommands() {
    }

    public static boolean isKillme(Player player) {
        return killmeExecuting != null && killmeExecuting.equals(player.getUUID());
    }

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("killme").executes(context -> killme(context.getSource())));
        dispatcher.register(
            Commands.literal("bwstats")
                .requires(source -> source.hasPermission(0))
                .executes(context -> openStats(context.getSource()))
        );

        dispatcher.register(
            Commands.literal("iWantBe")
                .requires(source -> source.hasPermission(0))
                .then(Commands.argument("value", StringArgumentType.word())
                    .suggests((context, builder) -> {
                        String remaining = builder.getRemaining().toLowerCase();
                        for (String name : WANT_BE_ROLES) {
                            if (name.startsWith(remaining)) {
                                builder.suggest(name, Component.translatable("announcement.role.noellesroles." + name));
                            }
                        }
                        return builder.buildFuture();
                    })
                    .executes(context -> wantBe(
                        context.getSource(),
                        StringArgumentType.getString(context, "value")
                    )))
        );
    }

    private static int openStats(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        MatchStatsManager.sendSnapshot(player);
        return 1;
    }

    private static int wantBe(CommandSourceStack source, String rawValue) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("此指令只能由玩家执行"));
            return 0;
        }
        String value = rawValue.toLowerCase();
        GameWorldComponent game = GameWorldComponent.KEY.get(player.level());
        if (!game.isRunning()
            || !NoelleAccess.isInitiate(game, player)
            || !GameFunctions.isPlayerAliveAndSurvival(player)) {
            source.sendFailure(Component.literal("只有对局中存活的初学者才能自选职业"));
            return 0;
        }
        if (NoelleAccess.initiateCount(game, player) > 1) {
            source.sendFailure(Component.literal("场上初学者多于 1 人，无法自选职业"));
            return 0;
        }
        Role targetRole = WANT_BE_ROLES.contains(value)
            ? NoelleAccess.findRole(ResourceLocation.fromNamespaceAndPath("noellesroles", value))
            : null;
        if (targetRole == null) {
            source.sendFailure(Component.literal("无效角色: " + value + "(可选 vulture/executioner/jester)"));
            return 0;
        }
        clearItem(player, WatheItems.KNIFE);
        game.addRole(player, targetRole);
        ModdedRoleAssigned.EVENT.invoker().assignModdedRole(player, targetRole);
        announceRole(player, game, game.getRole(player));
        return 1;
    }

    private static void announceRole(ServerPlayer player, GameWorldComponent game, Role role) {
        if (role == null) return;
        int killers = game.getAllKillerTeamPlayers().size();
        if (Welcome.send(player, role, Welcome.vanillaKind(role, Welcome.KIND_KILLER), killers, 0)) return;
        RoleAnnouncementTexts.RoleAnnouncementText announcement = Harpymodloader.VANNILA_ROLES.contains(role)
            ? RoleAnnouncementTexts.KILLER
            : Harpymodloader.autogeneratedAnnouncements.get(role);
        if (announcement == null) return;
        int announcementIndex = RoleAnnouncementTexts.ROLE_ANNOUNCEMENT_TEXTS.indexOf(announcement);
        if (announcementIndex < 0) return;
        ServerPlayNetworking.send(
            player,
            new AnnounceWelcomePayload(announcementIndex, game.getAllKillerTeamPlayers().size(), 0)
        );
    }

    private static void clearItem(Player player, net.minecraft.world.item.Item item) {
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            ItemStack stack = player.getInventory().items.get(i);
            if (stack.is(item)) player.getInventory().items.set(i, ItemStack.EMPTY);
        }
        if (player.getInventory().offhand.getFirst().is(item)) {
            player.getInventory().offhand.set(0, ItemStack.EMPTY);
        }
    }

    private static int killme(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("此指令只能由玩家执行"));
            return 0;
        }
        if (!IcFlags.allowKillme) {
            source.sendFailure(Component.literal("killme 指令已被管理员禁用"));
            return 0;
        }
        killmeExecuting = player.getUUID();
        try {
            GameFunctions.killPlayer(player, true, null, VOODOO_DEATH);
        } finally {
            killmeExecuting = null;
        }
        return 1;
    }
}
