package cn.erindax.brinswathe.client.gui;

import cn.erindax.brinswathe.client.BrinsWatheClient;
import cn.erindax.brinswathe.client.feature.InstinctClient;
import cn.erindax.brinswathe.client.feature.RoleLabels;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.client.WatheClient;
import dev.doctor4t.wathe.client.gui.screen.ingame.LimitedInventoryScreen;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.aussiebox.starexpress.StarryExpress;
import org.aussiebox.starexpress.client.gui.widget.GuidebookButtonWidget;
import org.jetbrains.annotations.Nullable;

@Environment(EnvType.CLIENT)
public final class RoleGuidePanelWidget extends AbstractWidget {
    private static final int LEFT_X = 10;
    private static final int TOP_Y = 42;
    private static final int PADDING = 6;
    private static final int LINE_HEIGHT = 10;
    private static final int PARAGRAPH_GAP = 4;

    private final LimitedInventoryScreen screen;
    private double scrollOffset;
    private int maxScroll;
    private int descBoxTop;
    private int descBoxBottom;
    @Nullable
    private ResourceLocation cachedRoleId;
    private int cachedTextWidth = -1;
    private Language cachedLanguage;
    private List<DescLine> cachedLines = List.of();
    private int cachedContentHeight;

    private record DescLine(@Nullable FormattedCharSequence text, int height) {
    }

    public RoleGuidePanelWidget(LimitedInventoryScreen screen) {
        super(LEFT_X, TOP_Y, 160, 120, Component.empty());
        this.screen = screen;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        this.maxScroll = 0;
        LocalPlayer player = this.screen.player;
        if (player == null || BrinsWatheClient.isCowboyDuelHidingIdentities()) return;
        GameWorldComponent game = GameWorldComponent.KEY.get(player.level());
        if (game == null || !game.isRunning()) return;
        Role role = game.getRole(player);
        if (role == null) return;

        int panelWidth = computePanelWidth();
        int panelBottom = computePanelBottom(panelWidth);
        if (panelWidth < 84 || panelBottom - TOP_Y < 64) return;
        this.setX(LEFT_X);
        this.setY(TOP_Y);
        this.width = panelWidth;
        this.height = panelBottom - TOP_Y;

        Font font = Minecraft.getInstance().font;
        int innerWidth = panelWidth - PADDING * 2;

        List<FormattedCharSequence> keyLines = new ArrayList<>();
        Component skillPrompt = Component.translatable(
            "gui.brinswathe.inventory.skill_key",
            keyBadge(BrinsWatheClient.getAbilityBind(), "G")
        ).withStyle(ChatFormatting.BOLD).withColor(0xFFD84A);
        keyLines.addAll(font.split(skillPrompt, innerWidth - 4));

        if (InstinctClient.hasRoleInstinct(player, game)) {
            Component instinctPrompt = Component.translatable(
                "gui.brinswathe.inventory.instinct_key",
                keyBadge(WatheClient.instinctKeybind, "Left Alt")
            ).withStyle(ChatFormatting.BOLD).withColor(0xFFB833);
            keyLines.addAll(font.split(instinctPrompt, innerWidth - 4));
        }

        int keyBoxHeight = PADDING * 2 + keyLines.size() * (LINE_HEIGHT + 1) - 1;
        int keyBoxBottom = TOP_Y + keyBoxHeight;
        drawPanel(graphics, LEFT_X, TOP_Y, LEFT_X + panelWidth, keyBoxBottom, 0xB818120C, 0xAA9E7B42);
        graphics.fill(LEFT_X, TOP_Y, LEFT_X + 2, keyBoxBottom, 0xFFFFD04D);

        int keyY = TOP_Y + PADDING;
        for (FormattedCharSequence line : keyLines) {
            graphics.drawString(font, line, LEFT_X + PADDING + 2, keyY, 0xFFFFFF, true);
            keyY += LINE_HEIGHT + 1;
        }

        int introTop = keyBoxBottom + 4;
        if (panelBottom - introTop < 32) return;

        Component header = Component.translatable(
            "gui.brinswathe.inventory.role_intro",
            RoleLabels.of(role).withStyle(ChatFormatting.BOLD)
        ).withColor(0xF2E8D5);
        List<FormattedCharSequence> headerLines = font.split(header, innerWidth);
        int headerHeight = headerLines.size() * LINE_HEIGHT;
        int bodyTop = introTop + PADDING + headerHeight + 5;
        int maxViewportHeight = panelBottom - PADDING - bodyTop;
        if (maxViewportHeight < LINE_HEIGHT) return;

        ensureWrappedDescription(font, role, innerWidth - 4);
        int usedViewportHeight = Math.min(maxViewportHeight, this.cachedContentHeight);
        int cardBottom = bodyTop + usedViewportHeight + PADDING;

        drawPanel(graphics, LEFT_X, introTop, LEFT_X + panelWidth, cardBottom, 0x94110E0B, 0x777A5C34);
        int headerY = introTop + PADDING;
        for (FormattedCharSequence line : headerLines) {
            graphics.drawString(font, line, LEFT_X + PADDING, headerY, 0xFFFFFF, true);
            headerY += LINE_HEIGHT;
        }
        graphics.fill(LEFT_X + PADDING, headerY + 1, LEFT_X + panelWidth - PADDING, headerY + 2, 0x559E7B42);

        this.descBoxTop = bodyTop;
        this.descBoxBottom = bodyTop + usedViewportHeight;
        this.maxScroll = Math.max(0, this.cachedContentHeight - usedViewportHeight);
        this.scrollOffset = Mth.clamp(this.scrollOffset, 0.0D, this.maxScroll);

        graphics.enableScissor(LEFT_X + PADDING, this.descBoxTop, LEFT_X + panelWidth - PADDING, this.descBoxBottom);
        int drawY = this.descBoxTop - (int) Math.round(this.scrollOffset);
        for (DescLine line : this.cachedLines) {
            if (line.text() != null && drawY + line.height() >= this.descBoxTop && drawY <= this.descBoxBottom) {
                graphics.drawString(font, line.text(), LEFT_X + PADDING, drawY, 0xE6DFD3, true);
            }
            drawY += line.height();
        }
        graphics.disableScissor();

        if (this.maxScroll > 0) {
            int trackX = LEFT_X + panelWidth - 4;
            int trackTop = this.descBoxTop;
            int trackHeight = usedViewportHeight;
            graphics.fill(trackX, trackTop, trackX + 2, trackTop + trackHeight, 0x38FFFFFF);
            int thumbHeight = Math.max(12, (int) ((long) trackHeight * trackHeight / this.cachedContentHeight));
            int thumbTop = trackTop + (int) Math.round((trackHeight - thumbHeight) * (this.scrollOffset / this.maxScroll));
            graphics.fill(trackX, thumbTop, trackX + 2, thumbTop + thumbHeight, 0xCCA88754);
        }
    }

    private void ensureWrappedDescription(Font font, Role role, int wrapWidth) {
        Language language = Language.getInstance();
        if (Objects.equals(this.cachedRoleId, role.identifier())
            && this.cachedTextWidth == wrapWidth
            && this.cachedLanguage == language) {
            return;
        }
        this.cachedRoleId = role.identifier();
        this.cachedTextWidth = wrapWidth;
        this.cachedLanguage = language;
        this.scrollOffset = 0.0D;

        String raw = resolveDescriptionText(role, language);
        List<DescLine> lines = new ArrayList<>();
        int height = 0;
        if (!raw.isEmpty()) {
            String[] paragraphs = raw.replace("\r", "").split("\n", -1);
            boolean pendingGap = false;
            for (String paragraph : paragraphs) {
                String trimmed = paragraph.stripTrailing();
                if (trimmed.isEmpty()) {
                    if (!lines.isEmpty()) {
                        pendingGap = true;
                    }
                    continue;
                }
                if (pendingGap) {
                    lines.add(new DescLine(null, PARAGRAPH_GAP));
                    height += PARAGRAPH_GAP;
                    pendingGap = false;
                }
                for (FormattedCharSequence wrapped : font.split(Component.literal(trimmed), Math.max(40, wrapWidth))) {
                    lines.add(new DescLine(wrapped, LINE_HEIGHT));
                    height += LINE_HEIGHT;
                }
            }
        }
        this.cachedLines = lines;
        this.cachedContentHeight = height;
    }

    private static String resolveDescriptionText(Role role, Language language) {
        ResourceLocation id = role.identifier();
        String fullId = id.toString();
        String descKey = "guidebook.role.description." + fullId;
        if (language.has(descKey)) {
            var config = StarryExpress.CONFIG;
            var allergic = config.allergicConfig;
            int allergicTotal = allergic.nothingChance() + allergic.instinctChance()
                + allergic.armorChance() + allergic.poisonChance();
            MutableComponent text = Component.translatable(
                descKey,
                Component.translatable("guidebook.parameter.setting"),
                config.starstruckConfig.abilityCooldown(),
                config.starstruckConfig.abilityDuration(),
                allergicTotal,
                allergic.nothingChance(),
                allergic.instinctChance(),
                allergic.armorChance(),
                allergic.poisonChance(),
                config.muzzlerConfig.suffocationTime(),
                config.muzzlerConfig.tapeTearCheckCount()
            );
            if ("starexpress:starstruck".equals(fullId) && config.starstruckConfig.taskReducesCooldown()) {
                text = text.append(Component.translatable(
                    "guidebook.role.description.starexpress:starstruck.cooldown_decreased",
                    config.starstruckConfig.taskCooldownReduction()
                ));
            }
            return text.getString();
        }
        String[] fallbacks = {
            "announcement.goals." + id.getNamespace() + "." + id.getPath(),
            "announcement.goal." + id.getNamespace() + "." + id.getPath(),
            "announcement.goals." + id.getPath(),
            "announcement.goal." + id.getPath()
        };
        for (String fallback : fallbacks) {
            if (language.has(fallback)) {
                return Component.translatable(fallback).getString();
            }
        }
        return "";
    }

    private int computePanelWidth() {
        int hotbarLimit = (this.screen.width - 184) / 2 - 8;
        int limitRight = hotbarLimit;
        for (GuiEventListener child : this.screen.children()) {
            if (child instanceof ModStoreItemWidget
                && child instanceof AbstractWidget widget
                && widget.getY() < this.screen.height / 2) {
                limitRight = Math.min(limitRight, Math.max(LEFT_X + 100, widget.getX() - 10));
            }
        }
        return Math.min(196, Math.max(0, Math.min(hotbarLimit, limitRight) - LEFT_X));
    }

    private int computePanelBottom(int panelWidth) {
        int bottom = this.screen.height - 38;
        int panelRight = LEFT_X + panelWidth + 6;
        for (GuiEventListener child : this.screen.children()) {
            if (child == this || child instanceof GuidebookButtonWidget) continue;
            if (child instanceof AbstractWidget widget && widget.visible) {
                if (widget.getX() < panelRight && widget.getY() > TOP_Y + 64) {
                    bottom = Math.min(bottom, widget.getY() - 6);
                }
            }
        }
        return bottom;
    }

    private static MutableComponent keyBadge(@Nullable KeyMapping mapping, String fallback) {
        Component keyName = mapping == null ? Component.literal(fallback) : mapping.getTranslatedKeyMessage();
        return Component.literal("[")
            .append(keyName.copy())
            .append("]")
            .withStyle(ChatFormatting.BOLD)
            .withColor(0x55FFFF);
    }

    private static void drawPanel(GuiGraphics graphics, int left, int top, int right, int bottom, int bg, int border) {
        graphics.fill(left, top, right, bottom, bg);
        graphics.fill(left, top, right, top + 1, border);
        graphics.fill(left, bottom - 1, right, bottom, border);
        graphics.fill(left, top + 1, left + 1, bottom - 1, border);
        graphics.fill(right - 1, top + 1, right, bottom - 1, border);
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return this.maxScroll > 0
            && mouseX >= LEFT_X
            && mouseX <= LEFT_X + this.width
            && mouseY >= this.descBoxTop
            && mouseY <= this.descBoxBottom;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!isMouseOver(mouseX, mouseY)) return false;
        this.scrollOffset = Mth.clamp(this.scrollOffset - scrollY * 18.0D, 0.0D, this.maxScroll);
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return false;
    }

    @Override
    public void playDownSound(SoundManager handler) {
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narration) {
    }
}
