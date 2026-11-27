package cn.erindax.brinswathe.client.gui;

import cn.erindax.brinswathe.client.RoleLabels;
import cn.erindax.brinswathe.component.RoundRecapComponent;
import cn.erindax.brinswathe.stats.MatchStatsManager;
import cn.erindax.brinswathe.stats.MatchStatsManager.ClientPayload;
import cn.erindax.brinswathe.stats.MatchStatsManager.MatchEventEntry;
import cn.erindax.brinswathe.stats.MatchStatsManager.MatchPlayerEntry;
import cn.erindax.brinswathe.stats.MatchStatsManager.MatchRecord;
import cn.erindax.brinswathe.stats.MatchStatsManager.PlayerStats;
import cn.erindax.brinswathe.stats.MatchStatsManager.RoleStat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.agmas.harpymodloader.modifiers.HMLModifiers;
import org.agmas.harpymodloader.modifiers.Modifier;
import org.jetbrains.annotations.Nullable;

@Environment(EnvType.CLIENT)
public final class MatchStatsScreen extends Screen {
    private static final DateTimeFormatter SHORT_TIME =
        DateTimeFormatter.ofPattern("MM-dd HH:mm").withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter FULL_TIME =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());
    private static final int TAB_STATS = 0;
    private static final int TAB_HISTORY = 1;
    private static final int MATCH_ROW_HEIGHT = 24;
    private static final int ROLE_ROW_HEIGHT = 15;
    private static final int DETAIL_LINE_HEIGHT = 12;

    @Nullable
    private final Screen parent;
    private ClientPayload data;
    private int activeTab = TAB_STATS;
    private int selectedMatchIndex;
    private double statsRoleScroll;
    private double historyListScroll;
    private double historyDetailScroll;
    private Button statsTabBtn;
    private Button historyTabBtn;

    public MatchStatsScreen(@Nullable Screen parent, ClientPayload data) {
        super(Component.translatable("screen.brinswathe.match_stats"));
        this.parent = parent;
        this.data = data != null ? data : new ClientPayload();
    }

    public void applyPayload(ClientPayload updated) {
        this.data = updated != null ? updated : new ClientPayload();
        this.selectedMatchIndex = Mth.clamp(
            this.selectedMatchIndex,
            0,
            Math.max(0, this.history().size() - 1)
        );
    }

    @Override
    protected void init() {
        int center = this.width / 2;
        this.statsTabBtn = this.addRenderableWidget(Button.builder(
                Component.translatable("gui.brinswathe.stats.tab_personal"),
                button -> this.switchTab(TAB_STATS))
            .bounds(center - 104, 22, 100, 18)
            .build());
        this.historyTabBtn = this.addRenderableWidget(Button.builder(
                Component.translatable("gui.brinswathe.stats.tab_history"),
                button -> this.switchTab(TAB_HISTORY))
            .bounds(center + 4, 22, 100, 18)
            .build());
        this.addRenderableWidget(Button.builder(
                this.parent != null ? CommonComponents.GUI_BACK : CommonComponents.GUI_DONE,
                button -> this.onClose())
            .bounds(center - 80, this.height - 26, 160, 20)
            .build());
        this.refreshTabButtons();
    }

    private void switchTab(int tab) {
        this.activeTab = tab;
        this.refreshTabButtons();
    }

    private void refreshTabButtons() {
        if (this.statsTabBtn != null) this.statsTabBtn.active = this.activeTab != TAB_STATS;
        if (this.historyTabBtn != null) this.historyTabBtn.active = this.activeTab != TAB_HISTORY;
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 8, 0xFFD54F);

        if (this.activeTab == TAB_STATS) {
            this.renderPersonalStats(graphics);
        } else {
            this.renderMatchHistory(graphics, mouseX, mouseY);
        }
    }

    private void renderPersonalStats(GuiGraphics graphics) {
        PlayerStats s = this.data.stats != null ? this.data.stats : new PlayerStats();
        int panelLeft = Math.max(16, (this.width - 360) / 2);
        int panelRight = this.width - panelLeft;
        int panelWidth = panelRight - panelLeft;
        int summaryTop = 46;
        int summaryBottom = 126;

        graphics.fill(panelLeft, summaryTop, panelRight, summaryBottom, 0x9912141A);
        graphics.renderOutline(panelLeft, summaryTop, panelWidth, summaryBottom - summaryTop, 0x55FFFFFF);

        int col1 = panelLeft + 12;
        int col2 = panelLeft + panelWidth / 2 + 6;

        graphics.drawString(
            this.font,
            Component.translatable("gui.brinswathe.stats.overview_games", s.games, s.wins, rateText(s.wins, s.games)),
            col1,
            summaryTop + 8,
            0xFFFFFF,
            false
        );
        graphics.drawString(
            this.font,
            Component.translatable("gui.brinswathe.stats.overview_survived", s.survivedRounds),
            col2,
            summaryTop + 8,
            0xB8E986,
            false
        );
        graphics.drawString(
            this.font,
            Component.translatable(
                "gui.brinswathe.stats.team_civilian",
                s.civilianGames,
                s.civilianWins,
                rateText(s.civilianWins, s.civilianGames)
            ),
            col1,
            summaryTop + 24,
            0x7ED321,
            false
        );
        graphics.drawString(
            this.font,
            Component.translatable("gui.brinswathe.stats.kda", s.kills, s.deaths, s.tasks),
            col2,
            summaryTop + 24,
            0xFFD54F,
            false
        );
        graphics.drawString(
            this.font,
            Component.translatable(
                "gui.brinswathe.stats.team_killer",
                s.killerGames,
                s.killerWins,
                rateText(s.killerWins, s.killerGames)
            ),
            col1,
            summaryTop + 40,
            0xFF6B6B,
            false
        );
        graphics.drawString(
            this.font,
            Component.translatable(
                "gui.brinswathe.stats.team_neutral",
                s.neutralGames,
                s.neutralWins,
                rateText(s.neutralWins, s.neutralGames)
            ),
            col1,
            summaryTop + 56,
            0xC59BFF,
            false
        );

        int listTop = summaryBottom + 8;
        int listBottom = this.height - 32;
        if (listBottom <= listTop + 20) return;

        graphics.fill(panelLeft, listTop, panelRight, listBottom, 0x88101218);
        graphics.renderOutline(panelLeft, listTop, panelWidth, listBottom - listTop, 0x44FFFFFF);
        graphics.drawString(
            this.font,
            Component.translatable("gui.brinswathe.stats.role_header"),
            panelLeft + 10,
            listTop + 6,
            0xFFD54F,
            false
        );

        List<Map.Entry<String, RoleStat>> roleRows = new ArrayList<>();
        if (s.roles != null) {
            roleRows.addAll(s.roles.entrySet());
            roleRows.sort(Comparator.<Map.Entry<String, RoleStat>>comparingInt(e -> e.getValue().games).reversed()
                .thenComparingInt(e -> -e.getValue().wins));
        }

        int viewportTop = listTop + 20;
        int viewportBottom = listBottom - 4;
        if (roleRows.isEmpty()) {
            graphics.drawCenteredString(
                this.font,
                Component.translatable("gui.brinswathe.stats.empty"),
                this.width / 2,
                (viewportTop + viewportBottom) / 2 - 4,
                0x888888
            );
            return;
        }

        int contentHeight = roleRows.size() * ROLE_ROW_HEIGHT;
        int maxScroll = Math.max(0, contentHeight - (viewportBottom - viewportTop));
        this.statsRoleScroll = Mth.clamp(this.statsRoleScroll, 0.0D, maxScroll);

        graphics.enableScissor(panelLeft + 2, viewportTop, panelRight - 2, viewportBottom);
        int y = viewportTop - (int) this.statsRoleScroll;
        for (Map.Entry<String, RoleStat> row : roleRows) {
            if (y + ROLE_ROW_HEIGHT >= viewportTop && y <= viewportBottom) {
                RoleStat rs = row.getValue();
                MutableComponent roleName = RoleLabels.of(row.getKey());
                Component metrics = Component.translatable(
                    "gui.brinswathe.stats.role_row",
                    rs.games,
                    rs.wins,
                    rateText(rs.wins, rs.games)
                );
                graphics.drawString(this.font, roleName, panelLeft + 12, y + 3, 0xFFFFFF, false);
                graphics.drawString(
                    this.font,
                    metrics,
                    panelRight - 12 - this.font.width(metrics),
                    y + 3,
                    0xCCCCCC,
                    false
                );
            }
            y += ROLE_ROW_HEIGHT;
        }
        graphics.disableScissor();
    }

    private void renderMatchHistory(GuiGraphics graphics, int mouseX, int mouseY) {
        List<MatchRecord> matches = this.history();
        int top = 46;
        int bottom = this.height - 32;
        int margin = 12;

        if (matches.isEmpty()) {
            graphics.fill(margin, top, this.width - margin, bottom, 0x88101218);
            graphics.renderOutline(margin, top, this.width - margin * 2, bottom - top, 0x44FFFFFF);
            graphics.drawCenteredString(
                this.font,
                Component.translatable("gui.brinswathe.history.empty"),
                this.width / 2,
                (top + bottom) / 2 - 4,
                0x888888
            );
            return;
        }

        this.selectedMatchIndex = Mth.clamp(this.selectedMatchIndex, 0, matches.size() - 1);
        int listWidth = Math.clamp(this.width * 34 / 100, 128, 185);
        int listLeft = margin;
        int listRight = listLeft + listWidth;
        int detailLeft = listRight + 6;
        int detailRight = this.width - margin;

        graphics.fill(listLeft, top, listRight, bottom, 0x99101218);
        graphics.renderOutline(listLeft, top, listWidth, bottom - top, 0x44FFFFFF);

        int maxListScroll = Math.max(0, matches.size() * MATCH_ROW_HEIGHT - (bottom - top - 4));
        this.historyListScroll = Mth.clamp(this.historyListScroll, 0.0D, maxListScroll);

        graphics.enableScissor(listLeft + 2, top + 2, listRight - 2, bottom - 2);
        int rowY = top + 2 - (int) this.historyListScroll;
        for (int i = 0; i < matches.size(); i++) {
            MatchRecord match = matches.get(i);
            if (rowY + MATCH_ROW_HEIGHT >= top + 2 && rowY <= bottom - 2) {
                boolean selected = i == this.selectedMatchIndex;
                boolean hovered = mouseX >= listLeft + 2 && mouseX <= listRight - 2
                    && mouseY >= Math.max(top + 2, rowY) && mouseY < Math.min(bottom - 2, rowY + MATCH_ROW_HEIGHT);
                int bg = selected ? 0x664A90E2 : (hovered ? 0x33FFFFFF : 0x22000000);
                graphics.fill(listLeft + 2, rowY, listRight - 2, rowY + MATCH_ROW_HEIGHT - 2, bg);

                String timeStr = match.timestampMs > 0L
                    ? SHORT_TIME.format(Instant.ofEpochMilli(match.timestampMs))
                    : "--";
                Component selfBadge = this.viewerBadge(match);
                graphics.drawString(this.font, timeStr, listLeft + 6, rowY + 3, 0xDDDDDD, false);
                graphics.drawString(
                    this.font,
                    selfBadge,
                    listRight - 6 - this.font.width(selfBadge),
                    rowY + 3,
                    0xFFFFFF,
                    false
                );
                Component sub = Component.empty()
                    .append(formatOutcome(match.outcome))
                    .append(Component.literal(" · " + formatDuration(match.durationSeconds))
                        .withStyle(ChatFormatting.GRAY));
                graphics.drawString(this.font, sub, listLeft + 6, rowY + 13, 0xAAAAAA, false);
            }
            rowY += MATCH_ROW_HEIGHT;
        }
        graphics.disableScissor();

        graphics.fill(detailLeft, top, detailRight, bottom, 0x99101218);
        graphics.renderOutline(detailLeft, top, detailRight - detailLeft, bottom - top, 0x44FFFFFF);

        MatchRecord selectedMatch = matches.get(this.selectedMatchIndex);
        List<FormattedCharSequence> lines = this.buildMatchDetailLines(selectedMatch, detailRight - detailLeft - 14);
        int maxDetailScroll = Math.max(0, lines.size() * DETAIL_LINE_HEIGHT - (bottom - top - 10));
        this.historyDetailScroll = Mth.clamp(this.historyDetailScroll, 0.0D, maxDetailScroll);

        graphics.enableScissor(detailLeft + 4, top + 4, detailRight - 4, bottom - 4);
        int dy = top + 6 - (int) this.historyDetailScroll;
        for (FormattedCharSequence seq : lines) {
            if (dy + DETAIL_LINE_HEIGHT >= top + 4 && dy <= bottom - 4) {
                graphics.drawString(this.font, seq, detailLeft + 7, dy, 0xFFFFFF, false);
            }
            dy += DETAIL_LINE_HEIGHT;
        }
        graphics.disableScissor();
    }

    private List<FormattedCharSequence> buildMatchDetailLines(MatchRecord match, int wrapWidth) {
        int safeWidth = Math.max(80, wrapWidth);
        List<FormattedCharSequence> out = new ArrayList<>();

        String fullTime = match.timestampMs > 0L
            ? FULL_TIME.format(Instant.ofEpochMilli(match.timestampMs))
            : "--";
        out.addAll(this.font.split(
            Component.translatable(
                "gui.brinswathe.history.meta",
                fullTime,
                formatDuration(match.durationSeconds),
                formatGameMode(match.gameModeId)
            ).withColor(0xCCCCCC),
            safeWidth
        ));
        out.addAll(this.font.split(
            Component.translatable("gui.brinswathe.history.outcome", formatOutcome(match.outcome))
                .withColor(0xFFD54F),
            safeWidth
        ));
        out.add(FormattedCharSequence.EMPTY);

        out.addAll(this.font.split(
            Component.translatable(
                "gui.brinswathe.history.players_header",
                match.players == null ? 0 : match.players.size()
            ).withColor(0x88D8FF),
            safeWidth
        ));
        if (match.players != null) {
            for (MatchPlayerEntry p : match.players) {
                MutableComponent row = Component.empty()
                    .append(Component.translatable(
                        p.won
                            ? "gui.brinswathe.history.player_win_prefix"
                            : "gui.brinswathe.history.player_loss_prefix"
                    ).withColor(p.won ? 0x66E066 : 0xE06666))
                    .append(Component.literal(p.name + " ").withColor(0xFFFFFF))
                    .append(RoleLabels.of(p.roleId));
                if (p.modifiers != null && !p.modifiers.isEmpty()) {
                    MutableComponent mods = Component.literal(" (").withColor(0xAAAAAA);
                    for (int i = 0; i < p.modifiers.size(); i++) {
                        if (i > 0) mods.append(Component.literal("/").withColor(0x888888));
                        mods.append(formatModifier(p.modifiers.get(i)));
                    }
                    mods.append(Component.literal(")").withColor(0xAAAAAA));
                    row.append(mods);
                }
                row.append(Component.translatable(
                    p.survived
                        ? "gui.brinswathe.history.player_alive_tail"
                        : "gui.brinswathe.history.player_dead_tail",
                    p.kills,
                    p.tasks
                ).withColor(0xAAAAAA));
                out.addAll(this.font.split(row, safeWidth));
            }
        }

        out.add(FormattedCharSequence.EMPTY);
        int eventCount = match.events == null ? 0 : match.events.size();
        out.addAll(this.font.split(
            Component.translatable("gui.brinswathe.history.events_header", eventCount).withColor(0x88D8FF),
            safeWidth
        ));
        if (eventCount == 0) {
            out.addAll(this.font.split(
                Component.translatable("gui.brinswathe.history.no_events").withColor(0x888888),
                safeWidth
            ));
        } else {
            for (MatchEventEntry ev : match.events) {
                RoundRecapComponent.Event recapEvent = new RoundRecapComponent.Event(
                    ev.type,
                    ev.actor == null ? "" : ev.actor,
                    ev.actorRoleId == null ? "" : ev.actorRoleId,
                    ev.target == null ? "" : ev.target,
                    ev.targetRoleId == null ? "" : ev.targetRoleId,
                    ev.reason == null ? "" : ev.reason
                );
                out.addAll(this.font.split(RoundRecapComponent.formatEvent(recapEvent), safeWidth));
            }
        }
        return out;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        if (button == 0 && this.activeTab == TAB_HISTORY && !this.history().isEmpty()) {
            int top = 46;
            int bottom = this.height - 32;
            int listLeft = 12;
            int listRight = listLeft + Math.clamp(this.width * 34 / 100, 128, 185);
            if (mouseX >= listLeft + 2 && mouseX <= listRight - 2 && mouseY >= top + 2 && mouseY <= bottom - 2) {
                int index = (int) ((mouseY - (top + 2) + this.historyListScroll) / MATCH_ROW_HEIGHT);
                if (index >= 0 && index < this.history().size()) {
                    this.selectedMatchIndex = index;
                    this.historyDetailScroll = 0.0D;
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        double delta = scrollY * 18.0D;
        if (this.activeTab == TAB_STATS) {
            this.statsRoleScroll -= delta;
            return true;
        }
        int listRight = 12 + Math.clamp(this.width * 34 / 100, 128, 185);
        if (mouseX <= listRight) {
            this.historyListScroll -= delta;
        } else {
            this.historyDetailScroll -= delta;
        }
        return true;
    }

    private Component viewerBadge(MatchRecord match) {
        String viewer = this.data.viewerUuid;
        if (viewer != null && !viewer.isEmpty() && match.players != null) {
            for (MatchPlayerEntry p : match.players) {
                if (viewer.equals(p.uuid)) {
                    return Component.translatable(
                        p.won ? "gui.brinswathe.history.badge_win" : "gui.brinswathe.history.badge_loss"
                    ).withColor(p.won ? 0x66E066 : 0xE06666);
                }
            }
        }
        return Component.translatable("gui.brinswathe.history.badge_spectator").withColor(0x888888);
    }

    private List<MatchRecord> history() {
        return this.data.history != null ? this.data.history : List.of();
    }

    private static String rateText(int wins, int games) {
        if (games <= 0) return "0%";
        return String.format(Locale.ROOT, "%.1f%%", wins * 100.0D / games);
    }

    private static String formatDuration(int seconds) {
        int safe = Math.max(0, seconds);
        return String.format(Locale.ROOT, "%d:%02d", safe / 60, safe % 60);
    }

    private static Component formatOutcome(@Nullable String outcome) {
        if (outcome == null || outcome.isEmpty()) {
            return Component.translatable("gui.brinswathe.history.outcome_unknown");
        }
        if (outcome.startsWith("brin:")) {
            String key = "game.win.brinswathe." + outcome.substring("brin:".length());
            return Component.translatable(key).withColor(0xFFD54F);
        }
        if (outcome.startsWith("kins:")) {
            String id = outcome.substring("kins:".length());
            String key = "announcement.win.kinswathe." + id;
            Language lang = Language.getInstance();
            return (lang.has(key) ? Component.translatable(key) : Component.literal(id)).withColor(0xFFD54F);
        }
        return switch (outcome) {
            case "KILLERS" -> Component.translatable("gui.brinswathe.history.outcome_killers").withColor(0xFF6B6B);
            case "PASSENGERS", "TIME" -> Component.translatable("gui.brinswathe.history.outcome_civilians").withColor(0x7ED321);
            case "LOOSE_END" -> Component.translatable("gui.brinswathe.history.outcome_loose_end").withColor(0xFFD54F);
            default -> Component.literal(outcome);
        };
    }

    private static Component formatGameMode(@Nullable String modeId) {
        if (modeId == null || modeId.isEmpty()) return Component.literal("-");
        ResourceLocation id = ResourceLocation.tryParse(modeId);
        String path = id == null ? modeId : id.getPath();
        return switch (path) {
            case "murder" -> Component.translatable("gui.brinswathe.history.mode_murder");
            case "discovery" -> Component.translatable("gui.brinswathe.history.mode_discovery");
            case "loose_ends" -> Component.translatable("gui.brinswathe.history.mode_loose_ends");
            case "secret_murder" -> Component.translatable("gui.brinswathe.history.mode_secret_murder");
            default -> Component.literal(path);
        };
    }

    private static MutableComponent formatModifier(String modifierId) {
        ResourceLocation id = ResourceLocation.tryParse(modifierId);
        if (id == null) return Component.literal(modifierId);
        for (Modifier mod : HMLModifiers.MODIFIERS) {
            if (mod != null && id.equals(mod.identifier())) {
                return mod.getName().copy().withColor(mod.color());
            }
        }
        String key = "announcement.modifier." + id.getNamespace() + "." + id.getPath();
        Language lang = Language.getInstance();
        return lang.has(key) ? Component.translatable(key) : Component.literal(id.getPath());
    }
}
