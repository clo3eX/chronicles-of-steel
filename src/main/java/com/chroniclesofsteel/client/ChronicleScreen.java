package com.chroniclesofsteel.client;

import com.chroniclesofsteel.config.ModClientConfig;
import com.chroniclesofsteel.config.ModCommonConfig;
import com.chroniclesofsteel.data.ChronicleEvent;
import com.chroniclesofsteel.data.ItemChronicleData;
import com.chroniclesofsteel.data.ModDataComponents;
import com.chroniclesofsteel.network.SelectTitlePayload;
import com.chroniclesofsteel.title.BossTrophyFrame;
import com.chroniclesofsteel.title.ChronicleTitle;
import com.chroniclesofsteel.trait.AwakenedTrait;
import com.chroniclesofsteel.trait.TraitRegistry;
import com.mojang.blaze3d.platform.InputConstants;
import dev.elifian.chaoslib.common.client.render.ChaosGuiBlurRenderer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class ChronicleScreen extends Screen {
    private static final int COL_BACKDROP = 0xAA0A0B10;
    private static final int COL_OUTER_BORDER = 0xFF8A6D3B;
    private static final int COL_INNER_BORDER = 0xFF2C2419;
    private static final int COL_PANEL_BG = 0xF513161E;
    private static final int COL_CARD_BG = 0xFF1A1E29;
    private static final int COL_CARD_BORDER = 0xFF30384B;
    private static final int COL_GOLD = 0xFFD8B04A;
    private static final int COL_GOLD_DIM = 0xFF7D632B;
    private static final int COL_TEXT_PRIMARY = 0xFFEEE8D8;
    private static final int COL_TEXT_SECONDARY = 0xFFA6B0C2;
    private static final int COL_TEXT_MUTED = 0xFF6F788C;
    private static final int COL_BAR_TRACK = 0xFF0D0F15;
    private static final int COL_CURSED_BORDER = 0xFF8E2430;
    private static final int COL_CURSED_BG = 0xFF211317;
    private static final int COL_CURSED_TEXT = 0xFFE05260;
    private static final int COL_AQUA = 0xFF55FFFF;
    private static final int COL_EMERALD = 0xFF3FD98A;
    private static final int COL_EMERALD_BORDER = 0xFF287D52;
    private static final int COL_EMERALD_BG = 0xFF10241A;

    private final ItemStack stack;
    @Nullable
    private ItemChronicleData data;
    @Nullable
    private final Screen parentScreen;
    private final TitleTarget target;
    private final List<AwakenedTrait> applicableTraits;

    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;
    private int headerSlotX;
    private int headerSlotY;
    private int headerDividerY;
    private int bodyY;
    private int statsCardH;
    private int milestoneBarY;
    private static final int MILESTONE_BAR_H = 18;
    private static final int HEADER_SLOT_SIZE = 40;

    private int traitsX;
    private int traitsY;
    private int traitsW;
    private int traitsH;
    private float traitsScroll;
    private int traitsContentHeight;
    private boolean draggingTraitsBar;

    private int timelineX;
    private int timelineY;
    private int timelineW;
    private int timelineH;
    private float timelineScroll;
    private int timelineContentHeight;
    private boolean draggingTimelineBar;

    private int closeBtnX;
    private int closeBtnY;
    private static final int CLOSE_BTN_SIZE = 14;

    private int titleBtnX;
    private int titleBtnY;
    private int titleBtnW;
    private static final int TITLE_BTN_H = 13;

    private final List<DimBadgeHitbox> dimensionBadges = new ArrayList<>();

    private record DimBadgeHitbox(int x, int y, int w, int h, String label, int color, Component tooltip) {
    }

    public record TitleTarget(int kind, int slotIndex, BlockPos pedestalPos) {
        public static TitleTarget readOnly() {
            return new TitleTarget(-1, -1, BlockPos.ZERO);
        }

        public static TitleTarget playerInventory(int slot) {
            return new TitleTarget(SelectTitlePayload.TARGET_PLAYER_INV, slot, BlockPos.ZERO);
        }

        public static TitleTarget containerSlot(int slot) {
            return new TitleTarget(SelectTitlePayload.TARGET_CONTAINER, slot, BlockPos.ZERO);
        }

        public static TitleTarget pedestal(BlockPos pos) {
            return new TitleTarget(SelectTitlePayload.TARGET_PEDESTAL, -1, pos == null ? BlockPos.ZERO : pos.immutable());
        }
    }

    public ChronicleScreen(ItemStack stack, @Nullable Screen parentScreen) {
        this(stack, parentScreen, TitleTarget.readOnly());
    }

    public ChronicleScreen(ItemStack stack, @Nullable Screen parentScreen, TitleTarget target) {
        super(Component.translatable("chronicle.screen.title"));
        this.stack = stack.copy();
        this.data = this.stack.get(ModDataComponents.CHRONICLE.get());
        this.parentScreen = parentScreen;
        this.target = target != null ? target : TitleTarget.readOnly();
        this.applicableTraits = TraitRegistry.getApplicableTraits(this.stack);
    }

    @Override
    protected void init() {
        this.panelWidth = Mth.clamp(this.width - 20, 310, 464);
        this.panelHeight = Mth.clamp(this.height - 16, 216, 304);
        this.panelX = (this.width - this.panelWidth) / 2;
        this.panelY = (this.height - this.panelHeight) / 2;

        this.closeBtnX = this.panelX + this.panelWidth - CLOSE_BTN_SIZE - 8;
        this.closeBtnY = this.panelY + 8;

        int extraHeader = hasExtraHeaderRow() ? 14 : 0;
        this.headerSlotX = this.panelX + 10;
        this.headerSlotY = this.panelY + 10 + (hasExtraHeaderRow() ? 7 : 0);
        this.headerDividerY = this.panelY + 54 + extraHeader;
        this.bodyY = this.panelY + 59 + extraHeader;

        int innerX = this.panelX + 10;
        int innerW = this.panelWidth - 20;
        int bodyH = this.panelHeight - 69 - extraHeader;

        int leftW = (int) (innerW * 0.53f);
        int gap = 8;
        int rightX = innerX + leftW + gap;
        int rightW = innerW - leftW - gap;

        this.statsCardH = resolveEpigraphKey() != null ? 66 : 56;
        this.milestoneBarY = this.bodyY + statsCardH + 3;
        this.traitsX = innerX;
        this.traitsY = this.milestoneBarY + MILESTONE_BAR_H + 3;
        this.traitsW = leftW;
        this.traitsH = Math.max(72, bodyH - statsCardH - MILESTONE_BAR_H - 6);

        this.timelineX = rightX;
        this.timelineY = this.bodyY;
        this.timelineW = rightW;
        this.timelineH = bodyH;

        rebuildDimensionBadges();
        updateTitleButtonBounds();
        recomputeScrollBounds();
    }

    private void rebuildDimensionBadges() {
        dimensionBadges.clear();
        if (data == null || data.visitedDimensions().isEmpty()) {
            return;
        }
        int badgeHeight = 13;
        int maxRight = closeBtnX - 6;
        int curY = panelY + 34 + (hasExtraHeaderRow() ? 14 : 0);

        List<DimBadgeHitbox> built = new ArrayList<>();
        int totalWidth = 0;
        for (String dimId : data.visitedDimensions()) {
            String shortTag = shortDimensionTag(dimId);
            int color = dimensionColor(dimId);
            int w = Math.max(22, font.width(shortTag) + 8);
            built.add(new DimBadgeHitbox(0, curY, w, badgeHeight, shortTag, color, ChronicleEvent.formatDimensionComponent(dimId)));
            totalWidth += w + 3;
        }

        int startX = Math.max(panelX + 180, maxRight - totalWidth + 3);
        int curX = startX;
        for (DimBadgeHitbox badge : built) {
            if (curX + badge.w() > maxRight) {
                break;
            }
            dimensionBadges.add(new DimBadgeHitbox(curX, badge.y(), badge.w(), badge.h(), badge.label(), badge.color(), badge.tooltip()));
            curX += badge.w() + 3;
        }
    }

    private void recomputeScrollBounds() {
        int traitContent = 4;
        int cardTextW = Math.max(60, traitsW - 38);
        for (AwakenedTrait trait : applicableTraits) {
            boolean unlocked = data != null && data.hasTrait(trait.getId());
            if (unlocked) {
                int lines = font.split(Component.translatable(trait.getDescriptionKey()), cardTextW).size();
                traitContent += Math.max(28, 15 + lines * 9 + 5) + 4;
            } else {
                traitContent += 33 + 4;
            }
        }
        this.traitsContentHeight = traitContent;
        this.traitsScroll = Mth.clamp(this.traitsScroll, 0.0f, getMaxTraitsScroll());

        int timelineContent = 6;
        if (data != null && !data.milestones().isEmpty()) {
            int entryTextW = Math.max(60, timelineW - 34);
            for (ChronicleEvent event : data.milestones()) {
                int lines = font.split(event.toDescriptionComponent(), entryTextW).size();
                timelineContent += 12 + lines * 9 + 8;
            }
        }
        this.timelineContentHeight = timelineContent;
        this.timelineScroll = Mth.clamp(this.timelineScroll, 0.0f, getMaxTimelineScroll());
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Draw a flat translucent backdrop instead of super.renderBackground to avoid double-blurring over open containers.
        guiGraphics.fill(0, 0, this.width, this.height, COL_BACKDROP);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);

        if (ModClientConfig.enableGuiBlur()) {
            try {
                ChaosGuiBlurRenderer.blur(guiGraphics, panelX, panelY, panelWidth, panelHeight);
            } catch (Throwable ignored) {
            }
        }

        BossTrophyFrame frame = getBossTrophyFrame();
        int outerBorder = frame != null ? frame.getOuterColor() : COL_OUTER_BORDER;
        int innerBorder = frame != null ? frame.getInnerColor() : COL_INNER_BORDER;
        drawFramedBox(guiGraphics, panelX, panelY, panelWidth, panelHeight, outerBorder, innerBorder, COL_PANEL_BG);

        if (frame != null) {
            if (frame == BossTrophyFrame.WARDEN) {
                renderWardenPulseTrim(guiGraphics, panelX + 2, panelY + 2, panelWidth - 4, panelHeight - 4, frame.getAccentColor());
            }
            renderCornerSigils(guiGraphics, panelX, panelY, panelWidth, panelHeight, frame.getAccentColor());
        }

        renderHeader(guiGraphics, mouseX, mouseY);
        renderStatsCard(guiGraphics);
        renderNextMilestoneBar(guiGraphics);
        renderTraitsPanel(guiGraphics, mouseX, mouseY);
        renderTimelinePanel(guiGraphics);

        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderTooltips(guiGraphics, mouseX, mouseY);
    }

    private void renderHeader(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        BossTrophyFrame frame = getBossTrophyFrame();
        if (frame != null) {
            drawFramedBox(
                    guiGraphics,
                    headerSlotX,
                    headerSlotY,
                    HEADER_SLOT_SIZE,
                    HEADER_SLOT_SIZE,
                    frame.getOuterColor(),
                    frame.getInnerColor(),
                    0xFF10131A
            );
            renderCornerSigils(guiGraphics, headerSlotX, headerSlotY, HEADER_SLOT_SIZE, HEADER_SLOT_SIZE, frame.getAccentColor());
            if (frame == BossTrophyFrame.WARDEN) {
                renderWardenPulseTrim(
                        guiGraphics,
                        headerSlotX + 2,
                        headerSlotY + 2,
                        HEADER_SLOT_SIZE - 4,
                        HEADER_SLOT_SIZE - 4,
                        frame.getAccentColor()
                );
            } else if (frame == BossTrophyFrame.ENDER_DRAGON) {
                renderDragonMotes(guiGraphics, headerSlotX, headerSlotY, HEADER_SLOT_SIZE);
            }
        } else {
            drawSimpleBox(guiGraphics, headerSlotX, headerSlotY, HEADER_SLOT_SIZE, HEADER_SLOT_SIZE, COL_GOLD_DIM, 0xFF10131A);
        }

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(headerSlotX + 4, headerSlotY + 4, 0.0f);
        guiGraphics.pose().scale(2.0f, 2.0f, 1.0f);
        guiGraphics.renderItem(stack, 0, 0);
        guiGraphics.pose().popPose();

        int titleX = headerSlotX + HEADER_SLOT_SIZE + 10;
        int titleMaxW = closeBtnX - titleX - 8;

        MutableComponent title = Component.empty();
        if (data != null && data.hasTrait(AwakenedTrait.SLAYERS_ECHO.getId()) && ModCommonConfig.isSlayersEchoEnabled()) {
            title.append(Component.literal("✦ ").withStyle(ChatFormatting.GOLD));
        }
        title.append(stack.getHoverName());
        String trimmedTitle = font.plainSubstrByWidth(title.getString(), Math.max(40, titleMaxW));
        guiGraphics.drawString(font, trimmedTitle, titleX, panelY + 11, COL_TEXT_PRIMARY, true);

        Component subtitle;
        if (data != null) {
            subtitle = Component.translatable(
                    "chronicle.screen.created_by",
                    data.creatorName(),
                    data.createdDay()
            );
        } else {
            subtitle = Component.translatable("chronicle.screen.untested");
        }
        guiGraphics.drawString(font, subtitle, titleX, panelY + 23, COL_TEXT_SECONDARY, false);

        if (hasExtraHeaderRow()) {
            int metaY = panelY + 35;
            int mottoMaxRight = panelX + panelWidth - 10;
            if (data != null && data.redeemed()) {
                Component badge = Component.translatable("chronicle.screen.redeemed_badge");
                int badgeW = font.width(badge) + 8;
                int badgeX = panelX + panelWidth - 10 - badgeW;
                drawSimpleBox(guiGraphics, badgeX, metaY - 1, badgeW, 11, COL_EMERALD_BORDER, COL_EMERALD_BG);
                guiGraphics.drawString(font, badge, badgeX + 4, metaY, COL_EMERALD, false);
                mottoMaxRight = badgeX - 6;
            }
            if (data != null && data.broken()) {
                Component badge = Component.translatable("chronicle.screen.broken_badge");
                int badgeW = font.width(badge) + 8;
                int badgeX = mottoMaxRight - badgeW;
                drawSimpleBox(guiGraphics, badgeX, metaY - 1, badgeW, 11, COL_CURSED_BORDER, COL_CURSED_BG);
                guiGraphics.drawString(font, badge, badgeX + 4, metaY, COL_CURSED_TEXT, false);
                mottoMaxRight = badgeX - 6;
            }
            if (data != null && data.masterMotto().isPresent() && !data.masterMotto().get().isEmpty()) {
                Component motto = Component.translatable("chronicle.screen.master_motto", data.masterMotto().get());
                String trimmedMotto = font.plainSubstrByWidth(motto.getString(), Math.max(30, mottoMaxRight - titleX));
                guiGraphics.drawString(
                        font,
                        Component.literal(trimmedMotto).withStyle(ChatFormatting.ITALIC),
                        titleX,
                        metaY,
                        COL_GOLD,
                        false
                );
            }
        }

        if (titleBtnW > 0) {
            boolean hasActive = data != null && data.activeTitle().isPresent();
            boolean hovered = isInRect(mouseX, mouseY, titleBtnX, titleBtnY, titleBtnW, TITLE_BTN_H);
            int borderCol = hovered ? COL_GOLD : (hasActive ? 0xFF3E7E8F : COL_CARD_BORDER);
            int bgCol = hovered ? 0xFF1E2634 : 0xFF121722;
            drawSimpleBox(guiGraphics, titleBtnX, titleBtnY, titleBtnW, TITLE_BTN_H, borderCol, bgCol);
            String labelText = font.plainSubstrByWidth(getTitleButtonLabel().getString(), Math.max(20, titleBtnW - 8));
            guiGraphics.drawString(font, labelText, titleBtnX + 5, titleBtnY + 3, hasActive ? COL_AQUA : COL_TEXT_MUTED, false);
        }

        for (DimBadgeHitbox badge : dimensionBadges) {
            drawSimpleBox(guiGraphics, badge.x(), badge.y(), badge.w(), badge.h(), badge.color(), 0xFF10141D);
            int labelW = font.width(badge.label());
            guiGraphics.drawString(font, badge.label(), badge.x() + (badge.w() - labelW) / 2, badge.y() + 3, badge.color(), false);
        }

        boolean closeHovered = isInRect(mouseX, mouseY, closeBtnX, closeBtnY, CLOSE_BTN_SIZE, CLOSE_BTN_SIZE);
        drawSimpleBox(guiGraphics, closeBtnX, closeBtnY, CLOSE_BTN_SIZE, CLOSE_BTN_SIZE, closeHovered ? COL_GOLD : COL_CARD_BORDER, 0xFF1C202B);
        guiGraphics.drawString(font, "×", closeBtnX + 4, closeBtnY + 3, closeHovered ? COL_GOLD : COL_TEXT_SECONDARY, false);

        guiGraphics.fill(panelX + 10, headerDividerY, panelX + panelWidth - 10, headerDividerY + 1, COL_CARD_BORDER);
    }

    private void renderStatsCard(GuiGraphics guiGraphics) {
        int cardX = traitsX;
        int cardY = this.bodyY;
        int cardW = traitsW;
        int cardH = statsCardH;

        drawSimpleBox(guiGraphics, cardX, cardY, cardW, cardH, COL_CARD_BORDER, COL_CARD_BG);
        guiGraphics.drawString(font, Component.translatable("chronicle.screen.stats_header"), cardX + 6, cardY + 3, COL_GOLD, false);
        guiGraphics.fill(cardX + 5, cardY + 13, cardX + cardW - 5, cardY + 14, COL_CARD_BORDER);

        int col1X = cardX + 7;
        int col2X = cardX + cardW / 2 + 3;
        int rowStartY = cardY + 16;
        int rowStep = 10;

        int kills = data != null ? data.totalKills() : 0;
        int undead = data != null ? data.undeadKills() : 0;
        int bosses = data != null ? data.bossKills() : 0;
        int blocks = data != null ? data.blocksMined() : 0;
        int deep = data != null ? data.deepBlocksMined() : 0;
        int ores = data != null ? data.oresMined() : 0;
        String absorbed = data != null ? String.format(Locale.ROOT, "%.0f", data.damageAbsorbed()) : "0";
        int repairs = data != null ? data.repairCount() : 0;

        drawStatPair(guiGraphics, col1X, rowStartY, "chronicle.stat.kills", Integer.toString(kills), cardW / 2 - 12);
        drawStatPair(guiGraphics, col2X, rowStartY, "chronicle.stat.undead", Integer.toString(undead), cardW / 2 - 12);

        drawStatPair(guiGraphics, col1X, rowStartY + rowStep, "chronicle.stat.bosses", Integer.toString(bosses), cardW / 2 - 12);
        drawStatPair(guiGraphics, col2X, rowStartY + rowStep, "chronicle.stat.blocks", Integer.toString(blocks), cardW / 2 - 12);

        drawStatPair(guiGraphics, col1X, rowStartY + rowStep * 2, "chronicle.stat.deep", Integer.toString(deep), cardW / 2 - 12);
        drawStatPair(guiGraphics, col2X, rowStartY + rowStep * 2, "chronicle.stat.ores", Integer.toString(ores), cardW / 2 - 12);

        drawStatPair(guiGraphics, col1X, rowStartY + rowStep * 3, "chronicle.stat.absorbed", absorbed, cardW / 2 - 12);
        drawStatPair(guiGraphics, col2X, rowStartY + rowStep * 3, "chronicle.stat.repairs", Integer.toString(repairs), cardW / 2 - 12);

        String epigraphKey = resolveEpigraphKey();
        if (epigraphKey != null) {
            guiGraphics.fill(cardX + 5, cardY + 55, cardX + cardW - 5, cardY + 56, COL_CARD_BORDER);
            Component epigraph = Component.translatable(epigraphKey);
            String trimmed = font.plainSubstrByWidth(epigraph.getString(), Math.max(20, cardW - 14));
            guiGraphics.drawString(font, Component.literal(trimmed).withStyle(ChatFormatting.ITALIC), cardX + 7, cardY + 57, COL_GOLD_DIM, false);
        }
    }

    private void drawStatPair(GuiGraphics guiGraphics, int x, int y, String labelKey, String value, int maxWidth) {
        Component label = Component.translatable(labelKey);
        int valW = font.width(value);
        String trimmedLabel = font.plainSubstrByWidth(label.getString(), Math.max(20, maxWidth - valW - 4));
        guiGraphics.drawString(font, trimmedLabel, x, y, COL_TEXT_SECONDARY, false);
        guiGraphics.drawString(font, value, x + maxWidth - valW, y, COL_TEXT_PRIMARY, false);
    }

    private void renderTraitsPanel(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        drawSimpleBox(guiGraphics, traitsX, traitsY, traitsW, traitsH, COL_CARD_BORDER, COL_CARD_BG);
        guiGraphics.drawString(font, Component.translatable("chronicle.screen.traits_header"), traitsX + 6, traitsY + 5, COL_GOLD, false);
        guiGraphics.fill(traitsX + 5, traitsY + 15, traitsX + traitsW - 5, traitsY + 16, COL_CARD_BORDER);

        int viewX = traitsX + 4;
        int viewY = traitsY + 18;
        int viewW = traitsW - 12;
        int viewH = traitsH - 22;
        if (viewH <= 0) {
            return;
        }

        if (applicableTraits.isEmpty()) {
            guiGraphics.drawCenteredString(
                    font,
                    Component.translatable("chronicle.screen.no_traits"),
                    traitsX + traitsW / 2,
                    viewY + viewH / 2 - 4,
                    COL_TEXT_MUTED
            );
            return;
        }

        guiGraphics.enableScissor(viewX, viewY, viewX + viewW, viewY + viewH);

        int drawY = viewY + 2 - Math.round(traitsScroll);
        int textMaxW = Math.max(40, viewW - 28);

        for (AwakenedTrait trait : applicableTraits) {
            boolean unlocked = data != null && data.hasTrait(trait.getId());
            int cardH;
            List<FormattedCharSequence> descLines = List.of();
            if (unlocked) {
                descLines = font.split(Component.translatable(trait.getDescriptionKey()), textMaxW);
                cardH = Math.max(28, 15 + descLines.size() * 9 + 5);
            } else {
                cardH = 33;
            }

            if (drawY + cardH >= viewY && drawY <= viewY + viewH) {
                boolean cursed = trait.isCursed();
                int borderColor = unlocked ? (cursed ? COL_CURSED_BORDER : COL_GOLD_DIM) : COL_CARD_BORDER;
                int bgColor = unlocked ? (cursed ? COL_CURSED_BG : 0xFF211E17) : 0xFF141821;
                drawSimpleBox(guiGraphics, viewX + 1, drawY, viewW - 2, cardH, borderColor, bgColor);

                guiGraphics.renderItem(new ItemStack(trait.getIconItem()), viewX + 4, drawY + 5);

                int contentX = viewX + 24;
                if (unlocked) {
                    boolean broken = data != null && data.broken();
                    ChatFormatting nameFormat = broken ? ChatFormatting.DARK_GRAY : (cursed ? ChatFormatting.RED : ChatFormatting.GOLD);
                    String prefix = cursed ? "☠ " : "★ ";
                    MutableComponent name = Component.literal(prefix).withStyle(nameFormat)
                            .append(Component.translatable(trait.getNameKey()).withStyle(nameFormat));
                    if (broken) {
                        name.append(Component.literal(" "))
                                .append(Component.translatable("chronicle.screen.trait_inactive_broken").withStyle(ChatFormatting.RED));
                    }
                    guiGraphics.drawString(font, name, contentX, drawY + 4, broken ? COL_TEXT_MUTED : (cursed ? COL_CURSED_TEXT : COL_GOLD), false);
                    int ly = drawY + 14;
                    for (FormattedCharSequence line : descLines) {
                        guiGraphics.drawString(font, line, contentX, ly, broken ? COL_TEXT_MUTED : COL_TEXT_PRIMARY, false);
                        ly += 9;
                    }
                } else {
                    guiGraphics.drawString(font, Component.translatable(trait.getNameKey()), contentX, drawY + 4, COL_TEXT_SECONDARY, false);

                    int current = trait.getCurrentProgress(data);
                    int target = trait.getTargetProgress();
                    Component progressLabel = Component.translatable(trait.getProgressKey(), Math.min(current, target), target);
                    guiGraphics.drawString(font, progressLabel, contentX, drawY + 14, COL_TEXT_MUTED, false);

                    int barX = contentX;
                    int barY = drawY + 25;
                    int barW = viewW - 30;
                    int barH = 4;
                    guiGraphics.fill(barX, barY, barX + barW, barY + barH, COL_BAR_TRACK);
                    int fillW = Math.round(barW * trait.getProgressRatio(data));
                    if (fillW > 0) {
                        guiGraphics.fill(barX, barY, barX + fillW, barY + barH, COL_GOLD);
                    }
                }
            }
            drawY += cardH + 4;
        }

        guiGraphics.disableScissor();

        float maxScroll = getMaxTraitsScroll();
        if (maxScroll > 0.0f) {
            int barX = traitsX + traitsW - 7;
            int barY = viewY;
            int barH = viewH;
            guiGraphics.fill(barX, barY, barX + 3, barY + barH, COL_BAR_TRACK);
            int thumbH = Math.max(16, Math.round((float) viewH * ((float) viewH / Math.max(viewH, traitsContentHeight))));
            int thumbY = barY + Math.round((barH - thumbH) * (traitsScroll / maxScroll));
            guiGraphics.fill(barX, thumbY, barX + 3, thumbY + thumbH, COL_GOLD);
        }
    }

    private void renderTimelinePanel(GuiGraphics guiGraphics) {
        drawSimpleBox(guiGraphics, timelineX, timelineY, timelineW, timelineH, COL_CARD_BORDER, COL_CARD_BG);
        guiGraphics.drawString(font, Component.translatable("chronicle.screen.timeline_header"), timelineX + 6, timelineY + 5, COL_GOLD, false);

        int count = data != null ? data.milestones().size() : 0;
        String countLabel = count + "/" + ItemChronicleData.MAX_MILESTONES;
        guiGraphics.drawString(font, countLabel, timelineX + timelineW - font.width(countLabel) - 7, timelineY + 5, COL_TEXT_MUTED, false);
        guiGraphics.fill(timelineX + 5, timelineY + 15, timelineX + timelineW - 5, timelineY + 16, COL_CARD_BORDER);

        int viewX = timelineX + 4;
        int viewY = timelineY + 18;
        int viewW = timelineW - 12;
        int viewH = timelineH - 22;
        if (viewH <= 0) {
            return;
        }

        if (data == null || data.milestones().isEmpty()) {
            List<FormattedCharSequence> emptyLines = font.split(Component.translatable("chronicle.screen.empty_timeline"), Math.max(40, viewW - 12));
            int ey = viewY + viewH / 2 - (emptyLines.size() * 5);
            for (FormattedCharSequence line : emptyLines) {
                int lw = font.width(line);
                guiGraphics.drawString(font, line, viewX + (viewW - lw) / 2, ey, COL_TEXT_MUTED, false);
                ey += 10;
            }
            return;
        }

        guiGraphics.enableScissor(viewX, viewY, viewX + viewW, viewY + viewH);

        int railX = viewX + 8;
        guiGraphics.fill(railX, viewY + 2, railX + 1, viewY + viewH - 2, COL_GOLD_DIM);

        int drawY = viewY + 4 - Math.round(timelineScroll);
        int textX = railX + 8;
        int textMaxW = Math.max(40, viewW - 22);

        for (ChronicleEvent event : data.milestones()) {
            List<FormattedCharSequence> lines = font.split(event.toDescriptionComponent(), textMaxW);
            int entryH = 12 + lines.size() * 9 + 6;
            if (drawY + entryH >= viewY && drawY <= viewY + viewH) {
                guiGraphics.fill(railX - 2, drawY + 2, railX + 3, drawY + 7, COL_GOLD);

                Component dayLabel = Component.translatable("chronicle.screen.day", event.day());
                guiGraphics.drawString(font, dayLabel, textX, drawY, COL_GOLD, false);

                int lineY = drawY + 11;
                for (FormattedCharSequence line : lines) {
                    guiGraphics.drawString(font, line, textX, lineY, COL_TEXT_PRIMARY, false);
                    lineY += 9;
                }
            }
            drawY += entryH + 2;
        }

        guiGraphics.disableScissor();

        float maxScroll = getMaxTimelineScroll();
        if (maxScroll > 0.0f) {
            int barX = timelineX + timelineW - 7;
            int barY = viewY;
            int barH = viewH;
            guiGraphics.fill(barX, barY, barX + 3, barY + barH, COL_BAR_TRACK);

            int thumbH = Math.max(16, Math.round((float) viewH * ((float) viewH / Math.max(viewH, timelineContentHeight))));
            int thumbY = barY + Math.round((barH - thumbH) * (timelineScroll / maxScroll));
            guiGraphics.fill(barX, thumbY, barX + 3, thumbY + thumbH, COL_GOLD);
        }
    }

    private void renderTooltips(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (isInRect(mouseX, mouseY, headerSlotX, headerSlotY, HEADER_SLOT_SIZE, HEADER_SLOT_SIZE)) {
            BossTrophyFrame frame = getBossTrophyFrame();
            if (frame != null) {
                guiGraphics.renderTooltip(
                        font,
                        Component.translatable("chronicle.screen.boss_frame", Component.translatable(frame.getNameKey()))
                                .withStyle(bossFrameChatColor(frame)),
                        mouseX,
                        mouseY
                );
                return;
            }
        }
        if (titleBtnW > 0 && isInRect(mouseX, mouseY, titleBtnX, titleBtnY, titleBtnW, TITLE_BTN_H)) {
            List<Component> lines = new ArrayList<>();
            if (data != null && data.activeTitle().isPresent()) {
                ChronicleTitle title = ChronicleTitle.byId(data.activeTitle().get());
                if (title != null) {
                    lines.add(Component.literal("«").append(Component.translatable(title.getNameKey())).append("»")
                            .withStyle(ChatFormatting.AQUA));
                    lines.add(Component.translatable(title.getDescriptionKey()).withStyle(ChatFormatting.GRAY));
                }
            }
            lines.add(Component.translatable("chronicle.screen.title_select_hint").withStyle(ChatFormatting.DARK_GRAY));
            guiGraphics.renderComponentTooltip(font, lines, mouseX, mouseY);
            return;
        }
        for (DimBadgeHitbox badge : dimensionBadges) {
            if (isInRect(mouseX, mouseY, badge.x(), badge.y(), badge.w(), badge.h())) {
                guiGraphics.renderTooltip(font, badge.tooltip(), mouseX, mouseY);
                return;
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        float delta = (float) (-scrollY * 14.0);
        if (isInRect(mouseX, mouseY, traitsX, traitsY, traitsW, traitsH)) {
            traitsScroll = Mth.clamp(traitsScroll + delta, 0.0f, getMaxTraitsScroll());
            return true;
        }
        if (isInRect(mouseX, mouseY, timelineX, timelineY, timelineW, timelineH)) {
            timelineScroll = Mth.clamp(timelineScroll + delta, 0.0f, getMaxTimelineScroll());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (isInRect(mouseX, mouseY, closeBtnX, closeBtnY, CLOSE_BTN_SIZE, CLOSE_BTN_SIZE)) {
                onClose();
                return true;
            }
            if (titleBtnW > 0 && isInRect(mouseX, mouseY, titleBtnX, titleBtnY, titleBtnW, TITLE_BTN_H)) {
                cycleActiveTitle();
                return true;
            }
            int traitsBarX = traitsX + traitsW - 9;
            int traitsViewY = traitsY + 18;
            int traitsViewH = traitsH - 22;
            if (getMaxTraitsScroll() > 0.0f && isInRect(mouseX, mouseY, traitsBarX, traitsViewY, 8, traitsViewH)) {
                draggingTraitsBar = true;
                updateTraitsScrollFromMouse(mouseY, traitsViewY, traitsViewH);
                return true;
            }
            int barX = timelineX + timelineW - 9;
            int viewY = timelineY + 18;
            int viewH = timelineH - 22;
            if (getMaxTimelineScroll() > 0.0f && isInRect(mouseX, mouseY, barX, viewY, 8, viewH)) {
                draggingTimelineBar = true;
                updateTimelineScrollFromMouse(mouseY, viewY, viewH);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingTraitsBar && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            int viewY = traitsY + 18;
            int viewH = traitsH - 22;
            updateTraitsScrollFromMouse(mouseY, viewY, viewH);
            return true;
        }
        if (draggingTimelineBar && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            int viewY = timelineY + 18;
            int viewH = timelineH - 22;
            updateTimelineScrollFromMouse(mouseY, viewY, viewH);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            draggingTraitsBar = false;
            draggingTimelineBar = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        InputConstants.Key pressed = InputConstants.getKey(keyCode, scanCode);
        if (ModKeyMappings.OPEN_CHRONICLE.get().isActiveAndMatches(pressed)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parentScreen);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void updateTitleButtonBounds() {
        if (data == null || data.unlockedTitles().isEmpty()) {
            this.titleBtnW = 0;
            return;
        }
        this.titleBtnX = panelX + 60;
        this.titleBtnY = panelY + 34 + (hasExtraHeaderRow() ? 14 : 0);
        int maxRight = dimensionBadges.isEmpty() ? closeBtnX - 6 : dimensionBadges.get(0).x() - 6;
        int maxW = Math.max(48, maxRight - titleBtnX);
        this.titleBtnW = Math.min(maxW, font.width(getTitleButtonLabel()) + 12);
    }

    private Component getTitleButtonLabel() {
        if (data != null && data.activeTitle().isPresent()) {
            ResourceLocation id = data.activeTitle().get();
            ChronicleTitle title = ChronicleTitle.byId(id);
            Component name = title != null
                    ? Component.translatable(title.getNameKey())
                    : Component.literal(id.getPath());
            return Component.literal("«").append(name).append("»");
        }
        return Component.translatable("chronicle.screen.no_title");
    }

    private void cycleActiveTitle() {
        if (data == null || data.unlockedTitles().isEmpty()) {
            return;
        }
        List<Optional<ResourceLocation>> options = new ArrayList<>(data.unlockedTitles().size() + 1);
        options.add(Optional.empty());
        for (ResourceLocation id : data.unlockedTitles()) {
            options.add(Optional.of(id));
        }
        int currentIdx = options.indexOf(data.activeTitle());
        Optional<ResourceLocation> nextTitle = options.get((currentIdx + 1) % options.size());
        this.data = data.withActiveTitle(nextTitle);
        this.stack.set(ModDataComponents.CHRONICLE.get(), this.data);
        updateTitleButtonBounds();
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
        }
        if (target.kind() >= 0) {
            PacketDistributor.sendToServer(new SelectTitlePayload(
                    target.kind(),
                    target.slotIndex(),
                    target.pedestalPos(),
                    nextTitle
            ));
        }
    }

    @Nullable
    private String resolveEpigraphKey() {
        if (data == null) {
            return null;
        }
        if (hasBothRadiantAndCursed(data)) {
            return "chronicle.screen.epigraph.twilight";
        }
        if (data.unlockedTraits().size() >= 3) {
            return "chronicle.screen.epigraph.paragon";
        }
        if (data.createdDay() == 0L) {
            return "chronicle.screen.epigraph.day_zero";
        }
        return null;
    }

    private static boolean hasBothRadiantAndCursed(ItemChronicleData data) {
        boolean hasRadiant = false;
        boolean hasCursed = false;
        for (ResourceLocation id : data.unlockedTraits()) {
            AwakenedTrait trait = TraitRegistry.byId(id);
            if (trait == null) {
                continue;
            }
            if (trait.isCursed()) {
                hasCursed = true;
            } else {
                hasRadiant = true;
            }
            if (hasRadiant && hasCursed) {
                return true;
            }
        }
        return false;
    }

    private void updateTraitsScrollFromMouse(double mouseY, int viewY, int viewH) {
        float maxScroll = getMaxTraitsScroll();
        if (maxScroll <= 0.0f || viewH <= 0) {
            return;
        }
        float ratio = Mth.clamp((float) ((mouseY - viewY) / (double) viewH), 0.0f, 1.0f);
        traitsScroll = ratio * maxScroll;
    }

    private void updateTimelineScrollFromMouse(double mouseY, int viewY, int viewH) {
        float maxScroll = getMaxTimelineScroll();
        if (maxScroll <= 0.0f || viewH <= 0) {
            return;
        }
        float ratio = Mth.clamp((float) ((mouseY - viewY) / (double) viewH), 0.0f, 1.0f);
        timelineScroll = ratio * maxScroll;
    }

    private float getMaxTraitsScroll() {
        int viewH = Math.max(0, traitsH - 22);
        return Math.max(0.0f, traitsContentHeight - viewH);
    }

    private float getMaxTimelineScroll() {
        int viewH = Math.max(0, timelineH - 22);
        return Math.max(0.0f, timelineContentHeight - viewH);
    }

    private void renderNextMilestoneBar(GuiGraphics guiGraphics) {
        int x = traitsX;
        int y = milestoneBarY;
        int w = traitsW;
        int h = MILESTONE_BAR_H;

        drawSimpleBox(guiGraphics, x, y, w, h, COL_CARD_BORDER, COL_CARD_BG);

        String bestNameKey = null;
        int bestCurrent = 0;
        int bestTarget = 1;
        float bestRatio = -1.0f;
        boolean bestIsTitle = false;

        for (AwakenedTrait trait : applicableTraits) {
            if (data != null && data.hasTrait(trait.getId())) {
                continue;
            }
            float ratio = trait.getProgressRatio(data);
            if (ratio > bestRatio) {
                bestRatio = ratio;
                bestNameKey = trait.getNameKey();
                bestCurrent = trait.getCurrentProgress(data);
                bestTarget = trait.getTargetProgress();
                bestIsTitle = false;
            }
        }

        for (ChronicleTitle title : ChronicleTitle.values()) {
            if (!title.isTrackableProgress() || (data != null && data.hasTitle(title.getId()))) {
                continue;
            }
            float ratio = title.getProgressRatio(data);
            if (ratio > bestRatio) {
                bestRatio = ratio;
                bestNameKey = title.getNameKey();
                bestCurrent = title.getCurrentProgress(data);
                bestTarget = title.getTargetProgress();
                bestIsTitle = true;
            }
        }

        if (bestNameKey == null) {
            Component done = Component.translatable("chronicle.screen.next_milestone_complete");
            String trimmed = font.plainSubstrByWidth(done.getString(), Math.max(40, w - 12));
            guiGraphics.drawString(font, trimmed, x + 6, y + 5, COL_EMERALD, false);
            return;
        }

        int pct = Math.min(100, Math.round(bestRatio * 100.0f));
        Component label = Component.translatable(
                "chronicle.screen.next_milestone",
                Component.translatable(bestNameKey),
                Math.min(bestCurrent, bestTarget),
                bestTarget,
                pct
        );
        String trimmed = font.plainSubstrByWidth(label.getString(), Math.max(40, w - 12));
        guiGraphics.drawString(font, trimmed, x + 6, y + 3, bestIsTitle ? COL_AQUA : COL_GOLD, false);

        int barX = x + 6;
        int barY = y + 13;
        int barW = w - 12;
        guiGraphics.fill(barX, barY, barX + barW, barY + 2, COL_BAR_TRACK);
        int fillW = Math.round(barW * Mth.clamp(bestRatio, 0.0f, 1.0f));
        if (fillW > 0) {
            guiGraphics.fill(barX, barY, barX + fillW, barY + 2, bestIsTitle ? COL_AQUA : COL_GOLD);
        }
    }

    private boolean hasExtraHeaderRow() {
        if (data == null) {
            return false;
        }
        return (data.masterMotto().isPresent() && !data.masterMotto().get().isEmpty())
                || data.redeemed()
                || data.broken();
    }

    @Nullable
    private BossTrophyFrame getBossTrophyFrame() {
        if (data == null || data.bossFrame().isEmpty()) {
            return null;
        }
        return BossTrophyFrame.byId(data.bossFrame().get());
    }

    private static ChatFormatting bossFrameChatColor(BossTrophyFrame frame) {
        return switch (frame) {
            case ENDER_DRAGON -> ChatFormatting.LIGHT_PURPLE;
            case WITHER -> ChatFormatting.RED;
            case WARDEN -> ChatFormatting.AQUA;
            case ABYSSAL_SOVEREIGN -> ChatFormatting.GOLD;
        };
    }

    private static void renderCornerSigils(GuiGraphics guiGraphics, int x, int y, int w, int h, int color) {
        int arm = 5;
        guiGraphics.fill(x, y, x + arm, y + 1, color);
        guiGraphics.fill(x, y, x + 1, y + arm, color);
        guiGraphics.fill(x + w - arm, y, x + w, y + 1, color);
        guiGraphics.fill(x + w - 1, y, x + w, y + arm, color);
        guiGraphics.fill(x, y + h - 1, x + arm, y + h, color);
        guiGraphics.fill(x, y + h - arm, x + 1, y + h, color);
        guiGraphics.fill(x + w - arm, y + h - 1, x + w, y + h, color);
        guiGraphics.fill(x + w - 1, y + h - arm, x + w, y + h, color);
    }

    private static void renderWardenPulseTrim(GuiGraphics guiGraphics, int x, int y, int w, int h, int accentColor) {
        float pulse = 0.5f + 0.5f * Mth.sin((float) (System.currentTimeMillis() / 380.0));
        int alpha = Mth.clamp(Math.round(Mth.lerp(pulse, 55.0f, 220.0f)), 0, 255);
        int col = (alpha << 24) | (accentColor & 0x00FFFFFF);
        guiGraphics.fill(x, y, x + w, y + 1, col);
        guiGraphics.fill(x, y + h - 1, x + w, y + h, col);
        guiGraphics.fill(x, y, x + 1, y + h, col);
        guiGraphics.fill(x + w - 1, y, x + w, y + h, col);
    }

    private static void renderDragonMotes(GuiGraphics guiGraphics, int slotX, int slotY, int slotSize) {
        double t = System.currentTimeMillis() / 900.0;
        float cx = slotX + slotSize * 0.5f;
        float cy = slotY + slotSize * 0.5f;
        float radius = slotSize * 0.56f;
        for (int i = 0; i < 6; i++) {
            double angle = t + (Math.PI * 2.0 * i) / 6.0;
            int mx = Math.round(cx + (float) Math.cos(angle) * radius);
            int my = Math.round(cy + (float) Math.sin(angle * 1.15) * radius);
            int col = (i % 2 == 0) ? 0xCC9B4DFF : 0xCCE3B84F;
            guiGraphics.fill(mx - 1, my - 1, mx + 1, my + 1, col);
        }
    }

    private static void drawFramedBox(
            GuiGraphics guiGraphics,
            int x,
            int y,
            int w,
            int h,
            int outerBorder,
            int innerBorder,
            int fill
    ) {
        guiGraphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF07080C);
        guiGraphics.fill(x, y, x + w, y + h, outerBorder);
        guiGraphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, innerBorder);
        guiGraphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, fill);
        guiGraphics.fill(x + 2, y + 2, x + w - 2, y + 3, 0x26FFFFFF);
        guiGraphics.fill(x + 2, y + 2, x + 3, y + h - 2, 0x1EFFFFFF);
        guiGraphics.fill(x + 2, y + h - 3, x + w - 2, y + h - 2, 0x55000000);
        guiGraphics.fill(x + w - 3, y + 2, x + w - 2, y + h - 2, 0x44000000);
        renderCornerSigils(guiGraphics, x + 2, y + 2, w - 4, h - 4, 0x66D8B04A);
    }

    private static void drawSimpleBox(GuiGraphics guiGraphics, int x, int y, int w, int h, int border, int fill) {
        guiGraphics.fill(x, y, x + w, y + h, 0xFF0A0C12);
        guiGraphics.fill(x, y, x + w - 1, y + h - 1, border);
        guiGraphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
        guiGraphics.fill(x + 1, y + 1, x + w - 1, y + 2, 0x16FFFFFF);
        guiGraphics.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, 0x33000000);
    }

    private static boolean isInRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static String shortDimensionTag(String dimId) {
        return switch (dimId) {
            case "minecraft:overworld" -> "OW";
            case "minecraft:the_nether" -> "NE";
            case "minecraft:the_end" -> "EN";
            default -> {
                int colon = dimId.indexOf(':');
                String path = colon >= 0 ? dimId.substring(colon + 1) : dimId;
                String cleaned = path.replaceAll("[^a-zA-Z0-9]", "");
                if (cleaned.length() >= 2) {
                    yield cleaned.substring(0, 2).toUpperCase(Locale.ROOT);
                }
                yield cleaned.isEmpty() ? "?" : cleaned.toUpperCase(Locale.ROOT);
            }
        };
    }

    private static int dimensionColor(String dimId) {
        return switch (dimId) {
            case "minecraft:overworld" -> 0xFF4CD97B;
            case "minecraft:the_nether" -> 0xFFE8634B;
            case "minecraft:the_end" -> 0xFFB87BFF;
            default -> 0xFF66B3FF;
        };
    }
}
