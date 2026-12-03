package cn.erindax.brinswathe.client.ability;

import cn.erindax.brinswathe.registry.ModRoles;
import cn.erindax.brinswathe.compat.NoelleAccess;
import cn.erindax.brinswathe.client.gui.FactionScreen;
import cn.erindax.brinswathe.client.gui.SpyGuessScreen;
import cn.erindax.brinswathe.component.ConspiratorComponent;
import cn.erindax.brinswathe.component.CopycatComponent;
import cn.erindax.brinswathe.component.CowboyComponent;
import cn.erindax.brinswathe.component.GamblerComponent;
import cn.erindax.brinswathe.component.GhostAttendantComponent;
import cn.erindax.brinswathe.component.IllusionistComponent;
import cn.erindax.brinswathe.component.InspectorComponent;
import cn.erindax.brinswathe.component.PuppeteerControlComponent;
import cn.erindax.brinswathe.component.SniperComponent;
import cn.erindax.brinswathe.component.SpyComponent;
import cn.erindax.brinswathe.component.SubverterComponent;
import cn.erindax.brinswathe.component.ValentinaComponent;
import cn.erindax.brinswathe.component.ZhuimuComponent;
import cn.erindax.brinswathe.config.ModConfig;
import cn.erindax.brinswathe.config.Tunable;
import cn.erindax.brinswathe.network.AbilityC2SPacket;
import cn.erindax.brinswathe.role.Copycat;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.WatheRoles;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.client.gui.screen.ingame.LimitedInventoryScreen;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import dev.doctor4t.wathe.game.GameFunctions;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.BsXinQin.kinswathe.component.AbilityPlayerComponent;
import org.BsXinQin.kinswathe.component.GameSafeComponent;
import org.aussiebox.starexpress.StarryExpressRoles;
import org.jetbrains.annotations.Nullable;

public final class AbilityKeyClient {
    private static Map<Role, BiConsumer<LocalPlayer, AbilityPlayerComponent>> roleHandlers;

    private AbilityKeyClient() {
    }

    public static void handleAbilityKeyPress() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        if (GhostAttendantComponent.isWraith(player)) {
            GhostAttendantComponent comp = GhostAttendantComponent.KEY.get(player);
            if (comp != null && comp.xrayCooldownTicks() <= 0 && comp.xrayTicks() <= 0) {
                send(AbilityC2SPacket.ABILITY_GHOST_ATTENDANT_XRAY, null);
            }
            return;
        }

        PlayerBodyEntity touchedBody = AimClient.getInspectableBodyInCrosshair(player);
        if (touchedBody != null) {
            send(AbilityC2SPacket.ABILITY_CORPSE_TOUCH, touchedBody.getUUID());
        }

        GameWorldComponent gameWorld = GameWorldComponent.KEY.get(player.level());
        if (gameWorld.isRole(player, StarryExpressRoles.MUZZLER)) {
            send(AbilityC2SPacket.ABILITY_MUZZLER_SILENCE, null);
            return;
        }
        if (GameSafeComponent.KEY.get(player.level()).isGameSafe
            && !ModRoles.ignoresOpeningSafeTime(gameWorld, player)) {
            return;
        }
        if (NoelleAccess.isRole(gameWorld, player, NoelleAccess.CONDUCTOR_ID)) {
            send(AbilityC2SPacket.ABILITY_CONDUCTOR_ARMOR, null);
            return;
        }
        if (NoelleAccess.isRole(gameWorld, player, NoelleAccess.NOISEMAKER_ID)) {
            if (NoelleAccess.noelleAbilityCooldown(player) <= 0) {
                sendIfPresent(AbilityC2SPacket.ABILITY_NOISEMAKER_MARK, AimClient.findAimedAnyPlayer(player));
            }
            return;
        }
        if (NoelleAccess.isRole(gameWorld, player, NoelleAccess.INSANE_KILLER_ID)) {
            if (NoelleAccess.noelleAbilityCooldown(player) <= 0) {
                sendIfPresent(AbilityC2SPacket.ABILITY_INSANE_REVIVE, AimClient.findAimedAnyPlayer(player));
            }
            return;
        }

        Role role = gameWorld.getRole(player);
        if (role == null) return;
        BiConsumer<LocalPlayer, AbilityPlayerComponent> handler = handlers().get(role);
        if (handler != null) {
            handler.accept(player, AbilityPlayerComponent.KEY.get(player));
        }
    }

    private static Map<Role, BiConsumer<LocalPlayer, AbilityPlayerComponent>> handlers() {
        if (roleHandlers == null) {
            roleHandlers = Map.ofEntries(
                Map.entry(ModRoles.COPYCAT, (player, ability) -> handleCopycatKeyPress(player)),
                Map.entry(WatheRoles.VIGILANTE, (player, ability) -> {
                    if (ability != null && ability.cooldown > 0) return;
                    sendIfPresent(AbilityC2SPacket.ABILITY_VIGILANTE_DETECT, AimClient.findPlayerInCrosshair(player));
                }),
                Map.entry(ModRoles.SNIPER, (player, ability) -> {
                    SniperComponent comp = SniperComponent.KEY.get(player);
                    if (comp != null && (comp.isAiming() || comp.getCooldownTicks() <= 0)) {
                        send(AbilityC2SPacket.ABILITY_SNIPER_TOGGLE_OR_FIRE, null);
                    }
                }),
                Map.entry(ModRoles.PUPPETEER, (player, ability) -> {
                    PuppeteerControlComponent comp = PuppeteerControlComponent.KEY.get(player);
                    if (comp == null) return;
                    if (comp.isControlling()) {
                        send(AbilityC2SPacket.ABILITY_PUPPETEER_RETURN, null);
                    } else if (comp.craftCooldownTicks <= 0) {
                        sendIfPresent(AbilityC2SPacket.ABILITY_PUPPETEER_CRAFT, AimClient.findPlayerBodyInCrosshair(player));
                    }
                }),
                Map.entry(ModRoles.ILLUSIONIST, (player, ability) -> {
                    IllusionistComponent comp = IllusionistComponent.KEY.get(player);
                    if (comp != null && !comp.cloneEntityIds.isEmpty()) {
                        send(AbilityC2SPacket.ABILITY_ILLUSIONIST_SWITCH_CONTROL, getNextControlTarget(comp));
                    } else if (ready(ability)) {
                        send(AbilityC2SPacket.ABILITY_ILLUSIONIST_CLONES, null);
                    }
                }),
                Map.entry(ModRoles.CONSPIRATOR, (player, ability) -> {
                    ConspiratorComponent channel = ConspiratorComponent.KEY.get(player);
                    if (GameFunctions.isPlayerAliveAndSurvival(player)
                        && ready(ability)
                        && (channel == null || !channel.isInTemporaryChannel())) {
                        Minecraft.getInstance().setScreen(new LimitedInventoryScreen(player));
                    }
                }),
                Map.entry(ModRoles.COWBOY, (player, ability) -> {
                    CowboyComponent cowboy = CowboyComponent.KEY.get(player);
                    if (GameFunctions.isPlayerAliveAndSurvival(player) && cowboy != null && !cowboy.duelUsed()) {
                        Minecraft.getInstance().setScreen(new LimitedInventoryScreen(player));
                    }
                }),
                Map.entry(ModRoles.STALKER, (player, ability) -> send(AbilityC2SPacket.ABILITY_STALKER_TRACK, null)),
                Map.entry(ModRoles.VALENTINA, (player, ability) -> {
                    ValentinaComponent valentina = ValentinaComponent.KEY.get(player);
                    if (valentina != null && valentina.canForesee()) {
                        send(AbilityC2SPacket.ABILITY_VALENTINA_FORESIGHT, null);
                    }
                }),
                Map.entry(ModRoles.SUBVERTER, (player, ability) -> {
                    SubverterComponent subverter = SubverterComponent.KEY.get(player);
                    UUID targetId = subverter != null && subverter.isPending()
                        ? AimClient.findPlayerInCrosshair(player)
                        : null;
                    Player target = targetId == null ? null : player.level().getPlayerByUUID(targetId);
                    if (target != null) {
                        Minecraft.getInstance().setScreen(FactionScreen.subvert(targetId, target.getDisplayName()));
                    }
                }),
                Map.entry(ModRoles.INSPECTOR, (player, ability) -> {
                    InspectorComponent inspector = InspectorComponent.KEY.get(player);
                    if (GameFunctions.isPlayerAliveAndSurvival(player) && inspector != null && !inspector.used()) {
                        send(AbilityC2SPacket.ABILITY_INSPECTOR_DISARM, null);
                    }
                }),
                Map.entry(ModRoles.ZHUIMU, (player, ability) -> {
                    ZhuimuComponent zhuimu = ZhuimuComponent.KEY.get(player);
                    if (GameFunctions.isPlayerAliveAndSurvival(player) && zhuimu != null && !zhuimu.used()) {
                        send(AbilityC2SPacket.ABILITY_ZHUIMU_BOAT, null);
                    }
                }),
                Map.entry(ModRoles.SPY, (player, ability) -> {
                    SpyComponent spy = SpyComponent.KEY.get(player);
                    if (GameFunctions.isPlayerAliveAndSurvival(player)
                        && ready(ability)
                        && spy != null
                        && spy.required() > 0
                        && !spy.completed()) {
                        Minecraft.getInstance().setScreen(new SpyGuessScreen());
                    }
                }),
                Map.entry(ModRoles.GRAPPLER, (player, ability) -> {
                    if (!GameFunctions.isPlayerAliveAndSurvival(player) || !ready(ability)) return;
                    UUID targetId = AimClient.findGrapplerTarget(player);
                    if (targetId != null) {
                        send(AbilityC2SPacket.ABILITY_GRAPPLER_HOOK, targetId);
                    } else {
                        player.displayClientMessage(
                            Component.translatable("message.brinswathe.grappler.no_target", Tunable.GRAPPLER_HOOK_RANGE.intValue()),
                            true
                        );
                    }
                }),
                Map.entry(ModRoles.TRAPPER, simpleReady(AbilityC2SPacket.ABILITY_TRAPPER_PLACE_TRAP)),
                Map.entry(ModRoles.WATCHMAN, (player, ability) -> {
                    if (ready(ability)) {
                        sendIfPresent(AbilityC2SPacket.ABILITY_WATCHMAN_RESCUE, AimClient.findWatchmanTarget(player));
                    }
                }),
                Map.entry(ModRoles.NIGHTMARE, (player, ability) -> {
                    if (ready(ability)) {
                        sendIfPresent(AbilityC2SPacket.ABILITY_NIGHTMARE_PLANT, AimClient.findSleepingPlayerInCrosshair(player));
                    }
                }),
                Map.entry(ModRoles.ARCHIVIST, (player, ability) -> {
                    if (!ready(ability)) return;
                    PlayerBodyEntity corpse = AimClient.getInspectableBodyInCrosshair(player);
                    if (corpse != null) send(AbilityC2SPacket.ABILITY_ARCHIVIST_SEAL, corpse.getUUID());
                }),
                Map.entry(ModRoles.GAMBLER, (player, ability) -> {
                    if (!ready(ability)) return;
                    GamblerComponent gambler = GamblerComponent.KEY.get(player);
                    if (gambler != null && gambler.betTarget() == null) {
                        sendIfPresent(AbilityC2SPacket.ABILITY_GAMBLER_BET, AimClient.findPlayerInCrosshair(player));
                    }
                }),
                Map.entry(ModRoles.ZHANGSHI, simpleReady(AbilityC2SPacket.ABILITY_ZHANGSHI_SPEED)),
                Map.entry(ModRoles.MEDIUM, simpleReady(AbilityC2SPacket.ABILITY_MEDIUM_JOIN_VOICE)),
                Map.entry(ModRoles.HALF_SPIRIT, simpleReady(AbilityC2SPacket.ABILITY_HALF_SPIRIT_PHASE)),
                Map.entry(ModRoles.ICE_MAGE, simpleReady(AbilityC2SPacket.ABILITY_ICE_MAGE_CHILL)),
                Map.entry(ModRoles.ARMS_DEALER, simpleReady(AbilityC2SPacket.ABILITY_ARMS_DEALER_TRADE)),
                Map.entry(ModRoles.TOUR_GUIDE, simpleReady(AbilityC2SPacket.ABILITY_TOUR_GUIDE_STONE)),
                Map.entry(ModRoles.LAODA, (player, ability) -> {
                    if (!GameFunctions.isPlayerAliveAndSurvival(player) || !ready(ability)) return;
                    PlayerShopComponent shop = PlayerShopComponent.KEY.get(player);
                    if (shop == null || shop.balance < ModConfig.skillCost("laoda")) return;
                    UUID targetId = AimClient.findLaodaElbowTarget(player);
                    if (targetId != null) {
                        send(AbilityC2SPacket.ABILITY_LAODA_ELBOW, targetId);
                    } else {
                        player.displayClientMessage(
                            Component.translatable("message.brinswathe.laoda.no_target", Tunable.LAODA_ELBOW_RANGE.text()),
                            true
                        );
                    }
                }),
                Map.entry(ModRoles.PRIEST, (player, ability) -> {
                    if (!GameFunctions.isPlayerAliveAndSurvival(player) || !ready(ability)) return;
                    PlayerShopComponent shop = PlayerShopComponent.KEY.get(player);
                    if (shop == null || shop.balance < ModConfig.skillCost("priest")) return;
                    PlayerBodyEntity corpse = AimClient.getPriestBodyInCrosshair(player);
                    if (corpse != null) {
                        send(AbilityC2SPacket.ABILITY_PRIEST_REVIVE, corpse.getUUID());
                    } else {
                        player.displayClientMessage(
                            Component.translatable("message.brinswathe.priest.no_target", Tunable.PRIEST_REVIVE_RANGE.text()),
                            true
                        );
                    }
                })
            );
        }
        return roleHandlers;
    }

    private static boolean ready(@Nullable AbilityPlayerComponent ability) {
        return ability != null && ability.cooldown <= 0;
    }

    private static BiConsumer<LocalPlayer, AbilityPlayerComponent> simpleReady(int abilityType) {
        return (player, ability) -> {
            if (ready(ability)) send(abilityType, null);
        };
    }

    private static void send(int abilityType, @Nullable UUID targetId) {
        ClientPlayNetworking.send(new AbilityC2SPacket(abilityType, targetId));
    }

    private static void sendIfPresent(int abilityType, @Nullable UUID targetId) {
        if (targetId != null) send(abilityType, targetId);
    }

    private static void handleCopycatKeyPress(LocalPlayer player) {
        if (!GameFunctions.isPlayerAliveAndSurvival(player)) return;
        CopycatComponent copycat = CopycatComponent.KEY.get(player);
        if (copycat == null || copycat.cooldownTicks() > 0) return;

        if (!copycat.hasCopiedSkill()) {
            int cost = ModConfig.skillCost("copycat");
            PlayerShopComponent shop = PlayerShopComponent.KEY.get(player);
            if (cost > 0 && (shop == null || shop.balance < cost)) {
                player.displayClientMessage(
                    Component.translatable("tip.kinswathe.ability.not_enough_money", cost),
                    true
                );
                return;
            }
            UUID targetId = AimClient.findCopycatLearnTarget(player);
            if (targetId != null) {
                send(AbilityC2SPacket.ABILITY_COPYCAT_LEARN, targetId);
            } else {
                player.displayClientMessage(
                    Component.translatable("message.brinswathe.copycat.no_target", Tunable.COPYCAT_LEARN_RANGE.text()),
                    true
                );
            }
            return;
        }

        ResourceLocation roleId = copycat.copiedRoleLocation();
        if (roleId == null) return;

        if (ModRoles.ILLUSIONIST.identifier().equals(roleId)) {
            IllusionistComponent component = IllusionistComponent.KEY.get(player);
            UUID next = component != null && !component.cloneEntityIds.isEmpty()
                ? getNextControlTarget(component)
                : null;
            send(AbilityC2SPacket.ABILITY_COPYCAT_USE, next);
            return;
        }
        if (ModRoles.PUPPETEER.identifier().equals(roleId)) {
            PuppeteerControlComponent component = PuppeteerControlComponent.KEY.get(player);
            if (component == null) return;
            if (component.isControlling()) {
                send(AbilityC2SPacket.ABILITY_COPYCAT_USE, null);
            } else if (!component.storedPuppets.isEmpty()) {
                Minecraft.getInstance().setScreen(new LimitedInventoryScreen(player));
            } else {
                sendIfPresent(AbilityC2SPacket.ABILITY_COPYCAT_USE, AimClient.findPlayerBodyInCrosshair(player));
            }
            return;
        }
        if (Copycat.usesInventorySelection(roleId, player)) {
            if (!copycat.isAwaitingFinish()) {
                Minecraft.getInstance().setScreen(new LimitedInventoryScreen(player));
            }
            return;
        }
        if (WatheRoles.VIGILANTE.identifier().equals(roleId) || Copycat.DETECTIVE_ID.equals(roleId)) {
            sendIfPresent(AbilityC2SPacket.ABILITY_COPYCAT_USE, AimClient.findPlayerInCrosshair(player));
            return;
        }
        if (NoelleAccess.NOISEMAKER_ID.equals(roleId)) {
            sendIfPresent(AbilityC2SPacket.ABILITY_COPYCAT_USE, AimClient.findAimedAnyPlayer(player));
            return;
        }
        if (ModRoles.GRAPPLER.identifier().equals(roleId)) {
            UUID targetId = AimClient.findGrapplerTarget(player);
            if (targetId != null) {
                send(AbilityC2SPacket.ABILITY_COPYCAT_USE, targetId);
            } else {
                player.displayClientMessage(
                    Component.translatable("message.brinswathe.grappler.no_target", Tunable.GRAPPLER_HOOK_RANGE.intValue()),
                    true
                );
            }
            return;
        }
        if (ModRoles.WATCHMAN.identifier().equals(roleId)) {
            sendIfPresent(AbilityC2SPacket.ABILITY_COPYCAT_USE, AimClient.findWatchmanTarget(player));
            return;
        }
        if (ModRoles.LAODA.identifier().equals(roleId)) {
            UUID targetId = AimClient.findLaodaElbowTarget(player);
            if (targetId != null) {
                send(AbilityC2SPacket.ABILITY_COPYCAT_USE, targetId);
            } else {
                player.displayClientMessage(
                    Component.translatable("message.brinswathe.laoda.no_target", Tunable.LAODA_ELBOW_RANGE.text()),
                    true
                );
            }
            return;
        }
        if (ModRoles.ARCHIVIST.identifier().equals(roleId)) {
            PlayerBodyEntity corpse = AimClient.getInspectableBodyInCrosshair(player);
            if (corpse != null) send(AbilityC2SPacket.ABILITY_COPYCAT_USE, corpse.getUUID());
            return;
        }
        if (ModRoles.PRIEST.identifier().equals(roleId)) {
            PlayerBodyEntity corpse = AimClient.getPriestBodyInCrosshair(player);
            if (corpse != null) {
                send(AbilityC2SPacket.ABILITY_COPYCAT_USE, corpse.getUUID());
            } else {
                player.displayClientMessage(
                    Component.translatable("message.brinswathe.priest.no_target", Tunable.PRIEST_REVIVE_RANGE.text()),
                    true
                );
            }
            return;
        }
        send(AbilityC2SPacket.ABILITY_COPYCAT_USE, null);
    }

    @Nullable
    private static UUID getNextControlTarget(IllusionistComponent component) {
        if (component.cloneEntityIds.isEmpty()) return null;
        if (component.controlledCloneId == null) return component.cloneEntityIds.getFirst();
        int index = component.cloneEntityIds.indexOf(component.controlledCloneId);
        if (index < 0 || index == component.cloneEntityIds.size() - 1) return null;
        return component.cloneEntityIds.get(index + 1);
    }
}
