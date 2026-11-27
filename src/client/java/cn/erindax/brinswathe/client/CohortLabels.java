package cn.erindax.brinswathe.client;

import com.mojang.blaze3d.vertex.PoseStack;
import cn.erindax.brinswathe.ModModifiers;
import cn.erindax.brinswathe.NoelleAccess;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.client.gui.screen.ingame.LimitedInventoryScreen;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.BsXinQin.kinswathe.client.roles.bodymaker.BodymakerPlayerWidget;
import org.jetbrains.annotations.Nullable;

@Environment(EnvType.CLIENT)
public final class CohortLabels {
    private static final String GUESSER_PLAYER_WIDGET =
        "org.agmas.noellesroles.client.ui.guesser.GuesserPlayerWidget";
    private static final String GUESSER_ROLE_WIDGET =
        "org.agmas.noellesroles.client.ui.guesser.GuesserRoleWidget";
    private static final String SWAPPER_PLAYER_WIDGET =
        "org.agmas.noellesroles.client.ui.SwapperPlayerWidget";
    private static final String MORPHLING_PLAYER_WIDGET =
        "org.agmas.noellesroles.client.ui.MorphlingPlayerWidget";
    private static final int COLOR = 0xFFFF5555;

    private static boolean guesserLookupAttempted;
    @Nullable
    private static Constructor<?> guesserWidgetCtor;
    @Nullable
    private static Field guesserTargetField;
    @Nullable
    private static Field guesserSelectedField;
    private static boolean swapperLookupAttempted;
    @Nullable
    private static Field swapperTargetField;
    private static boolean morphlingLookupAttempted;
    @Nullable
    private static Field morphlingTargetField;

    private CohortLabels() {
    }

    public static class HeadButton extends Button {
        private final UUID targetId;

        public HeadButton(UUID targetId, int x, int y, OnPress onPress) {
            super(x, y, 16, 16, Component.empty(), onPress, DEFAULT_NARRATION);
            this.targetId = targetId;
        }

        public UUID targetId() {
            return this.targetId;
        }

        public boolean headVisible() {
            return true;
        }
    }

    public static boolean isLocalKiller(@Nullable GameWorldComponent game, @Nullable Player viewer) {
        if (viewer == null || game == null || !game.isRunning()) return false;
        if (BrinsWatheClient.isCowboyDuelHidingIdentities()) return false;
        if (SecretMurderClient.isRound(game)) return SecretMurderClient.isLocalSecretKiller();
        return game.canUseKillerFeatures(viewer);
    }

    public static boolean isCohort(
        @Nullable GameWorldComponent game,
        @Nullable Player viewer,
        @Nullable UUID targetId
    ) {
        if (targetId == null || !isLocalKiller(game, viewer) || targetId.equals(viewer.getUUID())) {
            return false;
        }
        if (SecretMurderClient.isRound(game)) return SecretMurderClient.isCohort(targetId);
        Role role = game.getRole(targetId);
        return role != null && role.canUseKiller();
    }

    public static void setupGuesserHeads(
        LimitedInventoryScreen screen,
        Consumer<AbstractWidget> adder,
        Consumer<GuiEventListener> remover
    ) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer viewer = screen.player;
        if (viewer == null || client.level == null) return;
        if (!ModModifiers.hasModifier(viewer, ModModifiers.GUESSER)) return;
        GameWorldComponent game = GameWorldComponent.KEY.get(viewer.level());
        if (game == null || game.isInnocent(viewer)) return;

        Map<UUID, AbstractWidget> existing = new LinkedHashMap<>();
        AbstractWidget roleBox = null;
        int maxOtherHeadY = -1;
        for (GuiEventListener child : new ArrayList<>(screen.children())) {
            if (child instanceof AbstractWidget box && GUESSER_ROLE_WIDGET.equals(box.getClass().getName())) {
                roleBox = box;
                continue;
            }
            if (isNonGuesserHeadWidget(child) && child instanceof AbstractWidget head) {
                maxOtherHeadY = Math.max(maxOtherHeadY, head.getY());
                continue;
            }
            if (!(child instanceof AbstractWidget widget)
                || !GUESSER_PLAYER_WIDGET.equals(widget.getClass().getName())) {
                continue;
            }
            UUID targetId = readUuid(widget, guesserTargetField());
            if (targetId == null) continue;
            Player target = client.level.getPlayerByUUID(targetId);
            if (target != null
                && NoelleAccess.isRole(game, target, NoelleAccess.MIMIC_ID)
                && !ModModifiers.hasModifier(target, ModModifiers.MICEYES)) {
                remover.accept(widget);
                continue;
            }
            existing.put(targetId, widget);
        }

        List<AbstractWidget> ordered = new ArrayList<>();
        ClientPacketListener connection = client.getConnection();
        if (isLocalKiller(game, viewer) && connection != null) {
            Set<UUID> added = new HashSet<>();
            for (Player candidate : client.level.players()) {
                UUID id = candidate.getUUID();
                AbstractWidget kept = existing.remove(id);
                if (kept != null) {
                    ordered.add(kept);
                    added.add(id);
                    continue;
                }
                if (!added.contains(id) && isCohort(game, viewer, id)) {
                    PlayerInfo info = connection.getPlayerInfo(id);
                    AbstractWidget cohortWidget = info == null ? null : newGuesserCohortWidget(screen, id, info);
                    if (cohortWidget != null) {
                        adder.accept(cohortWidget);
                        ordered.add(cohortWidget);
                        added.add(id);
                    }
                }
            }
            for (Map.Entry<UUID, AbstractWidget> entry : existing.entrySet()) {
                if (added.add(entry.getKey())) ordered.add(entry.getValue());
            }
            for (PlayerInfo info : connection.getListedOnlinePlayers()) {
                UUID id = info.getProfile().getId();
                if (added.contains(id) || !isCohort(game, viewer, id)) continue;
                AbstractWidget cohortWidget = newGuesserCohortWidget(screen, id, info);
                if (cohortWidget != null) {
                    adder.accept(cohortWidget);
                    ordered.add(cohortWidget);
                    added.add(id);
                }
            }
        } else {
            ordered.addAll(existing.values());
        }

        if (ordered.isEmpty()) return;

        boolean showHeads = guesserSelectedPlayer() == null;
        int y = Math.min(screen.height - 32, (screen.height - 32) / 2 + 105);
        if (maxOtherHeadY >= 0 && y < maxOtherHeadY + 38) {
            int targetY = Math.min(screen.height - 32, maxOtherHeadY + 38);
            int shiftUp = (maxOtherHeadY + 38) - targetY;
            if (shiftUp > 0) {
                int minRoleHeadY = (screen.height - 32) / 2 + 46;
                for (GuiEventListener child : screen.children()) {
                    if (isNonGuesserHeadWidget(child) && child instanceof AbstractWidget head) {
                        head.setY(Math.max(minRoleHeadY, head.getY() - shiftUp));
                    }
                }
            }
            y = targetY;
        }

        int frameWidth = 30;
        int preferredSpacing = 36;
        int availableWidth = Math.max(frameWidth, screen.width - 16);
        int count = ordered.size();
        int spacing;
        int startX;
        if (count <= 1 || frameWidth + preferredSpacing * (count - 1) <= availableWidth) {
            spacing = preferredSpacing;
            startX = screen.width / 2 - count * preferredSpacing / 2 + 9;
        } else {
            spacing = Math.max(20, (availableWidth - frameWidth) / (count - 1));
            int rowWidth = frameWidth + spacing * (count - 1);
            startX = (screen.width - rowWidth) / 2 + 7;
        }
        for (int i = 0; i < count; i++) {
            AbstractWidget widget = ordered.get(i);
            widget.setX(startX + i * spacing);
            widget.setY(y);
            widget.visible = showHeads;
        }
        if (roleBox != null) {
            roleBox.setY(y);
            roleBox.visible = !showHeads;
        }
    }

    public static void renderAll(LimitedInventoryScreen screen, GuiGraphics graphics) {
        LocalPlayer viewer = screen.player;
        if (viewer == null) return;
        GameWorldComponent game = GameWorldComponent.KEY.get(viewer.level());
        if (!isLocalKiller(game, viewer)) return;
        for (GuiEventListener child : screen.children()) {
            if (!(child instanceof AbstractWidget widget) || !widget.visible) continue;
            UUID targetId = targetIdOf(widget);
            if (isCohort(game, viewer, targetId)) {
                drawBelow(graphics, widget.getX(), widget.getY());
            }
        }
    }

    private static boolean isNonGuesserHeadWidget(GuiEventListener child) {
        if (!(child instanceof AbstractWidget widget) || !widget.visible) return false;
        if (widget instanceof HeadButton head) return head.headVisible();
        if (widget instanceof BodymakerPlayerWidget) return true;
        String name = widget.getClass().getName();
        return SWAPPER_PLAYER_WIDGET.equals(name) || MORPHLING_PLAYER_WIDGET.equals(name);
    }

    @Nullable
    private static UUID targetIdOf(AbstractWidget widget) {
        if (widget instanceof HeadButton head) {
            return head.headVisible() ? head.targetId() : null;
        }
        if (widget instanceof BodymakerPlayerWidget bodymaker) {
            return bodymaker.targetUUID;
        }
        String name = widget.getClass().getName();
        if (GUESSER_PLAYER_WIDGET.equals(name)) {
            return guesserSelectedPlayer() == null ? readUuid(widget, guesserTargetField()) : null;
        }
        if (SWAPPER_PLAYER_WIDGET.equals(name)) {
            return readEntityUuid(widget, swapperTargetField());
        }
        if (MORPHLING_PLAYER_WIDGET.equals(name)) {
            return readEntityUuid(widget, morphlingTargetField());
        }
        return null;
    }

    private static void drawBelow(GuiGraphics graphics, int widgetX, int widgetY) {
        Font font = Minecraft.getInstance().font;
        Component text = Component.translatableWithFallback("game.tip.cohort", "杀手同伙");
        int width = font.width(text);
        if (width <= 0) return;
        float scale = Math.min(0.75F, 28.0F / width);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(widgetX + 8.0F, widgetY + 24.0F, 0.0F);
        pose.scale(scale, scale, 1.0F);
        graphics.drawString(font, text, Math.round(-width / 2.0F), 0, COLOR, true);
        pose.popPose();
    }

    @Nullable
    private static AbstractWidget newGuesserCohortWidget(
        LimitedInventoryScreen screen,
        UUID targetId,
        PlayerInfo info
    ) {
        Constructor<?> ctor = guesserWidgetCtor();
        if (ctor == null) return null;
        try {
            AbstractWidget widget = (AbstractWidget) ctor.newInstance(screen, 0, 0, targetId, info);
            widget.active = false;
            widget.visible = false;
            return widget;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    @Nullable
    private static UUID guesserSelectedPlayer() {
        resolveGuesser();
        if (guesserSelectedField == null) return null;
        try {
            Object value = guesserSelectedField.get(null);
            return value instanceof UUID id ? id : null;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    @Nullable
    private static Constructor<?> guesserWidgetCtor() {
        resolveGuesser();
        return guesserWidgetCtor;
    }

    @Nullable
    private static Field guesserTargetField() {
        resolveGuesser();
        return guesserTargetField;
    }

    private static void resolveGuesser() {
        if (guesserLookupAttempted) return;
        guesserLookupAttempted = true;
        try {
            Class<?> clazz = Class.forName(GUESSER_PLAYER_WIDGET);
            guesserTargetField = clazz.getField("targetUUID");
            guesserSelectedField = clazz.getField("selectedPlayer");
            guesserWidgetCtor = clazz.getConstructor(
                LimitedInventoryScreen.class,
                int.class,
                int.class,
                UUID.class,
                PlayerInfo.class
            );
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
    }

    @Nullable
    private static Field swapperTargetField() {
        if (!swapperLookupAttempted) {
            swapperLookupAttempted = true;
            try {
                swapperTargetField = Class.forName(SWAPPER_PLAYER_WIDGET).getField("disguiseTarget");
            } catch (ReflectiveOperationException | RuntimeException ignored) {
            }
        }
        return swapperTargetField;
    }

    @Nullable
    private static Field morphlingTargetField() {
        if (!morphlingLookupAttempted) {
            morphlingLookupAttempted = true;
            try {
                morphlingTargetField = Class.forName(MORPHLING_PLAYER_WIDGET).getField("disguiseTarget");
            } catch (ReflectiveOperationException | RuntimeException ignored) {
            }
        }
        return morphlingTargetField;
    }

    @Nullable
    private static UUID readUuid(Object instance, @Nullable Field field) {
        if (field == null) return null;
        try {
            Object value = field.get(instance);
            return value instanceof UUID id ? id : null;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    @Nullable
    private static UUID readEntityUuid(Object instance, @Nullable Field field) {
        if (field == null) return null;
        try {
            Object value = field.get(instance);
            return value instanceof Entity entity ? entity.getUUID() : null;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }
}
