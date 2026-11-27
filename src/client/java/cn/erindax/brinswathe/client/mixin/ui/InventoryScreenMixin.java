package cn.erindax.brinswathe.client.mixin.ui;

import cn.erindax.brinswathe.compat.NoelleAccess;
import cn.erindax.brinswathe.registry.ModRoles;
import cn.erindax.brinswathe.client.feature.CohortLabels;
import cn.erindax.brinswathe.client.gui.RoleSelectWidget;
import cn.erindax.brinswathe.component.CopycatComponent;
import cn.erindax.brinswathe.component.CowboyComponent;
import cn.erindax.brinswathe.component.MorticianComponent;
import cn.erindax.brinswathe.component.NightmareComponent;
import cn.erindax.brinswathe.component.PuppeteerControlComponent;
import cn.erindax.brinswathe.network.AbilityC2SPacket;
import cn.erindax.brinswathe.role.Copycat;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.client.gui.screen.ingame.LimitedHandledScreen;
import dev.doctor4t.wathe.client.gui.screen.ingame.LimitedInventoryScreen;
import dev.doctor4t.wathe.index.WatheItems;
import dev.doctor4t.wathe.util.ShopEntry;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.entity.player.Player;

import org.BsXinQin.kinswathe.component.AbilityPlayerComponent;
import org.BsXinQin.kinswathe.component.GameSafeComponent;

import org.jetbrains.annotations.NotNull;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(LimitedInventoryScreen.class)
public abstract class InventoryScreenMixin extends LimitedHandledScreen<InventoryMenu> {

    @Shadow
    @Final
    public LocalPlayer player;

    public InventoryScreenMixin(@NotNull InventoryMenu handler, @NotNull net.minecraft.world.entity.player.Inventory inventory, @NotNull Component title) {
        super(handler, inventory, title);
    }

    @Inject(method = "init()V", at = @At("HEAD"))
    private void brinInitiateRoleSelect(CallbackInfo ci) {
        GameWorldComponent game = GameWorldComponent.KEY.get(this.player.level());
        if (!NoelleAccess.isInitiate(game, this.player)) return;
        if (NoelleAccess.initiateCount(game, this.player) > 1) return;
        LimitedInventoryScreen screen = (LimitedInventoryScreen) (Object) this;
        record Choice(net.minecraft.world.item.Item item, String labelKey, String commandId) {}
        List<Choice> roles = List.of(
            new Choice(WatheItems.BODY_BAG, "announcement.role.noellesroles.vulture", "vulture"),
            new Choice(WatheItems.BAT, "announcement.role.noellesroles.jester", "jester"),
            new Choice(WatheItems.REVOLVER, "announcement.role.noellesroles.executioner", "executioner")
        );
        int apart = 36;
        int y = (screen.height - 32) / 2 + 80;
        int x = screen.width / 2 - roles.size() * apart / 2 + 9;
        for (int i = 0; i < roles.size(); i++) {
            Choice role = roles.get(i);
            this.addRenderableWidget(new RoleSelectWidget(
                screen,
                x + apart * i,
                y,
                role.item(),
                Component.translatable(role.labelKey()),
                role.commandId()
            ));
        }
    }

    @Inject(method = "init()V", at = @At("HEAD"))
    void brinRenderPlayerWidgets(CallbackInfo ci) {
        if (GameSafeComponent.KEY.get(this.player.level()).isGameSafe) return;
        GameWorldComponent gameWorld = GameWorldComponent.KEY.get(this.player.level());
        AbilityPlayerComponent ability = AbilityPlayerComponent.KEY.get(this.player);

        boolean isCopycat = gameWorld.isRole(this.player, ModRoles.COPYCAT);
        CopycatComponent copycat = isCopycat ? CopycatComponent.KEY.get(this.player) : null;
        ResourceLocation copiedRoleId = copycat != null && !copycat.isAwaitingFinish()
            ? copycat.copiedRoleLocation()
            : null;
        boolean copycatInventory = isCopycat && Copycat.usesInventorySelection(copiedRoleId, this.player);

        boolean isPuppeteer = gameWorld.isRole(this.player, ModRoles.PUPPETEER)
            || (copycatInventory && ModRoles.PUPPETEER.identifier().equals(copiedRoleId));
        boolean isStuntDouble = gameWorld.isRole(this.player, ModRoles.STUNT_DOUBLE)
            || (copycatInventory && ModRoles.STUNT_DOUBLE.identifier().equals(copiedRoleId));
        boolean isConspirator = gameWorld.isRole(this.player, ModRoles.CONSPIRATOR);
        boolean isNightmare = gameWorld.isRole(this.player, ModRoles.NIGHTMARE);
        boolean isMortician = gameWorld.isRole(this.player, ModRoles.MORTICIAN)
            || (copycatInventory && ModRoles.MORTICIAN.identifier().equals(copiedRoleId));
        boolean isCowboy = gameWorld.isRole(this.player, ModRoles.COWBOY)
            || (copycatInventory && ModRoles.COWBOY.identifier().equals(copiedRoleId));
        boolean isCopycatOtherTarget = copycatInventory
            && !isPuppeteer && !isStuntDouble && !isMortician && !isCowboy;
        NightmareComponent nightmare = NightmareComponent.KEY.get(this.player);

        if (!isPuppeteer && !isStuntDouble && !isConspirator && !isNightmare
            && !isMortician && !isCowboy && !isCopycatOtherTarget) return;
        if (isNightmare && nightmare == null) return;
        if (isMortician) {
            MorticianComponent mortician = MorticianComponent.KEY.get(this.player);
            if (mortician == null || mortician.isDisguised()) return;
        }
        if (isCowboy && !copycatInventory) {
            CowboyComponent cowboy = CowboyComponent.KEY.get(this.player);
            if (cowboy == null || cowboy.duelUsed()) return;
        }

        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) return;

        List<UUID> targets = new ArrayList<>();
        PuppeteerControlComponent puppeteer = isPuppeteer ? PuppeteerControlComponent.KEY.get(this.player) : null;
        if (isPuppeteer) {
            if (puppeteer == null || puppeteer.isControlling()) return;
            targets.addAll(puppeteer.storedPuppets);
        } else {
            for (PlayerInfo info : connection.getListedOnlinePlayers()) {
                UUID targetId = info.getProfile().getId();
                if (!isMortician && targetId.equals(this.player.getUUID())) continue;
                if (isMortician || isCowboy) {
                    if (gameWorld.getRole(targetId) != null) targets.add(targetId);
                    continue;
                }
                Player target = this.player.level().getPlayerByUUID(targetId);
                if (target == null || !GameFunctions.isPlayerAliveAndSurvival(target)) continue;
                if (isConspirator && !gameWorld.canUseKillerFeatures(target)) continue;
                targets.add(targetId);
            }
        }

        if (targets.isEmpty()) return;

        boolean localKiller = CohortLabels.isLocalKiller(gameWorld, this.player);
        int margin = 8;
        int frameWidth = 30;
        int preferredSpacing = 36;
        int minimumSpacing = 30;
        int verticalSpacing = localKiller ? 38 : 30;
        int bottomPadding = localKiller ? 32 : 23;
        int availableWidth = Math.max(frameWidth, this.width - margin * 2);
        int columns = Math.min(
            targets.size(),
            Math.max(1, 1 + (availableWidth - frameWidth) / minimumSpacing)
        );
        int rows = (targets.size() + columns - 1) / columns;
        int preferredY = (this.height - 32) / 2 + 80;
        int firstY = Math.max(
            7,
            Math.min(preferredY, this.height - bottomPadding - (rows - 1) * verticalSpacing)
        );

        for (int i = 0; i < targets.size(); i++) {
            UUID targetUUID = targets.get(i);
            PlayerInfo targetInfo = connection.getPlayerInfo(targetUUID);
            PlayerSkin skin = targetInfo == null
                ? DefaultPlayerSkin.get(targetUUID)
                : targetInfo.getSkin();
            String targetName = targetInfo == null
                ? targetUUID.toString().substring(0, 8)
                : targetInfo.getProfile().getName();

            int row = i / columns;
            int column = i % columns;
            int firstIndex = row * columns;
            int rowSize = Math.min(columns, targets.size() - firstIndex);
            int spacing = rowSize == 1
                ? 0
                : Math.min(preferredSpacing, (availableWidth - frameWidth) / (rowSize - 1));
            int rowWidth = frameWidth + spacing * (rowSize - 1);
            int btnX = (this.width - rowWidth) / 2 + 7 + column * spacing;
            int btnY = firstY + row * verticalSpacing;
            int abilityType = copycatInventory
                ? AbilityC2SPacket.ABILITY_COPYCAT_USE
                : isPuppeteer
                    ? AbilityC2SPacket.ABILITY_PUPPETEER_SUMMON
                    : isStuntDouble
                        ? AbilityC2SPacket.ABILITY_STUNT_DOUBLE_MIMIC
                        : isConspirator
                            ? AbilityC2SPacket.ABILITY_CONSPIRATOR_CHANNEL
                            : isMortician
                                ? AbilityC2SPacket.ABILITY_MORTICIAN_DISGUISE
                                : isCowboy
                                    ? AbilityC2SPacket.ABILITY_COWBOY_DUEL
                                    : AbilityC2SPacket.ABILITY_NIGHTMARE_FORCE_SLEEP;

            this.addRenderableWidget(new CohortLabels.HeadButton(
                targetUUID, btnX, btnY,
                button -> {
                    int currentCooldown = copycatInventory
                        ? copycat.cooldownTicks()
                        : isNightmare
                            ? nightmare.forcedSleepTaskCooldown
                            : ability.cooldown;
                    if (currentCooldown > 0) return;
                    ClientPlayNetworking.send(new AbilityC2SPacket(abilityType, targetUUID));
                    this.onClose();
                }
            ) {
                @Override
                public void renderWidget(@NotNull net.minecraft.client.gui.GuiGraphics context, int mouseX, int mouseY, float delta) {
                    int cooldown = copycatInventory
                        ? copycat.cooldownTicks()
                        : isNightmare
                            ? nightmare.forcedSleepTaskCooldown
                            : ability.cooldown;
                    boolean onCooldown = cooldown > 0;
                    super.renderWidget(context, mouseX, mouseY, delta);
                    if (onCooldown) {
                        context.setColor(0.25F, 0.25F, 0.25F, 0.5F);
                    }
                    context.blitSprite(
                        ShopEntry.Type.TOOL.getTexture(),
                        this.getX() - 7,
                        this.getY() - 7,
                        30,
                        30
                    );
                    PlayerFaceRenderer.draw(context, skin, this.getX(), this.getY(), 16);
                    context.setColor(1.0F, 1.0F, 1.0F, 1.0F);

                    if (onCooldown) {
                        context.drawString(Minecraft.getInstance().font,
                            String.valueOf((cooldown + 19) / 20),
                            this.getX(), this.getY(), 0xFFFF5555, true);
                    }

                    String puppetSeconds = puppeteer == null
                        ? null
                        : String.valueOf((puppeteer.remainingTicks(targetUUID) + 19) / 20);
                    if (puppetSeconds != null) {
                        context.drawString(Minecraft.getInstance().font,
                            puppetSeconds,
                            this.getX() + 17 - Minecraft.getInstance().font.width(puppetSeconds),
                            this.getY() + 9, 0xFFFFFFFF, true);
                    }

                    if (this.isHovered()) {
                        this.drawSlotHighlight(context);
                        Component tooltip = onCooldown
                            ? Component.translatable("tip.kinswathe.cooldown", (cooldown + 19) / 20)
                            : puppetSeconds != null
                                ? Component.translatable("tip.brinswathe.puppeteer.stored", targetName, puppetSeconds)
                                : Component.literal(targetName);
                        context.renderTooltip(Minecraft.getInstance().font, tooltip, mouseX, mouseY);
                    }
                }

                private void drawSlotHighlight(net.minecraft.client.gui.GuiGraphics context) {
                    int color = -1862287543;
                    context.fillGradient(net.minecraft.client.renderer.RenderType.guiOverlay(),
                        this.getX(), this.getY(), this.getX() + 16, this.getY() + 14,
                        color, color, 0);
                    context.fillGradient(net.minecraft.client.renderer.RenderType.guiOverlay(),
                        this.getX(), this.getY() + 14, this.getX() + 15, this.getY() + 15,
                        color, color, 0);
                    context.fillGradient(net.minecraft.client.renderer.RenderType.guiOverlay(),
                        this.getX(), this.getY() + 15, this.getX() + 14, this.getY() + 16,
                        color, color, 0);
                }
            });
        }

    }
}
