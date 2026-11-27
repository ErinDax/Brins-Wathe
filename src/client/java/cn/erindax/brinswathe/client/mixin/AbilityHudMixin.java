package cn.erindax.brinswathe.client.mixin;

import cn.erindax.brinswathe.Faction;
import cn.erindax.brinswathe.role.MorphlingAccess;
import cn.erindax.brinswathe.NoelleAccess;
import cn.erindax.brinswathe.ModRoles;
import cn.erindax.brinswathe.client.AimClient;
import cn.erindax.brinswathe.client.BrinsWatheClient;
import cn.erindax.brinswathe.client.RoleLabels;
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

import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.WatheRoles;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import dev.doctor4t.wathe.game.GameFunctions;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import org.BsXinQin.kinswathe.component.AbilityPlayerComponent;
import org.BsXinQin.kinswathe.component.GameSafeComponent;
import org.aussiebox.starexpress.StarryExpressRoles;
import org.aussiebox.starexpress.cca.AbilityComponent;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class AbilityHudMixin {

    @Shadow
    @Nullable
    private Component title;
    @Shadow
    @Nullable
    private Component subtitle;
    @Shadow
    private int titleTime;
    @Shadow
    private int titleFadeInTime;
    @Shadow
    private int titleStayTime;
    @Shadow
    private int titleFadeOutTime;

    @Shadow
    public abstract Font getFont();

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V", at = @At("TAIL"))
    private void brinOnRenderHud(GuiGraphics context, DeltaTracker tickCounter, CallbackInfo ci) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;

        GameWorldComponent gameWorld = GameWorldComponent.KEY.get(player.level());
        AbilityPlayerComponent ability = AbilityPlayerComponent.KEY.get(player);
        boolean hideReadyHud = GameSafeComponent.KEY.get(player.level()).isGameSafe
            && !ModRoles.ignoresOpeningSafeTime(gameWorld, player)
            && brinAbilityCooldownTicks(player, gameWorld, ability) <= 0;
        Font font = Minecraft.getInstance().font;
        if (GhostAttendantComponent.isWraith(player)) {
            renderGhostAttendantWraithHud(context, font, player);
            brinRenderBlindnessOverlay(context, tickCounter);
            return;
        }
        int morphTicks = MorphlingAccess.morphTicks(player);
        if (morphTicks > 0) {
            renderMorphlingDurationHud(context, font, morphTicks);
            if (hideReadyHud) brinRenderBlindnessOverlay(context, tickCounter);
            return;
        }
        if (gameWorld.isRole(player, StarryExpressRoles.MUZZLER)) {
            renderMuzzlerAbilityHud(context, font, player);
            if (hideReadyHud) brinRenderBlindnessOverlay(context, tickCounter);
            return;
        }
        if (NoelleAccess.isRole(gameWorld, player, NoelleAccess.CONDUCTOR_ID)) {
            renderConductorArmorHud(context, font, player);
            if (hideReadyHud) brinRenderBlindnessOverlay(context, tickCounter);
            return;
        }
        if (hideReadyHud) {
            brinRenderBlindnessOverlay(context, tickCounter);
            return;
        }

        if (gameWorld.isRole(player, ModRoles.PUPPETEER)) {
            PuppeteerControlComponent puppeteer = PuppeteerControlComponent.KEY.get(player);
            if (puppeteer != null && puppeteer.isControlling()) {
                renderPuppeteerControlHud(context, font, ModRoles.PUPPETEER.color(), puppeteer);
            } else if (puppeteer != null && puppeteer.craftCooldownTicks > 0) {
                renderConfiguredRoleAbilityHud(
                    context,
                    font,
                    puppeteer.craftCooldownTicks,
                    player,
                    "puppeteer",
                    ModRoles.PUPPETEER.color()
                );
            } else {
                renderConfiguredRoleAbilityHud(context, font, ability, player, "puppeteer", ModRoles.PUPPETEER.color());
            }
        } else if (gameWorld.isRole(player, ModRoles.SNIPER)) {
            SniperComponent component = SniperComponent.KEY.get(player);
            if (component != null && component.isAiming()) {
                renderSniperAimHud(context, font, ModRoles.SNIPER.color());
            } else if (component != null) {
                int tasksNeeded = component.getTasksRequired(ModConfig.sniperTasksToReset());
                if (tasksNeeded > 0 && component.isRecoveringByTasks()) {
                    renderSniperTaskHud(
                        context,
                        font,
                        ModRoles.SNIPER.color(),
                        component.getTasksSinceReset(),
                        tasksNeeded
                    );
                } else {
                    renderConfiguredRoleAbilityHud(
                        context,
                        font,
                        component.getCooldownTicks(),
                        player,
                        "sniper",
                        ModRoles.SNIPER.color()
                    );
                }
            }
        } else if (gameWorld.isRole(player, ModRoles.TRAPPER)) {
            renderConfiguredRoleAbilityHud(context, font, ability, player, "beast_trapper", ModRoles.TRAPPER.color());
        } else if (gameWorld.isRole(player, ModRoles.WATCHMAN)) {
            renderConfiguredRoleAbilityHud(context, font, ability, player, "watchman", ModRoles.WATCHMAN.color());
        } else if (gameWorld.isRole(player, ModRoles.NIGHTMARE)) {
            renderConfiguredRoleAbilityHud(context, font, ability, player, "nightmare", ModRoles.NIGHTMARE.color());
        } else if (gameWorld.isRole(player, ModRoles.ILLUSIONIST)) {
            IllusionistComponent component = IllusionistComponent.KEY.get(player);
            if (component != null && !component.cloneEntityIds.isEmpty()) {
                renderIllusionistControlHud(context, font, ModRoles.ILLUSIONIST.color(), component);
            } else {
                renderConfiguredRoleAbilityHud(context, font, ability, player, "illusionist", ModRoles.ILLUSIONIST.color());
            }
        } else if (gameWorld.isRole(player, ModRoles.ARCHIVIST)) {
            renderConfiguredRoleAbilityHud(context, font, ability, player, "archivist", ModRoles.ARCHIVIST.color());
            renderArchivistCorpseInfo(context, font, player);
        } else if (gameWorld.isRole(player, ModRoles.GAMBLER)) {
            GamblerComponent gambler = GamblerComponent.KEY.get(player);
            if (gambler == null || gambler.betTarget() == null) {
                renderConfiguredRoleAbilityHud(context, font, ability, player, "gambler", ModRoles.GAMBLER.color());
            } else {
                Component line = Component.translatable("tip.brinswathe.gambler.bet", gambler.betName());
                int y = context.guiHeight() - font.lineHeight - 2;
                context.drawString(font, line, context.guiWidth() - font.width(line) - 2, y, ModRoles.GAMBLER.color());
            }
        } else if (gameWorld.isRole(player, ModRoles.CONSPIRATOR)) {
            renderConfiguredRoleAbilityHud(
                context,
                font,
                ability,
                player,
                "conspirator",
                ModRoles.CONSPIRATOR.color(),
                false
            );
        } else if (gameWorld.isRole(player, ModRoles.ZHANGSHI)) {
            renderConfiguredRoleAbilityHud(context, font, ability, player, "zhangshi", ModRoles.ZHANGSHI.color());
        } else if (gameWorld.isRole(player, ModRoles.MEDIUM)) {
            MediumComponent medium = MediumComponent.KEY.get(player);
            if (medium != null && medium.channelTicks > 0) {
                renderMediumChannelHud(context, font, ModRoles.MEDIUM.color(), medium);
            } else {
                renderConfiguredRoleAbilityHud(context, font, ability, player, "medium", ModRoles.MEDIUM.color());
            }
        } else if (gameWorld.isRole(player, ModRoles.STALKER)) {
            renderStalkerHud(context, font, player, ModRoles.STALKER.color());
        } else if (gameWorld.isRole(player, ModRoles.MORTICIAN)) {
            MorticianComponent mortician = MorticianComponent.KEY.get(player);
            if (mortician != null && mortician.isDisguised()) {
                if (mortician.forcedEndTicks() > 0) {
                    Component line = Component.translatable(
                        "tip.brinswathe.mortician.forced_end",
                        (mortician.forcedEndTicks() + 19) / 20
                    );
                    int y = context.guiHeight() - font.lineHeight - 2;
                    context.drawString(font, line, context.guiWidth() - font.width(line) - 2, y, ModRoles.MORTICIAN.color());
                }
            } else {
                renderConfiguredRoleAbilityHud(
                    context,
                    font,
                    ability,
                    player,
                    "mortician",
                    ModRoles.MORTICIAN.color(),
                    false
                );
            }
        } else if (gameWorld.isRole(player, ModRoles.COWBOY)) {
            CowboyComponent cowboy = CowboyComponent.KEY.get(player);
            if (cowboy != null && !cowboy.duelUsed()) {
                renderConfiguredRoleAbilityHud(
                    context,
                    font,
                    0,
                    player,
                    "cowboy",
                    ModRoles.COWBOY.color(),
                    true
                );
            }
        } else if (gameWorld.isRole(player, ModRoles.VALENTINA)) {
            ValentinaComponent valentina = ValentinaComponent.KEY.get(player);
            if (valentina != null) renderValentinaHud(context, font, ModRoles.VALENTINA.color(), valentina);
        } else if (gameWorld.isRole(player, ModRoles.SUBVERTER)) {
            SubverterComponent subverter = SubverterComponent.KEY.get(player);
            if (subverter != null) renderSubverterHud(context, font, ModRoles.SUBVERTER.color(), subverter);
        } else if (gameWorld.isRole(player, ModRoles.INSPECTOR)) {
            InspectorComponent inspector = InspectorComponent.KEY.get(player);
            if (inspector != null && !inspector.used()) {
                renderConfiguredRoleAbilityHud(
                    context,
                    font,
                    0,
                    player,
                    "inspector",
                    ModRoles.INSPECTOR.color(),
                    true
                );
            }
        } else if (gameWorld.isRole(player, ModRoles.ZHUIMU)) {
            ZhuimuComponent zhuimu = ZhuimuComponent.KEY.get(player);
            if (zhuimu != null && !zhuimu.used()) {
                renderConfiguredRoleAbilityHud(
                    context,
                    font,
                    0,
                    player,
                    "zhuimu",
                    ModRoles.ZHUIMU.color(),
                    true
                );
            }
        } else if (gameWorld.isRole(player, ModRoles.SPY)) {
            SpyComponent spy = SpyComponent.KEY.get(player);
            if (spy != null && spy.required() > 0 && GameFunctions.isPlayerAliveAndSurvival(player)) {
                renderSpyHud(context, font, ModRoles.SPY.color(), ability, spy);
            }
        } else if (gameWorld.isRole(player, ModRoles.GRAPPLER)) {
            renderConfiguredRoleAbilityHud(context, font, ability, player, "grappler", ModRoles.GRAPPLER.color());
        } else if (gameWorld.isRole(player, ModRoles.HALF_SPIRIT)) {
            renderConfiguredRoleAbilityHud(context, font, ability, player, "half_spirit", ModRoles.HALF_SPIRIT.color());
        } else if (gameWorld.isRole(player, ModRoles.ICE_MAGE)) {
            renderConfiguredRoleAbilityHud(context, font, ability, player, "ice_mage", ModRoles.ICE_MAGE.color());
        } else if (gameWorld.isRole(player, ModRoles.LAODA)) {
            renderConfiguredRoleAbilityHud(context, font, ability, player, "laoda", ModRoles.LAODA.color());
        } else if (gameWorld.isRole(player, ModRoles.PRIEST)) {
            renderConfiguredRoleAbilityHud(context, font, ability, player, "priest", ModRoles.PRIEST.color());
        } else if (gameWorld.isRole(player, ModRoles.LIANGZI)) {
            renderLiangziHud(context, font, player);
        } else if (gameWorld.isRole(player, ModRoles.ARMS_DEALER)) {
            renderArmsDealerHud(context, font, player);
        } else if (gameWorld.isRole(player, ModRoles.COPYCAT)) {
            renderCopycatHud(context, font, player);
        } else if (gameWorld.isRole(player, WatheRoles.VIGILANTE)) {
            renderConfiguredRoleAbilityHud(context, font, ability, player, "vigilante", WatheRoles.VIGILANTE.color());
        }
        brinRenderBlindnessOverlay(context, tickCounter);
    }

    private int brinAbilityCooldownTicks(LocalPlayer player, GameWorldComponent gameWorld,
                                         AbilityPlayerComponent ability) {
        if (gameWorld.isRole(player, ModRoles.SNIPER)) {
            SniperComponent sniper = SniperComponent.KEY.get(player);
            return sniper == null ? 0 : sniper.getCooldownTicks();
        }
        if (gameWorld.isRole(player, ModRoles.PUPPETEER)) {
            PuppeteerControlComponent puppeteer = PuppeteerControlComponent.KEY.get(player);
            int craftCooldown = puppeteer == null ? 0 : puppeteer.craftCooldownTicks;
            return Math.max(craftCooldown, ability == null ? 0 : ability.cooldown);
        }
        if (gameWorld.isRole(player, ModRoles.STALKER)) {
            StalkerComponent stalker = StalkerComponent.KEY.get(player);
            return stalker == null ? 0 : stalker.cooldownTicks();
        }
        if (gameWorld.isRole(player, ModRoles.COPYCAT)) {
            CopycatComponent copycat = CopycatComponent.KEY.get(player);
            return copycat == null ? 0 : copycat.cooldownTicks();
        }
        return ability == null ? 0 : ability.cooldown;
    }
    private static final float BLIND_FADE_IN_TICKS = 10.0F;
    private static final float BLIND_FADE_OUT_TICKS = 15.0F;
    private static final float BLIND_MAX_ALPHA = 255.0F;
    private void brinRenderBlindnessOverlay(GuiGraphics context, DeltaTracker tickCounter) {
        int remaining = BrinsWatheClient.getBlindFlashRemaining();
        if (remaining <= 0) return;
        int total = Math.max(BrinsWatheClient.getBlindFlashTotal(), 1);
        float partial = tickCounter.getGameTimeDeltaPartialTick(true);
        float remainingF = Math.max(0.0F, remaining - partial);
        float elapsedF = Math.max(0.0F, total - remainingF);
        float fadeIn = elapsedF / BLIND_FADE_IN_TICKS;
        float fadeOut = remainingF / BLIND_FADE_OUT_TICKS;
        float alphaRatio = Math.min(1.0F, Math.min(fadeIn, fadeOut));
        int alpha = (int) (alphaRatio * BLIND_MAX_ALPHA);
        if (alpha <= 0) return;
        context.fill(0, 0, context.guiWidth(), context.guiHeight(), alpha << 24);
        brinRenderTitleOverBlindness(context, tickCounter);
    }
    private void brinRenderTitleOverBlindness(GuiGraphics context, DeltaTracker tickCounter) {
        if (this.title == null || this.titleTime <= 0) return;
        float remaining = (float) this.titleTime - tickCounter.getGameTimeDeltaPartialTick(false);
        int fade = 255;
        if (this.titleFadeInTime > 0 && this.titleTime > this.titleFadeOutTime + this.titleStayTime) {
            float elapsed = (float) (this.titleFadeInTime + this.titleStayTime + this.titleFadeOutTime) - remaining;
            fade = (int) (elapsed * 255.0F / (float) this.titleFadeInTime);
        }
        if (this.titleFadeOutTime > 0 && this.titleTime <= this.titleFadeOutTime) {
            fade = (int) (remaining * 255.0F / (float) this.titleFadeOutTime);
        }
        fade = Mth.clamp(fade, 0, 255);
        if (fade <= 8) return;
        Font font = this.getFont();
        int color = 0xFFFFFF | (fade << 24);
        context.pose().pushPose();
        context.pose().translate(context.guiWidth() / 2.0F, context.guiHeight() / 2.0F, 0.0F);
        context.pose().pushPose();
        context.pose().scale(4.0F, 4.0F, 4.0F);
        int titleWidth = font.width(this.title);
        context.drawString(font, this.title, -titleWidth / 2, -10, color, true);
        context.pose().popPose();
        if (this.subtitle != null) {
            context.pose().pushPose();
            context.pose().scale(2.0F, 2.0F, 2.0F);
            int subtitleWidth = font.width(this.subtitle);
            context.drawString(font, this.subtitle, -subtitleWidth / 2, 5, color, true);
            context.pose().popPose();
        }
        context.pose().popPose();
    }
    private void renderPuppeteerControlHud(GuiGraphics context, Font font, int color,
                                           PuppeteerControlComponent component) {
        KeyMapping abilityBind = BrinsWatheClient.getAbilityBind();
        Component keyName = abilityBind == null
            ? Component.literal("G")
            : abilityBind.getTranslatedKeyMessage();
        String tipKey = component.canRecall()
            ? "tip.brinswathe.puppeteer.controlling"
            : component.selfDestructArmed
                ? "tip.brinswathe.puppeteer.detonate"
                : "tip.brinswathe.puppeteer.destroy";
        Component line = Component.translatable(
            tipKey,
            keyName,
            (component.puppetTicks + 19) / 20
        );
        int y = context.guiHeight() - 68;
        int textWidth = font.width(line);
        context.drawString(font, line, (context.guiWidth() - textWidth) / 2, y, color);
    }
    private void renderMediumChannelHud(GuiGraphics context, Font font, int color,
                                        MediumComponent component) {
        Component line = Component.translatable(
            "tip.brinswathe.medium.channelling",
            (component.channelTicks + 19) / 20
        );
        int y = context.guiHeight() - 68;
        int textWidth = font.width(line);
        context.drawString(font, line, (context.guiWidth() - textWidth) / 2, y, color);
    }
    private void renderIllusionistControlHud(GuiGraphics context, Font font, int color,
                                             IllusionistComponent component) {
        KeyMapping abilityBind = BrinsWatheClient.getAbilityBind();
        Component keyName = abilityBind == null
            ? Component.literal("G")
            : abilityBind.getTranslatedKeyMessage();
        String controlKey = "tip.brinswathe.illusionist.control.body";
        if (component.controlledCloneId != null) {
            var direction = component.cloneDirections.get(component.controlledCloneId);
            controlKey = direction != null && direction.x < 0.0D
                ? "tip.brinswathe.illusionist.control.west"
                : "tip.brinswathe.illusionist.control.east";
        }
        Component controlName = Component.translatable(controlKey);
        Component line = Component.translatable(
            "tip.brinswathe.illusionist.switch_control",
            keyName,
            controlName
        );
        int y = context.guiHeight() - 68;
        int textWidth = font.width(line);
        context.drawString(font, line, (context.guiWidth() - textWidth) / 2, y, color);
    }
    private void renderSniperAimHud(GuiGraphics context, Font font, int color) {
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
        KeyMapping abilityBind = BrinsWatheClient.getAbilityBind();
        Component keyName = abilityBind == null
            ? Component.literal("G")
            : abilityBind.getTranslatedKeyMessage();
        Component line = Component.translatable(
            "tip.brinswathe.sniper.aiming",
            keyName
        );
        int textWidth = font.width(line);
        context.drawString(font, line, (width - textWidth) / 2, height - font.lineHeight - 2, color);
    }
    private void renderArchivistCorpseInfo(GuiGraphics context, Font font, LocalPlayer player) {
        PlayerBodyEntity body = AimClient.getInspectableBodyInCrosshair(player);
        if (body == null) return;
        if (!((ArchivistSealedCorpse) body).brin$isBodymakerForged()) return;
        Component line = Component.translatable(
            "tip.brinswathe.archivist.no_record"
        );
        int x = (context.guiWidth() - font.width(line)) / 2;
        int y = context.guiHeight() / 2 + 12;
        context.drawString(font, line, x, y, 0xFFFF4444);
    }
    private void renderSniperTaskHud(GuiGraphics context, Font font, int color, int done, int needed) {
        Component line = Component.translatable("tip.brinswathe.sniper.tasks", done, needed);
        int y = context.guiHeight() - font.lineHeight - 2;
        context.drawString(font, line, context.guiWidth() - font.width(line) - 2, y, color);
    }
    private void renderLiangziHud(GuiGraphics context, Font font, LocalPlayer player) {
        if (!GameFunctions.isPlayerAliveAndSurvival(player)) return;
        LiangziComponent comp = LiangziComponent.KEY.get(player);
        if (comp == null) return;
        int immunityPercent = comp.immunityPercent();
        Component line;
        if (comp.effectiveWidthSteps() > 0) {
            String widthText = String.format(java.util.Locale.ROOT, "%.1f", comp.extraWidthPx());
            line = Component.translatable("tip.brinswathe.liangzi.inflated", widthText, immunityPercent);
        } else {
            line = Component.translatable("tip.brinswathe.liangzi.normal", immunityPercent);
        }
        int y = context.guiHeight() - font.lineHeight - 2;
        context.drawString(font, line, context.guiWidth() - font.width(line) - 2, y, ModRoles.LIANGZI.color());
    }
    private void renderArmsDealerHud(GuiGraphics context, Font font, LocalPlayer player) {
        if (!GameFunctions.isPlayerAliveAndSurvival(player)) return;
        ArmsDealerComponent comp = ArmsDealerComponent.KEY.get(player);
        if (comp == null || !comp.isRotationStarted() || comp.cooldownTicks() <= 0) return;
        Component line = Component.translatable(
            "tip.brinswathe.arms_dealer.cooldown",
            (comp.cooldownTicks() + 19) / 20
        );
        int y = context.guiHeight() - font.lineHeight - 2;
        context.drawString(font, line, context.guiWidth() - font.width(line) - 2, y, ModRoles.ARMS_DEALER.color());
    }
    private void renderCopycatHud(GuiGraphics context, Font font, LocalPlayer player) {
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
            Component line = Component.translatable("tip.brinswathe.muzzler.duration", (muzzler.ticksOf(player) + 19) / 20);
            int y = context.guiHeight() - font.lineHeight - 2;
            context.drawString(font, line, context.guiWidth() - font.width(line) - 2, y, color);
            return;
        }
        MorticianComponent mortician = MorticianComponent.KEY.get(player);
        if (mortician != null && mortician.isDisguised()) {
            if (mortician.forcedEndTicks() > 0) {
                Component line = Component.translatable(
                    "tip.brinswathe.mortician.forced_end",
                    (mortician.forcedEndTicks() + 19) / 20
                );
                int y = context.guiHeight() - font.lineHeight - 2;
                context.drawString(font, line, context.guiWidth() - font.width(line) - 2, y, color);
            }
            return;
        }

        Component line;
        if (copycat.cooldownTicks() > 0) {
            line = Component.translatable("tip.brinswathe.copycat.cooldown", (copycat.cooldownTicks() + 19) / 20);
        } else {
            KeyMapping abilityBind = BrinsWatheClient.getAbilityBind();
            Component keyName = abilityBind == null
                ? Component.literal("G")
                : abilityBind.getTranslatedKeyMessage();
            Role copied = copycat.copiedRole();
            if (copied == null) {
                line = Component.translatable("tip.brinswathe.copycat.ready", keyName);
            } else if (Copycat.usesInventorySelection(copied.identifier(), player)) {
                line = Component.translatable("tip.brinswathe.copycat.copied_inventory", RoleLabels.of(copied));
            } else {
                line = Component.translatable("tip.brinswathe.copycat.copied", RoleLabels.of(copied), keyName);
            }
        }
        int y = context.guiHeight() - font.lineHeight - 2;
        context.drawString(font, line, context.guiWidth() - font.width(line) - 2, y, color);
    }
    private void renderGhostAttendantWraithHud(GuiGraphics context, Font font, LocalPlayer player) {
        GhostAttendantComponent comp = GhostAttendantComponent.KEY.get(player);
        if (comp == null) return;
        int color = ModRoles.GHOST_ATTENDANT.color();
        Component possessLine;
        if (comp.isPossessing()) {
            possessLine = Component.translatable(
                "tip.brinswathe.ghost_attendant.possessing",
                (comp.possessTicks() + 19) / 20
            );
        } else if (comp.possessCooldownTicks() > 0) {
            possessLine = Component.translatable(
                "tip.brinswathe.ghost_attendant.possess_cooldown",
                (comp.possessCooldownTicks() + 19) / 20
            );
        } else {
            possessLine = Component.translatable("tip.brinswathe.ghost_attendant.possess_ready");
        }

        Component xrayLine;
        if (comp.xrayTicks() > 0) {
            xrayLine = Component.translatable(
                "tip.brinswathe.ghost_attendant.xray_active",
                (comp.xrayTicks() + 19) / 20
            );
        } else if (comp.xrayCooldownTicks() > 0) {
            xrayLine = Component.translatable(
                "tip.brinswathe.ghost_attendant.xray_cooldown",
                (comp.xrayCooldownTicks() + 19) / 20
            );
        } else {
            KeyMapping abilityBind = BrinsWatheClient.getAbilityBind();
            Component keyName = abilityBind == null
                ? Component.literal("G")
                : abilityBind.getTranslatedKeyMessage();
            xrayLine = Component.translatable("tip.brinswathe.ghost_attendant.xray_ready", keyName);
        }

        int bottomY = context.guiHeight() - font.lineHeight - 2;
        int topY = bottomY - font.lineHeight - 2;
        context.drawString(font, possessLine, context.guiWidth() - font.width(possessLine) - 2, topY, color);
        context.drawString(font, xrayLine, context.guiWidth() - font.width(xrayLine) - 2, bottomY, color);
    }
    private void renderStalkerHud(GuiGraphics context, Font font, LocalPlayer player, int color) {
        if (!GameFunctions.isPlayerAliveAndSurvival(player)) return;
        StalkerComponent comp = StalkerComponent.KEY.get(player);
        if (comp == null) return;
        KeyMapping abilityBind = BrinsWatheClient.getAbilityBind();
        Component keyName = abilityBind == null
            ? Component.literal("G")
            : abilityBind.getTranslatedKeyMessage();
        Component line;
        if (comp.isWatching()) {
            line = Component.translatable(
                "tip.brinswathe.stalker.watching",
                (comp.monitorRemainingTicks() + 19) / 20,
                keyName
            );
        } else if (comp.hasActiveCamera()) {
            line = Component.translatable(
                "tip.brinswathe.stalker.ready",
                keyName,
                (comp.monitorRemainingTicks() + 19) / 20
            );
        } else {
            line = Component.translatable("tip.brinswathe.stalker.no_camera");
        }
        int y = context.guiHeight() - font.lineHeight - 2;
        context.drawString(font, line, context.guiWidth() - font.width(line) - 2, y, color);
    }
    private void renderValentinaHud(GuiGraphics context, Font font, int color, ValentinaComponent component) {
        Component line;
        if (component.instinctTicks() > 0) {
            line = Component.translatable(
                "tip.brinswathe.valentina.instinct",
                (component.instinctTicks() + 19) / 20
            );
        } else if (component.canForesee()) {
            KeyMapping abilityBind = BrinsWatheClient.getAbilityBind();
            Component keyName = abilityBind == null
                ? Component.literal("G")
                : abilityBind.getTranslatedKeyMessage();
            line = Component.translatable(
                "tip.brinswathe.valentina.ready",
                component.eyes(),
                Tunable.VALENTINA_MAX_EYES.intValue(),
                keyName
            );
        } else {
            line = Component.translatable(
                "tip.brinswathe.valentina.charging",
                component.eyes(),
                Tunable.VALENTINA_MAX_EYES.intValue(),
                component.taskProgress(),
                Tunable.VALENTINA_TASKS_PER_EYE.intValue()
            );
        }
        int y = context.guiHeight() - font.lineHeight - 2;
        context.drawString(font, line, context.guiWidth() - font.width(line) - 2, y, color);
    }
    private void renderSubverterHud(GuiGraphics context, Font font, int color, SubverterComponent component) {
        Component line;
        if (component.isPending()) {
            KeyMapping abilityBind = BrinsWatheClient.getAbilityBind();
            Component keyName = abilityBind == null
                ? Component.literal("G")
                : abilityBind.getTranslatedKeyMessage();
            line = Component.translatable(
                "tip.brinswathe.subverter.pending",
                keyName,
                (component.deadlineTicks() + 19) / 20
            );
        } else if (component.side() == Faction.KILLER) {
            line = Component.translatable("tip.brinswathe.subverter.killer_side");
        } else if (component.side() == Faction.CIVILIAN) {
            line = Component.translatable("tip.brinswathe.subverter.civilian_side");
        } else {
            return;
        }
        int y = context.guiHeight() - font.lineHeight - 2;
        context.drawString(font, line, context.guiWidth() - font.width(line) - 2, y, color);
    }
    private void renderSpyHud(GuiGraphics context, Font font, int color, AbilityPlayerComponent ability,
                              SpyComponent component) {
        Component line;
        if (ability.cooldown > 0) {
            line = Component.translatable(
                "tip.brinswathe.spy.cooldown",
                (ability.cooldown + 19) / 20,
                component.correct(),
                component.required(),
                component.wrong(),
                Tunable.SPY_MAX_WRONG_GUESSES.intValue()
            );
        } else {
            KeyMapping abilityBind = BrinsWatheClient.getAbilityBind();
            Component keyName = abilityBind == null
                ? Component.literal("G")
                : abilityBind.getTranslatedKeyMessage();
            line = Component.translatable(
                "tip.brinswathe.spy.ready",
                keyName,
                component.correct(),
                component.required(),
                component.wrong(),
                Tunable.SPY_MAX_WRONG_GUESSES.intValue()
            );
        }
        int y = context.guiHeight() - font.lineHeight - 2;
        context.drawString(font, line, context.guiWidth() - font.width(line) - 2, y, color);
    }

    private void renderConfiguredRoleAbilityHud(GuiGraphics context, Font font, AbilityPlayerComponent ability,
                                                LocalPlayer player, String roleId, int color) {
        renderConfiguredRoleAbilityHud(context, font, ability, player, roleId, color, true);
    }
    private void renderConfiguredRoleAbilityHud(GuiGraphics context, Font font, AbilityPlayerComponent ability,
                                                LocalPlayer player, String roleId, int color,
                                                boolean showReadyPrompt) {
        renderConfiguredRoleAbilityHud(
            context,
            font,
            ability.cooldown,
            player,
            roleId,
            color,
            showReadyPrompt
        );
    }
    private void renderConfiguredRoleAbilityHud(GuiGraphics context, Font font, int cooldownTicks,
                                                LocalPlayer player, String roleId, int color) {
        renderConfiguredRoleAbilityHud(context, font, cooldownTicks, player, roleId, color, true);
    }
    private void renderConfiguredRoleAbilityHud(GuiGraphics context, Font font, int cooldownTicks,
                                                LocalPlayer player, String roleId, int color,
                                                boolean showReadyPrompt) {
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
    private void renderConductorArmorHud(GuiGraphics context, Font font, LocalPlayer player) {
        int armor = NoelleAccess.bartenderArmor(player);
        int cooldown = NoelleAccess.noelleAbilityCooldown(player);
        PlayerShopComponent shop = PlayerShopComponent.KEY.get(player);
        int balance = shop == null ? 0 : shop.balance;
        Component line;
        int cost = Tunable.CONDUCTOR_ARMOR_COST.intValue();
        if (balance < cost) {
            line = Component.translatable("tip.brinswathe.conductor.not_enough_money", cost);
        } else if (cooldown > 0) {
            line = Component.translatable("tip.kinswathe.cooldown", cooldown / 20);
        } else {
            KeyMapping abilityBind = BrinsWatheClient.getAbilityBind();
            Component keyName = abilityBind == null
                ? Component.literal("G")
                : abilityBind.getTranslatedKeyMessage();
            line = Component.translatable("tip.brinswathe.conductor.buy_armor", keyName, cost);
        }
        if (armor > 0) {
            line = Component.translatable("tip.brinswathe.conductor.with_armor", armor, line);
        }
        int color = armor > 0 ? 0x00FFFF : 0xFFCD54;
        int y = context.guiHeight() - font.lineHeight - 2;
        context.drawString(font, line, context.guiWidth() - font.width(line) - 2, y, color);
    }
    private void renderMorphlingDurationHud(GuiGraphics context, Font font, int morphTicks) {
        Component line = Component.translatable(
            "tip.brinswathe.morphling.duration",
            (morphTicks + 19) / 20
        );
        Role morphling = NoelleAccess.findRole(NoelleAccess.MORPHLING_ID);
        int color = morphling == null ? 0xFFFFFF : morphling.color();
        int y = context.guiHeight() - font.lineHeight - 2;
        context.drawString(font, line, context.guiWidth() - font.width(line) - 2, y, color);
    }

    private void renderMuzzlerAbilityHud(GuiGraphics context, Font font, LocalPlayer player) {
        MuzzlerAbilityComponent muzzler = MuzzlerAbilityComponent.KEY.get(player.level());
        AbilityComponent starryAbility = AbilityComponent.KEY.get(player);
        PlayerShopComponent shop = PlayerShopComponent.KEY.get(player);
        int activeTicks = muzzler == null ? 0 : muzzler.ticksOf(player);
        if (activeTicks > 0) {
            Component line = Component.translatable("tip.brinswathe.muzzler.duration", (activeTicks + 19) / 20);
            int y = context.guiHeight() - font.lineHeight - 2;
            context.drawString(
                font,
                line,
                context.guiWidth() - font.width(line) - 2,
                y,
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
    private void renderRoleAbilityHud(GuiGraphics context, Font font, int cooldownTicks, int color,
                                      int balance, int requiredMoney, boolean showReadyPrompt) {
        Component line;
        if (balance < requiredMoney) {
            line = Component.translatable(
                "tip.kinswathe.ability.not_enough_money",
                requiredMoney
            );
        } else if (cooldownTicks > 0) {
            line = Component.translatable("tip.kinswathe.cooldown", cooldownTicks / 20);
        } else {
            if (!showReadyPrompt) return;
            KeyMapping abilityBind = BrinsWatheClient.getAbilityBind();
            Component keyName = abilityBind == null
                ? Component.literal("G")
                : abilityBind.getTranslatedKeyMessage();
            line = Component.translatable("tip.kinswathe.ability.can_use",
                keyName);
        }
        int y = context.guiHeight() - font.lineHeight - 2;
        int textWidth = font.width(line);
        context.drawString(font, line, context.guiWidth() - textWidth - 2, y, color);
    }
}
