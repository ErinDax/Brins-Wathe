package cn.erindax.brinswathe.client.ability;


import cn.erindax.brinswathe.client.BrinsWatheClient;
import cn.erindax.brinswathe.combat.Faction;
import cn.erindax.brinswathe.registry.ModRoles;
import cn.erindax.brinswathe.compat.NoelleAccess;
import cn.erindax.brinswathe.component.ArmsDealerComponent;
import cn.erindax.brinswathe.component.CopycatComponent;
import cn.erindax.brinswathe.component.CowboyComponent;
import cn.erindax.brinswathe.component.GamblerComponent;
import cn.erindax.brinswathe.component.GhostAttendantComponent;
import cn.erindax.brinswathe.component.IllusionistComponent;
import cn.erindax.brinswathe.component.InspectorComponent;
import cn.erindax.brinswathe.component.LiangziComponent;
import cn.erindax.brinswathe.component.MediumComponent;
import cn.erindax.brinswathe.component.MorticianComponent;
import cn.erindax.brinswathe.component.MuzzlerAbilityComponent;
import cn.erindax.brinswathe.component.PuppeteerControlComponent;
import cn.erindax.brinswathe.component.SniperComponent;
import cn.erindax.brinswathe.component.SpyComponent;
import cn.erindax.brinswathe.component.StalkerComponent;
import cn.erindax.brinswathe.component.SubverterComponent;
import cn.erindax.brinswathe.component.ValentinaComponent;
import cn.erindax.brinswathe.component.ZhuimuComponent;
import cn.erindax.brinswathe.config.ModConfig;
import cn.erindax.brinswathe.config.Tunable;
import cn.erindax.brinswathe.entity.ArchivistSealedCorpse;
import cn.erindax.brinswathe.role.Copycat;
import cn.erindax.brinswathe.role.MorphlingAccess;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.WatheRoles;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import dev.doctor4t.wathe.game.GameFunctions;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiFunction;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.BsXinQin.kinswathe.component.AbilityPlayerComponent;
import org.BsXinQin.kinswathe.component.GameSafeComponent;
import org.aussiebox.starexpress.StarryExpressRoles;
import org.aussiebox.starexpress.cca.AbilityComponent;

@Environment(EnvType.CLIENT)
public final class AbilityHudRenderer {
    @FunctionalInterface
    private interface RoleHudHandler {
        void render(GuiGraphics context, Font font, LocalPlayer player, AbilityPlayerComponent ability);
    }

    private static Map<Role, RoleHudHandler> roleHudHandlers;
    private static Map<Role, BiFunction<LocalPlayer, AbilityPlayerComponent, Integer>> cooldownProviders;

    private AbilityHudRenderer() {
    }

    public static void render(GuiGraphics context) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;

        GameWorldComponent gameWorld = GameWorldComponent.KEY.get(player.level());
        AbilityPlayerComponent ability = AbilityPlayerComponent.KEY.get(player);
        boolean hideReadyHud = GameSafeComponent.KEY.get(player.level()).isGameSafe
            && !ModRoles.ignoresOpeningSafeTime(gameWorld, player)
            && abilityCooldownTicks(player, gameWorld, ability) <= 0;
        Font font = Minecraft.getInstance().font;

        if (GhostAttendantComponent.isWraith(player)) {
            renderGhostAttendantWraithHud(context, font, player);
            return;
        }
        int morphTicks = MorphlingAccess.morphTicks(player);
        if (morphTicks > 0) {
            renderMorphlingDurationHud(context, font, morphTicks);
            return;
        }
        if (gameWorld.isRole(player, StarryExpressRoles.MUZZLER)) {
            renderMuzzlerAbilityHud(context, font, player);
            return;
        }
        if (NoelleAccess.isRole(gameWorld, player, NoelleAccess.CONDUCTOR_ID)) {
            renderConductorArmorHud(context, font, player);
            return;
        }
        if (hideReadyHud) return;

        Role role = gameWorld.getRole(player);
        if (role == null) return;
        RoleHudHandler handler = hudHandlers().get(role);
        if (handler != null) {
            handler.render(context, font, player, ability);
        }
    }

    private static int abilityCooldownTicks(
        LocalPlayer player,
        GameWorldComponent gameWorld,
        AbilityPlayerComponent ability
    ) {
        Role role = gameWorld.getRole(player);
        if (role != null) {
            BiFunction<LocalPlayer, AbilityPlayerComponent, Integer> provider = cooldownMap().get(role);
            if (provider != null) return provider.apply(player, ability);
        }
        return ability == null ? 0 : ability.cooldown;
    }

    private static Map<Role, BiFunction<LocalPlayer, AbilityPlayerComponent, Integer>> cooldownMap() {
        if (cooldownProviders == null) {
            cooldownProviders = Map.of(
                ModRoles.SNIPER, (player, ability) -> {
                    SniperComponent sniper = SniperComponent.KEY.get(player);
                    return sniper == null ? 0 : sniper.getCooldownTicks();
                },
                ModRoles.PUPPETEER, (player, ability) -> {
                    PuppeteerControlComponent puppeteer = PuppeteerControlComponent.KEY.get(player);
                    int craftCooldown = puppeteer == null ? 0 : puppeteer.craftCooldownTicks;
                    return Math.max(craftCooldown, ability == null ? 0 : ability.cooldown);
                },
                ModRoles.STALKER, (player, ability) -> {
                    StalkerComponent stalker = StalkerComponent.KEY.get(player);
                    return stalker == null ? 0 : stalker.cooldownTicks();
                },
                ModRoles.COPYCAT, (player, ability) -> {
                    CopycatComponent copycat = CopycatComponent.KEY.get(player);
                    return copycat == null ? 0 : copycat.cooldownTicks();
                }
            );
        }
        return cooldownProviders;
    }

    private static Map<Role, RoleHudHandler> hudHandlers() {
        if (roleHudHandlers == null) {
            roleHudHandlers = Map.ofEntries(
                Map.entry(ModRoles.PUPPETEER, (ctx, font, player, ability) -> {
                    PuppeteerControlComponent puppeteer = PuppeteerControlComponent.KEY.get(player);
                    if (puppeteer != null && puppeteer.isControlling()) {
                        renderPuppeteerControlHud(ctx, font, ModRoles.PUPPETEER.color(), puppeteer);
                    } else if (puppeteer != null && puppeteer.craftCooldownTicks > 0) {
                        renderConfiguredRoleAbilityHud(ctx, font, puppeteer.craftCooldownTicks, player, "puppeteer", ModRoles.PUPPETEER.color());
                    } else {
                        renderConfiguredRoleAbilityHud(ctx, font, ability, player, "puppeteer", ModRoles.PUPPETEER.color());
                    }
                }),
                Map.entry(ModRoles.SNIPER, (ctx, font, player, ability) -> {
                    SniperComponent comp = SniperComponent.KEY.get(player);
                    if (comp != null && comp.isAiming()) {
                        renderSniperAimHud(ctx, font, ModRoles.SNIPER.color());
                    } else if (comp != null) {
                        int needed = comp.getTasksRequired(ModConfig.sniperTasksToReset());
                        if (needed > 0 && comp.isRecoveringByTasks()) {
                            renderSniperTaskHud(ctx, font, ModRoles.SNIPER.color(), comp.getTasksSinceReset(), needed);
                        } else {
                            renderConfiguredRoleAbilityHud(ctx, font, comp.getCooldownTicks(), player, "sniper", ModRoles.SNIPER.color());
                        }
                    }
                }),
                Map.entry(ModRoles.TRAPPER, configured("beast_trapper", ModRoles.TRAPPER, true)),
                Map.entry(ModRoles.WATCHMAN, configured("watchman", ModRoles.WATCHMAN, true)),
                Map.entry(ModRoles.NIGHTMARE, configured("nightmare", ModRoles.NIGHTMARE, true)),
                Map.entry(ModRoles.ILLUSIONIST, (ctx, font, player, ability) -> {
                    IllusionistComponent comp = IllusionistComponent.KEY.get(player);
                    if (comp != null && !comp.cloneEntityIds.isEmpty()) {
                        renderIllusionistControlHud(ctx, font, ModRoles.ILLUSIONIST.color(), comp);
                    } else {
                        renderConfiguredRoleAbilityHud(ctx, font, ability, player, "illusionist", ModRoles.ILLUSIONIST.color());
                    }
                }),
                Map.entry(ModRoles.ARCHIVIST, (ctx, font, player, ability) -> {
                    renderConfiguredRoleAbilityHud(ctx, font, ability, player, "archivist", ModRoles.ARCHIVIST.color());
                    renderArchivistCorpseInfo(ctx, font, player);
                }),
                Map.entry(ModRoles.GAMBLER, (ctx, font, player, ability) -> {
                    GamblerComponent gambler = GamblerComponent.KEY.get(player);
                    if (gambler == null || gambler.betTarget() == null) {
                        renderConfiguredRoleAbilityHud(ctx, font, ability, player, "gambler", ModRoles.GAMBLER.color());
                    } else {
                        drawBottomRight(ctx, font, Component.translatable("tip.brinswathe.gambler.bet", gambler.betName()), ModRoles.GAMBLER.color());
                    }
                }),
                Map.entry(ModRoles.CONSPIRATOR, configured("conspirator", ModRoles.CONSPIRATOR, false)),
                Map.entry(ModRoles.ZHANGSHI, configured("zhangshi", ModRoles.ZHANGSHI, true)),
                Map.entry(ModRoles.MEDIUM, (ctx, font, player, ability) -> {
                    MediumComponent medium = MediumComponent.KEY.get(player);
                    if (medium != null && medium.channelTicks > 0) {
                        renderMediumChannelHud(ctx, font, ModRoles.MEDIUM.color(), medium);
                    } else {
                        renderConfiguredRoleAbilityHud(ctx, font, ability, player, "medium", ModRoles.MEDIUM.color());
                    }
                }),
                Map.entry(ModRoles.STALKER, (ctx, font, player, ability) -> renderStalkerHud(ctx, font, player, ModRoles.STALKER.color())),
                Map.entry(ModRoles.MORTICIAN, (ctx, font, player, ability) -> {
                    MorticianComponent mortician = MorticianComponent.KEY.get(player);
                    if (mortician != null && mortician.isDisguised()) {
                        if (mortician.forcedEndTicks() > 0) {
                            drawBottomRight(
                                ctx,
                                font,
                                Component.translatable("tip.brinswathe.mortician.forced_end", (mortician.forcedEndTicks() + 19) / 20),
                                ModRoles.MORTICIAN.color()
                            );
                        }
                    } else {
                        renderConfiguredRoleAbilityHud(ctx, font, ability, player, "mortician", ModRoles.MORTICIAN.color(), false);
                    }
                }),
                Map.entry(ModRoles.COWBOY, (ctx, font, player, ability) -> {
                    CowboyComponent cowboy = CowboyComponent.KEY.get(player);
                    if (cowboy != null && !cowboy.duelUsed()) {
                        renderConfiguredRoleAbilityHud(ctx, font, 0, player, "cowboy", ModRoles.COWBOY.color(), true);
                    }
                }),
                Map.entry(ModRoles.VALENTINA, (ctx, font, player, ability) -> {
                    ValentinaComponent valentina = ValentinaComponent.KEY.get(player);
                    if (valentina != null) renderValentinaHud(ctx, font, ModRoles.VALENTINA.color(), valentina);
                }),
                Map.entry(ModRoles.SUBVERTER, (ctx, font, player, ability) -> {
                    SubverterComponent subverter = SubverterComponent.KEY.get(player);
                    if (subverter != null) renderSubverterHud(ctx, font, ModRoles.SUBVERTER.color(), subverter);
                }),
                Map.entry(ModRoles.INSPECTOR, (ctx, font, player, ability) -> {
                    InspectorComponent inspector = InspectorComponent.KEY.get(player);
                    if (inspector != null && !inspector.used()) {
                        renderConfiguredRoleAbilityHud(ctx, font, 0, player, "inspector", ModRoles.INSPECTOR.color(), true);
                    }
                }),
                Map.entry(ModRoles.ZHUIMU, (ctx, font, player, ability) -> {
                    ZhuimuComponent zhuimu = ZhuimuComponent.KEY.get(player);
                    if (zhuimu != null && !zhuimu.used()) {
                        renderConfiguredRoleAbilityHud(ctx, font, 0, player, "zhuimu", ModRoles.ZHUIMU.color(), true);
                    }
                }),
                Map.entry(ModRoles.SPY, (ctx, font, player, ability) -> {
                    SpyComponent spy = SpyComponent.KEY.get(player);
                    if (spy != null && spy.required() > 0 && GameFunctions.isPlayerAliveAndSurvival(player)) {
                        renderSpyHud(ctx, font, ModRoles.SPY.color(), ability, spy);
                    }
                }),
                Map.entry(ModRoles.GRAPPLER, configured("grappler", ModRoles.GRAPPLER, true)),
                Map.entry(ModRoles.HALF_SPIRIT, configured("half_spirit", ModRoles.HALF_SPIRIT, true)),
                Map.entry(ModRoles.ICE_MAGE, configured("ice_mage", ModRoles.ICE_MAGE, true)),
                Map.entry(ModRoles.LAODA, configured("laoda", ModRoles.LAODA, true)),
                Map.entry(ModRoles.TOUR_GUIDE, configured("tour_guide", ModRoles.TOUR_GUIDE, true)),
                Map.entry(ModRoles.PRIEST, configured("priest", ModRoles.PRIEST, true)),
                Map.entry(ModRoles.LIANGZI, (ctx, font, player, ability) -> renderLiangziHud(ctx, font, player)),
                Map.entry(ModRoles.ARMS_DEALER, AbilityHudRenderer::renderArmsDealerHud),
                Map.entry(ModRoles.COPYCAT, (ctx, font, player, ability) -> renderCopycatHud(ctx, font, player)),
                Map.entry(WatheRoles.VIGILANTE, configured("vigilante", WatheRoles.VIGILANTE, true))
            );
        }
        return roleHudHandlers;
    }

    private static RoleHudHandler configured(String roleId, Role role, boolean showReadyPrompt) {
        return (ctx, font, player, ability) ->
            renderConfiguredRoleAbilityHud(ctx, font, ability, player, roleId, role.color(), showReadyPrompt);
    }

    private static Component abilityKeyLabel() {
        KeyMapping abilityBind = BrinsWatheClient.getAbilityBind();
        return abilityBind == null ? Component.literal("G") : abilityBind.getTranslatedKeyMessage();
    }

    private static void drawBottomRight(GuiGraphics context, Font font, Component line, int color) {
        int y = context.guiHeight() - font.lineHeight - 2;
        context.drawString(font, line, context.guiWidth() - font.width(line) - 2, y, color);
    }

    private static void renderPuppeteerControlHud(
        GuiGraphics context,
        Font font,
        int color,
        PuppeteerControlComponent component
    ) {
        String tipKey = component.canRecall()
            ? "tip.brinswathe.puppeteer.controlling"
            : component.selfDestructArmed
                ? "tip.brinswathe.puppeteer.detonate"
                : "tip.brinswathe.puppeteer.destroy";
        Component line = Component.translatable(tipKey, abilityKeyLabel(), (component.puppetTicks + 19) / 20);
        context.drawString(font, line, (context.guiWidth() - font.width(line)) / 2, context.guiHeight() - 68, color);
    }

    private static void renderMediumChannelHud(GuiGraphics context, Font font, int color, MediumComponent component) {
        Component line = Component.translatable("tip.brinswathe.medium.channelling", (component.channelTicks + 19) / 20);
        context.drawString(font, line, (context.guiWidth() - font.width(line)) / 2, context.guiHeight() - 68, color);
    }

    private static void renderIllusionistControlHud(
        GuiGraphics context,
        Font font,
        int color,
        IllusionistComponent component
    ) {
        String controlKey = "tip.brinswathe.illusionist.control.body";
        if (component.controlledCloneId != null) {
            var direction = component.cloneDirections.get(component.controlledCloneId);
            controlKey = direction != null && direction.x < 0.0D
                ? "tip.brinswathe.illusionist.control.west"
                : "tip.brinswathe.illusionist.control.east";
        }
        Component line = Component.translatable(
            "tip.brinswathe.illusionist.switch_control",
            abilityKeyLabel(),
            Component.translatable(controlKey)
        );
        context.drawString(font, line, (context.guiWidth() - font.width(line)) / 2, context.guiHeight() - 68, color);
    }

    private static void renderSniperAimHud(GuiGraphics context, Font font, int color) {
        int width = context.guiWidth();
        int height = context.guiHeight();
        int scopeWidth = Math.min(width, height);
        int scopeLeft = (width - scopeWidth) / 2;
        int scopeRight = scopeLeft + scopeWidth;
        int centerX = width / 2;
        int centerY = height / 2;
        context.fill(0, 0, scopeLeft, height, 0xB8000000);
        context.fill(scopeRight, 0, width, height, 0xB8000000);
        context.fill(centerX - 52, centerY, centerX - 8, centerY + 1, 0xCCAA2222);
        context.fill(centerX + 8, centerY, centerX + 52, centerY + 1, 0xCCAA2222);
        context.fill(centerX, centerY - 52, centerX + 1, centerY - 8, 0xCCAA2222);
        context.fill(centerX, centerY + 8, centerX + 1, centerY + 52, 0xCCAA2222);
        Component line = Component.translatable("tip.brinswathe.sniper.aiming", abilityKeyLabel());
        context.drawString(font, line, (width - font.width(line)) / 2, height - font.lineHeight - 2, color);
    }

    private static void renderArchivistCorpseInfo(GuiGraphics context, Font font, LocalPlayer player) {
        PlayerBodyEntity body = AimClient.getInspectableBodyInCrosshair(player);
        if (body == null || !((ArchivistSealedCorpse) body).brin$isBodymakerForged()) return;
        Component line = Component.translatable("tip.brinswathe.archivist.no_record");
        context.drawString(font, line, (context.guiWidth() - font.width(line)) / 2, context.guiHeight() / 2 + 12, 0xFFFF4444);
    }

    private static void renderSniperTaskHud(GuiGraphics context, Font font, int color, int done, int needed) {
        drawBottomRight(context, font, Component.translatable("tip.brinswathe.sniper.tasks", done, needed), color);
    }

    private static void renderLiangziHud(GuiGraphics context, Font font, LocalPlayer player) {
        if (!GameFunctions.isPlayerAliveAndSurvival(player)) return;
        LiangziComponent comp = LiangziComponent.KEY.get(player);
        if (comp == null) return;
        Component line;
        if (comp.isImmunityUsed()) {
            line = comp.effectiveWidthSteps() > 0
                ? Component.translatable(
                    "tip.brinswathe.liangzi.inflated_used",
                    String.format(Locale.ROOT, "%.1f", comp.extraWidthPx())
                )
                : Component.translatable("tip.brinswathe.liangzi.used");
        } else {
            int immunityPercent = comp.immunityPercent();
            line = comp.effectiveWidthSteps() > 0
                ? Component.translatable(
                    "tip.brinswathe.liangzi.inflated",
                    String.format(Locale.ROOT, "%.1f", comp.extraWidthPx()),
                    immunityPercent
                )
                : Component.translatable("tip.brinswathe.liangzi.normal", immunityPercent);
        }
        drawBottomRight(context, font, line, ModRoles.LIANGZI.color());
    }

    private static void renderArmsDealerHud(
        GuiGraphics context,
        Font font,
        LocalPlayer player,
        AbilityPlayerComponent ability
    ) {
        if (!GameFunctions.isPlayerAliveAndSurvival(player)) return;
        ArmsDealerComponent comp = ArmsDealerComponent.KEY.get(player);
        if (comp != null && comp.isTrading()) {
            drawBottomRight(
                context,
                font,
                Component.translatable("tip.brinswathe.arms_dealer.trading", (comp.tradeTicks() + 19) / 20),
                ModRoles.ARMS_DEALER.color()
            );
            return;
        }
        renderConfiguredRoleAbilityHud(context, font, ability, player, "arms_dealer", ModRoles.ARMS_DEALER.color());
    }

    private static void renderCopycatHud(GuiGraphics context, Font font, LocalPlayer player) {
        if (!GameFunctions.isPlayerAliveAndSurvival(player)) return;
        CopycatComponent copycat = CopycatComponent.KEY.get(player);
        if (copycat == null) return;
        int color = ModRoles.COPYCAT.color();
        SniperComponent sniper = SniperComponent.KEY.get(player);
        if (sniper != null && sniper.isAiming()) {
            renderSniperAimHud(context, font, color);
            return;
        }
        PuppeteerControlComponent puppeteer = PuppeteerControlComponent.KEY.get(player);
        if (puppeteer != null && puppeteer.isControlling()) {
            renderPuppeteerControlHud(context, font, color, puppeteer);
            return;
        }
        IllusionistComponent illusionist = IllusionistComponent.KEY.get(player);
        if (illusionist != null && !illusionist.cloneEntityIds.isEmpty()) {
            renderIllusionistControlHud(context, font, color, illusionist);
            return;
        }
        MediumComponent medium = MediumComponent.KEY.get(player);
        if (medium != null && medium.channelTicks > 0) {
            renderMediumChannelHud(context, font, color, medium);
            return;
        }
        StalkerComponent stalker = StalkerComponent.KEY.get(player);
        if (stalker != null && stalker.hasActiveCamera()) {
            renderStalkerHud(context, font, player, color);
            return;
        }
        MuzzlerAbilityComponent muzzler = MuzzlerAbilityComponent.KEY.get(player.level());
        if (muzzler != null && muzzler.ticksOf(player) > 0) {
            drawBottomRight(
                context,
                font,
                Component.translatable("tip.brinswathe.muzzler.duration", (muzzler.ticksOf(player) + 19) / 20),
                color
            );
            return;
        }
        MorticianComponent mortician = MorticianComponent.KEY.get(player);
        if (mortician != null && mortician.isDisguised()) {
            if (mortician.forcedEndTicks() > 0) {
                drawBottomRight(
                    context,
                    font,
                    Component.translatable("tip.brinswathe.mortician.forced_end", (mortician.forcedEndTicks() + 19) / 20),
                    color
                );
            }
            return;
        }

        Component line;
        if (copycat.cooldownTicks() > 0) {
            line = Component.translatable("tip.brinswathe.copycat.cooldown", (copycat.cooldownTicks() + 19) / 20);
        } else {
            Component keyName = abilityKeyLabel();
            Role copied = copycat.copiedRole();
            if (copied == null) {
                int cost = ModConfig.skillCost("copycat");
                PlayerShopComponent shop = PlayerShopComponent.KEY.get(player);
                int balance = shop == null ? 0 : shop.balance;
                line = cost > 0 && balance < cost
                    ? Component.translatable("tip.kinswathe.ability.not_enough_money", cost)
                    : Component.translatable("tip.brinswathe.copycat.ready", keyName, cost);
            } else if (Copycat.usesInventorySelection(copied.identifier(), player)) {
                line = Component.translatable("tip.brinswathe.copycat.copied_inventory");
            } else {
                line = Component.translatable("tip.brinswathe.copycat.copied", keyName);
            }
        }
        drawBottomRight(context, font, line, color);
    }

    private static void renderGhostAttendantWraithHud(GuiGraphics context, Font font, LocalPlayer player) {
        GhostAttendantComponent comp = GhostAttendantComponent.KEY.get(player);
        if (comp == null) return;
        int color = ModRoles.GHOST_ATTENDANT.color();
        Component possessLine = comp.isPossessing()
            ? Component.translatable("tip.brinswathe.ghost_attendant.possessing", (comp.possessTicks() + 19) / 20)
            : comp.possessCooldownTicks() > 0
                ? Component.translatable("tip.brinswathe.ghost_attendant.possess_cooldown", (comp.possessCooldownTicks() + 19) / 20)
                : Component.translatable("tip.brinswathe.ghost_attendant.possess_ready");
        Component xrayLine = comp.xrayTicks() > 0
            ? Component.translatable("tip.brinswathe.ghost_attendant.xray_active", (comp.xrayTicks() + 19) / 20)
            : comp.xrayCooldownTicks() > 0
                ? Component.translatable("tip.brinswathe.ghost_attendant.xray_cooldown", (comp.xrayCooldownTicks() + 19) / 20)
                : Component.translatable("tip.brinswathe.ghost_attendant.xray_ready", abilityKeyLabel());

        int bottomY = context.guiHeight() - font.lineHeight - 2;
        int topY = bottomY - font.lineHeight - 2;
        context.drawString(font, possessLine, context.guiWidth() - font.width(possessLine) - 2, topY, color);
        context.drawString(font, xrayLine, context.guiWidth() - font.width(xrayLine) - 2, bottomY, color);
    }

    private static void renderStalkerHud(GuiGraphics context, Font font, LocalPlayer player, int color) {
        if (!GameFunctions.isPlayerAliveAndSurvival(player)) return;
        StalkerComponent comp = StalkerComponent.KEY.get(player);
        if (comp == null) return;
        Component keyName = abilityKeyLabel();
        Component line = comp.isWatching()
            ? Component.translatable("tip.brinswathe.stalker.watching", (comp.monitorRemainingTicks() + 19) / 20, keyName)
            : comp.hasActiveCamera()
                ? Component.translatable("tip.brinswathe.stalker.ready", keyName, (comp.monitorRemainingTicks() + 19) / 20)
                : Component.translatable("tip.brinswathe.stalker.no_camera");
        drawBottomRight(context, font, line, color);
    }

    private static void renderValentinaHud(GuiGraphics context, Font font, int color, ValentinaComponent component) {
        Component line = component.instinctTicks() > 0
            ? Component.translatable("tip.brinswathe.valentina.instinct", (component.instinctTicks() + 19) / 20)
            : component.canForesee()
                ? Component.translatable(
                    "tip.brinswathe.valentina.ready",
                    component.eyes(),
                    Tunable.VALENTINA_MAX_EYES.intValue(),
                    abilityKeyLabel()
                )
                : Component.translatable(
                    "tip.brinswathe.valentina.charging",
                    component.eyes(),
                    Tunable.VALENTINA_MAX_EYES.intValue(),
                    component.taskProgress(),
                    Tunable.VALENTINA_TASKS_PER_EYE.intValue()
                );
        drawBottomRight(context, font, line, color);
    }

    private static void renderSubverterHud(GuiGraphics context, Font font, int color, SubverterComponent component) {
        Component line;
        if (component.isPending()) {
            line = Component.translatable(
                "tip.brinswathe.subverter.pending",
                abilityKeyLabel(),
                (component.deadlineTicks() + 19) / 20
            );
        } else if (component.side() == Faction.KILLER) {
            line = Component.translatable("tip.brinswathe.subverter.killer_side");
        } else if (component.side() == Faction.CIVILIAN) {
            line = Component.translatable("tip.brinswathe.subverter.civilian_side");
        } else {
            return;
        }
        drawBottomRight(context, font, line, color);
    }

    private static void renderSpyHud(
        GuiGraphics context,
        Font font,
        int color,
        AbilityPlayerComponent ability,
        SpyComponent component
    ) {
        Component line = ability != null && ability.cooldown > 0
            ? Component.translatable(
                "tip.brinswathe.spy.cooldown",
                (ability.cooldown + 19) / 20,
                component.correct(),
                component.required(),
                component.wrong(),
                Tunable.SPY_MAX_WRONG_GUESSES.intValue()
            )
            : Component.translatable(
                "tip.brinswathe.spy.ready",
                abilityKeyLabel(),
                component.correct(),
                component.required(),
                component.wrong(),
                Tunable.SPY_MAX_WRONG_GUESSES.intValue()
            );
        drawBottomRight(context, font, line, color);
    }

    private static void renderConfiguredRoleAbilityHud(
        GuiGraphics context,
        Font font,
        AbilityPlayerComponent ability,
        LocalPlayer player,
        String roleId,
        int color
    ) {
        renderConfiguredRoleAbilityHud(context, font, ability, player, roleId, color, true);
    }

    private static void renderConfiguredRoleAbilityHud(
        GuiGraphics context,
        Font font,
        AbilityPlayerComponent ability,
        LocalPlayer player,
        String roleId,
        int color,
        boolean showReadyPrompt
    ) {
        renderConfiguredRoleAbilityHud(
            context,
            font,
            ability == null ? 0 : ability.cooldown,
            player,
            roleId,
            color,
            showReadyPrompt
        );
    }

    private static void renderConfiguredRoleAbilityHud(
        GuiGraphics context,
        Font font,
        int cooldownTicks,
        LocalPlayer player,
        String roleId,
        int color
    ) {
        renderConfiguredRoleAbilityHud(context, font, cooldownTicks, player, roleId, color, true);
    }

    private static void renderConfiguredRoleAbilityHud(
        GuiGraphics context,
        Font font,
        int cooldownTicks,
        LocalPlayer player,
        String roleId,
        int color,
        boolean showReadyPrompt
    ) {
        PlayerShopComponent shop = PlayerShopComponent.KEY.get(player);
        renderRoleAbilityHud(
            context,
            font,
            cooldownTicks,
            color,
            shop == null ? 0 : shop.balance,
            ModConfig.skillCost(roleId),
            showReadyPrompt
        );
    }

    private static void renderConductorArmorHud(GuiGraphics context, Font font, LocalPlayer player) {
        int armor = NoelleAccess.bartenderArmor(player);
        int cooldown = NoelleAccess.noelleAbilityCooldown(player);
        PlayerShopComponent shop = PlayerShopComponent.KEY.get(player);
        int balance = shop == null ? 0 : shop.balance;
        int cost = Tunable.CONDUCTOR_ARMOR_COST.intValue();
        Component line = balance < cost
            ? Component.translatable("tip.brinswathe.conductor.not_enough_money", cost)
            : cooldown > 0
                ? Component.translatable("tip.kinswathe.cooldown", cooldown / 20)
                : Component.translatable("tip.brinswathe.conductor.buy_armor", abilityKeyLabel(), cost);
        if (armor > 0) {
            line = Component.translatable("tip.brinswathe.conductor.with_armor", armor, line);
        }
        drawBottomRight(context, font, line, armor > 0 ? 0x00FFFF : 0xFFCD54);
    }

    private static void renderMorphlingDurationHud(GuiGraphics context, Font font, int morphTicks) {
        Role morphling = NoelleAccess.findRole(NoelleAccess.MORPHLING_ID);
        drawBottomRight(
            context,
            font,
            Component.translatable("tip.brinswathe.morphling.duration", (morphTicks + 19) / 20),
            morphling == null ? 0xFFFFFF : morphling.color()
        );
    }

    private static void renderMuzzlerAbilityHud(GuiGraphics context, Font font, LocalPlayer player) {
        MuzzlerAbilityComponent muzzler = MuzzlerAbilityComponent.KEY.get(player.level());
        AbilityComponent starryAbility = AbilityComponent.KEY.get(player);
        PlayerShopComponent shop = PlayerShopComponent.KEY.get(player);
        int activeTicks = muzzler == null ? 0 : muzzler.ticksOf(player);
        if (activeTicks > 0) {
            drawBottomRight(
                context,
                font,
                Component.translatable("tip.brinswathe.muzzler.duration", (activeTicks + 19) / 20),
                StarryExpressRoles.MUZZLER.color()
            );
            return;
        }
        renderRoleAbilityHud(
            context,
            font,
            starryAbility == null ? 0 : starryAbility.cooldown,
            StarryExpressRoles.MUZZLER.color(),
            shop == null ? 0 : shop.balance,
            Tunable.MUZZLER_SILENCE_COST.intValue(),
            true
        );
    }

    private static void renderRoleAbilityHud(
        GuiGraphics context,
        Font font,
        int cooldownTicks,
        int color,
        int balance,
        int requiredMoney,
        boolean showReadyPrompt
    ) {
        Component line;
        if (balance < requiredMoney) {
            line = Component.translatable("tip.kinswathe.ability.not_enough_money", requiredMoney);
        } else if (cooldownTicks > 0) {
            line = Component.translatable("tip.kinswathe.cooldown", cooldownTicks / 20);
        } else {
            if (!showReadyPrompt) return;
            line = Component.translatable("tip.kinswathe.ability.can_use", abilityKeyLabel());
        }
        drawBottomRight(context, font, line, color);
    }
}
