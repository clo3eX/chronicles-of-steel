package com.chroniclesofsteel.client;

import com.chroniclesofsteel.block.ArmoryStandBlockEntity;
import com.chroniclesofsteel.config.ModClientConfig;
import com.chroniclesofsteel.data.ItemChronicleData;
import com.chroniclesofsteel.data.ModDataComponents;
import com.chroniclesofsteel.title.BossTrophyFrame;
import com.chroniclesofsteel.title.ChronicleTitle;
import com.mojang.blaze3d.platform.InputConstants;
import dev.elifian.chaoslib.common.client.render.ChaosGuiBlurRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

public class ArmoryScreen extends Screen {
    private static final int COL_BACKDROP = 0xAA0A0B10;
    private static final int COL_OUTER_BORDER = 0xFF8A6D3B;
    private static final int COL_INNER_BORDER = 0xFF2C2419;
    private static final int COL_PANEL_BG = 0xF513161E;
    private static final int COL_CARD_BG = 0xFF1A1E29;
    private static final int COL_CARD_EMPTY_BG = 0xFF131620;
    private static final int COL_CARD_HOVER_BG = 0xFF222838;
    private static final int COL_CARD_BORDER = 0xFF30384B;
    private static final int COL_GOLD = 0xFFD8B04A;
    private static final int COL_GOLD_DIM = 0xFF7D632B;
    private static final int COL_AQUA = 0xFF55FFFF;
    private static final int COL_EMERALD = 0xFF3FD98A;
    private static final int COL_TEXT_PRIMARY = 0xFFEEE8D8;
    private static final int COL_TEXT_SECONDARY = 0xFFA6B0C2;
    private static final int COL_TEXT_MUTED = 0xFF6F788C;

    private static final int CLOSE_BTN_SIZE = 14;
    private static final int GRID_COLS = 2;
    private static final int GRID_ROWS = 3;
    private static final int GRID_GAP = 6;

    private final BlockPos pos;
    @Nullable
    private final ArmoryStandBlockEntity armory;

    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;
    private int closeBtnX;
    private int closeBtnY;
    private int gridX;
    private int gridY;
    private int cardW;
    private int cardH;

    public ArmoryScreen(BlockPos pos) {
        super(Component.translatable("chronicle.screen.armory_title"));
        this.pos = pos == null ? BlockPos.ZERO : pos.immutable();
        Minecraft mc = Minecraft.getInstance();
        this.armory = (mc.level != null && mc.level.getBlockEntity(this.pos) instanceof ArmoryStandBlockEntity be) ? be : null;
    }

    @Override
    protected void init() {
        this.panelWidth = Mth.clamp(this.width - 24, 300, 420);
        this.panelHeight = Mth.clamp(this.height - 24, 214, 260);
        this.panelX = (this.width - this.panelWidth) / 2;
        this.panelY = (this.height - this.panelHeight) / 2;

        this.closeBtnX = this.panelX + this.panelWidth - CLOSE_BTN_SIZE - 8;
        this.closeBtnY = this.panelY + 8;

        this.gridX = this.panelX + 10;
        this.gridY = this.panelY + 58;
        int gridW = this.panelWidth - 20;
        int gridH = this.panelHeight - 68;
        this.cardW = (gridW - GRID_GAP * (GRID_COLS - 1)) / GRID_COLS;
        this.cardH = (gridH - GRID_GAP * (GRID_ROWS - 1)) / GRID_ROWS;
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Flat backdrop avoids the 1.21.1 double-blur crash when layered over other UI states.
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

        drawFramedBox(guiGraphics, panelX, panelY, panelWidth, panelHeight, COL_OUTER_BORDER, COL_INNER_BORDER, COL_PANEL_BG);
        renderHeader(guiGraphics, mouseX, mouseY);
        renderSlotCards(guiGraphics, mouseX, mouseY);

        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderCardTooltip(guiGraphics, mouseX, mouseY);
    }

    private void renderHeader(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        int leftX = panelX + 10;
        int maxTextW = closeBtnX - leftX - 8;

        Component title = Component.translatable("chronicle.screen.armory_title");
        String trimmedTitle = font.plainSubstrByWidth(title.getString(), Math.max(40, maxTextW));
        guiGraphics.drawString(font, trimmedTitle, leftX, panelY + 9, COL_GOLD, true);

        int totalScore = armory != null ? armory.computeTotalLegacyScore() : 0;
        Component scoreLine = Component.translatable("chronicle.screen.armory_score", totalScore);
        guiGraphics.drawString(font, scoreLine, leftX, panelY + 21, COL_TEXT_SECONDARY, false);

        int bannerX = leftX;
        int bannerY = panelY + 34;
        int bannerW = panelWidth - 20;
        int bannerH = 16;

        boolean unityActive = armory != null && armory.hasForgedUnity();
        if (unityActive) {
            String masterName = armory.getUnityMasterName().orElse("");
            drawSimpleBox(guiGraphics, bannerX, bannerY, bannerW, bannerH, COL_GOLD, 0xFF241E12);
            Component unityText = Component.translatable("chronicle.screen.armory_unity_active", masterName);
            String trimmed = font.plainSubstrByWidth(unityText.getString(), Math.max(40, bannerW - 10));
            guiGraphics.drawString(font, trimmed, bannerX + 5, bannerY + 4, COL_GOLD, false);
        } else {
            int progress = computeUnityProgress();
            drawSimpleBox(guiGraphics, bannerX, bannerY, bannerW, bannerH, COL_CARD_BORDER, 0xFF141720);
            Component unityText = Component.translatable("chronicle.screen.armory_unity_inactive", progress, 4);
            String trimmed = font.plainSubstrByWidth(unityText.getString(), Math.max(40, bannerW - 10));
            guiGraphics.drawString(font, trimmed, bannerX + 5, bannerY + 4, COL_TEXT_MUTED, false);
        }

        boolean closeHovered = isInRect(mouseX, mouseY, closeBtnX, closeBtnY, CLOSE_BTN_SIZE, CLOSE_BTN_SIZE);
        drawSimpleBox(guiGraphics, closeBtnX, closeBtnY, CLOSE_BTN_SIZE, CLOSE_BTN_SIZE, closeHovered ? COL_GOLD : COL_CARD_BORDER, 0xFF1C202B);
        guiGraphics.drawString(font, "×", closeBtnX + 4, closeBtnY + 3, closeHovered ? COL_GOLD : COL_TEXT_SECONDARY, false);

        guiGraphics.fill(panelX + 10, panelY + 53, panelX + panelWidth - 10, panelY + 54, COL_CARD_BORDER);
    }

    private void renderSlotCards(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        for (int slot = 0; slot < ArmoryStandBlockEntity.SLOT_COUNT; slot++) {
            int col = slot % GRID_COLS;
            int row = slot / GRID_COLS;
            int cx = gridX + col * (cardW + GRID_GAP);
            int cy = gridY + row * (cardH + GRID_GAP);

            ItemStack stack = armory != null ? armory.getItem(slot) : ItemStack.EMPTY;
            boolean occupied = !stack.isEmpty();
            boolean hovered = occupied && isInRect(mouseX, mouseY, cx, cy, cardW, cardH);

            ItemChronicleData data = occupied ? stack.get(ModDataComponents.CHRONICLE.get()) : null;
            BossTrophyFrame frame = (data != null && data.bossFrame().isPresent())
                    ? BossTrophyFrame.byId(data.bossFrame().get())
                    : null;

            int borderCol = hovered
                    ? COL_GOLD
                    : (frame != null ? frame.getOuterColor() : COL_CARD_BORDER);
            int bgCol = occupied
                    ? (hovered ? COL_CARD_HOVER_BG : COL_CARD_BG)
                    : COL_CARD_EMPTY_BG;
            drawSimpleBox(guiGraphics, cx, cy, cardW, cardH, borderCol, bgCol);

            Component slotLabel = Component.translatable("chronicle.screen.armory_slot." + slot);
            if (!occupied) {
                guiGraphics.drawString(font, slotLabel, cx + 7, cy + 7, COL_TEXT_MUTED, false);
                Component emptyText = Component.translatable("chronicle.screen.armory_slot_empty");
                guiGraphics.drawString(font, emptyText, cx + 7, cy + cardH / 2 + 2, COL_TEXT_MUTED, false);
                continue;
            }

            int iconBoxSize = 24;
            int iconBoxX = cx + 6;
            int iconBoxY = cy + (cardH - iconBoxSize) / 2;
            int iconBorder = frame != null ? frame.getAccentColor() : COL_GOLD_DIM;
            drawSimpleBox(guiGraphics, iconBoxX, iconBoxY, iconBoxSize, iconBoxSize, iconBorder, 0xFF10131A);
            guiGraphics.renderItem(stack, iconBoxX + 4, iconBoxY + 4);

            int textX = iconBoxX + iconBoxSize + 7;
            int textW = Math.max(30, cx + cardW - textX - 6);

            int topY = cy + 6;
            if (data != null && data.redeemed()) {
                int markW = font.width("✦");
                guiGraphics.drawString(font, "✦", cx + cardW - markW - 6, topY, COL_EMERALD, false);
                String trimmedSlot = font.plainSubstrByWidth(slotLabel.getString(), Math.max(20, textW - markW - 4));
                guiGraphics.drawString(font, trimmedSlot, textX, topY, COL_TEXT_MUTED, false);
            } else {
                String trimmedSlot = font.plainSubstrByWidth(slotLabel.getString(), textW);
                guiGraphics.drawString(font, trimmedSlot, textX, topY, COL_TEXT_MUTED, false);
            }

            String trimmedName = font.plainSubstrByWidth(stack.getHoverName().getString(), textW);
            guiGraphics.drawString(font, trimmedName, textX, cy + 18, COL_TEXT_PRIMARY, true);

            int metaY = cy + 31;
            if (data == null) {
                String trimmedUntested = font.plainSubstrByWidth(
                        Component.translatable("chronicle.screen.untested").getString(),
                        textW
                );
                guiGraphics.drawString(font, trimmedUntested, textX, metaY, COL_TEXT_MUTED, false);
            } else if (data.activeTitle().isPresent()) {
                ChronicleTitle title = ChronicleTitle.byId(data.activeTitle().get());
                Component titleComp = title != null
                        ? Component.literal("«").append(Component.translatable(title.getNameKey())).append("»")
                        : Component.literal("«" + data.activeTitle().get().getPath() + "»");
                String trimmedTitle = font.plainSubstrByWidth(titleComp.getString(), textW);
                guiGraphics.drawString(font, trimmedTitle, textX, metaY, COL_AQUA, false);
            } else {
                Component scoreComp = Component.translatable("chronicle.tome.legacy_score", data.computeLegacyScore());
                String trimmedScore = font.plainSubstrByWidth(scoreComp.getString(), textW);
                guiGraphics.drawString(font, trimmedScore, textX, metaY, COL_GOLD, false);
            }
        }
    }

    private void renderCardTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        int hoveredSlot = getSlotAt(mouseX, mouseY);
        if (hoveredSlot >= 0 && armory != null && !armory.getItem(hoveredSlot).isEmpty()) {
            guiGraphics.renderTooltip(font, Component.translatable("chronicle.screen.armory_slot_hint"), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (isInRect(mouseX, mouseY, closeBtnX, closeBtnY, CLOSE_BTN_SIZE, CLOSE_BTN_SIZE)) {
                onClose();
                return true;
            }
            int clickedSlot = getSlotAt(mouseX, mouseY);
            if (clickedSlot >= 0 && armory != null) {
                ItemStack slotItem = armory.getItem(clickedSlot);
                if (!slotItem.isEmpty() && this.minecraft != null) {
                    this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                    this.minecraft.setScreen(new ChronicleScreen(slotItem, this, ChronicleScreen.TitleTarget.readOnly()));
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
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
    public boolean isPauseScreen() {
        return false;
    }

    private int getSlotAt(double mouseX, double mouseY) {
        for (int slot = 0; slot < ArmoryStandBlockEntity.SLOT_COUNT; slot++) {
            int col = slot % GRID_COLS;
            int row = slot / GRID_COLS;
            int cx = gridX + col * (cardW + GRID_GAP);
            int cy = gridY + row * (cardH + GRID_GAP);
            if (isInRect(mouseX, mouseY, cx, cy, cardW, cardH)) {
                return slot;
            }
        }
        return -1;
    }

    private int computeUnityProgress() {
        if (armory == null) {
            return 0;
        }
        int best = 0;
        for (int i = 0; i < 4; i++) {
            ItemChronicleData data = armory.getItem(i).get(ModDataComponents.CHRONICLE.get());
            if (data == null || data.creatorName().isEmpty() || data.unlockedTraits().isEmpty()) {
                continue;
            }
            String creator = data.creatorName();
            int matches = 0;
            for (int j = 0; j < 4; j++) {
                ItemChronicleData other = armory.getItem(j).get(ModDataComponents.CHRONICLE.get());
                if (other != null && !other.unlockedTraits().isEmpty() && creator.equals(other.creatorName())) {
                    matches++;
                }
            }
            if (matches > best) {
                best = matches;
            }
        }
        return best;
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
        int arm = 5;
        int corner = 0x66D8B04A;
        guiGraphics.fill(x + 2, y + 2, x + 2 + arm, y + 3, corner);
        guiGraphics.fill(x + 2, y + 2, x + 3, y + 2 + arm, corner);
        guiGraphics.fill(x + w - 2 - arm, y + 2, x + w - 2, y + 3, corner);
        guiGraphics.fill(x + w - 3, y + 2, x + w - 2, y + 2 + arm, corner);
        guiGraphics.fill(x + 2, y + h - 3, x + 2 + arm, y + h - 2, corner);
        guiGraphics.fill(x + 2, y + h - 2 - arm, x + 3, y + h - 2, corner);
        guiGraphics.fill(x + w - 2 - arm, y + h - 3, x + w - 2, y + h - 2, corner);
        guiGraphics.fill(x + w - 3, y + h - 2 - arm, x + w - 2, y + h - 2, corner);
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
}
