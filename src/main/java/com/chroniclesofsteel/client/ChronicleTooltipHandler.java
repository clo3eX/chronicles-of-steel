package com.chroniclesofsteel.client;

import com.chroniclesofsteel.config.ModClientConfig;
import com.chroniclesofsteel.config.ModCommonConfig;
import com.chroniclesofsteel.data.ChronicleEligibility;
import com.chroniclesofsteel.data.ItemChronicleData;
import com.chroniclesofsteel.data.ModDataComponents;
import com.chroniclesofsteel.title.BossTrophyFrame;
import com.chroniclesofsteel.title.ChronicleTitle;
import com.chroniclesofsteel.trait.AwakenedTrait;
import com.chroniclesofsteel.trait.ForgedUnityService;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.List;
import java.util.Locale;

public final class ChronicleTooltipHandler {
    private ChronicleTooltipHandler() {
    }

    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!ChronicleEligibility.isEligible(stack)) {
            return;
        }

        List<Component> tooltip = event.getToolTip();
        ItemChronicleData data = stack.get(ModDataComponents.CHRONICLE.get());

        if (data != null) {
            int insertIndex = tooltip.isEmpty() ? 0 : 1;
            if (data.activeTitle().isPresent()) {
                ChronicleTitle title = ChronicleTitle.byId(data.activeTitle().get());
                if (title != null) {
                    tooltip.add(insertIndex++, Component.literal("«")
                            .append(Component.translatable(title.getNameKey()))
                            .append("»")
                            .withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC));
                }
            }
            if (data.hasTrait(AwakenedTrait.SLAYERS_ECHO.getId()) && !data.broken() && ModCommonConfig.isSlayersEchoEnabled()) {
                tooltip.add(insertIndex, Component.translatable("chronicle.tooltip.slayers_prefix")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            }
            if (data.broken()) {
                tooltip.add(insertIndex, Component.translatable("chronicle.tooltip.broken_relic")
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                tooltip.add(insertIndex + 1, Component.translatable("chronicle.tooltip.broken_relic_hint")
                        .withStyle(ChatFormatting.DARK_RED));
            }
        }

        if (data != null) {
            tooltip.add(Component.translatable(
                    "chronicle.tooltip.creator",
                    Component.literal(data.creatorName()).withStyle(ChatFormatting.WHITE),
                    Component.literal(Long.toString(data.createdDay())).withStyle(ChatFormatting.YELLOW)
            ).withStyle(ChatFormatting.GRAY));

            if (data.masterMotto().isPresent() && !data.masterMotto().get().isEmpty()) {
                tooltip.add(Component.translatable(
                        "chronicle.tooltip.master_motto",
                        data.masterMotto().get()
                ).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
            }

            if (data.bossFrame().isPresent()) {
                ResourceLocation frameId = data.bossFrame().get();
                BossTrophyFrame frame = BossTrophyFrame.byId(frameId);
                Component frameName = frame != null
                        ? Component.translatable(frame.getNameKey())
                        : Component.literal(frameId.toString());
                tooltip.add(Component.translatable("chronicle.tooltip.boss_frame", frameName)
                        .withStyle(bossFrameFormatting(frame)));
            }

            if (data.redeemed()) {
                tooltip.add(Component.translatable("chronicle.tooltip.redeemed")
                        .withStyle(ChatFormatting.GREEN));
            }

            if (ModClientConfig.showTraitsInCompactTooltip() && !data.unlockedTraits().isEmpty()) {
                MutableComponent traitsLine = Component.empty();
                boolean first = true;
                for (AwakenedTrait trait : AwakenedTrait.values()) {
                    if (data.hasTrait(trait.getId())) {
                        if (!first) {
                            traitsLine.append(Component.literal(", ").withStyle(ChatFormatting.DARK_GRAY));
                        }
                        ChatFormatting color = data.broken()
                                ? ChatFormatting.DARK_GRAY
                                : (trait.isCursed() ? ChatFormatting.RED : ChatFormatting.GOLD);
                        String icon = trait.isCursed() ? "☠ " : "★ ";
                        MutableComponent nameComp = Component.translatable(trait.getNameKey()).withStyle(color);
                        if (data.broken()) {
                            nameComp = nameComp.withStyle(ChatFormatting.STRIKETHROUGH);
                        }
                        traitsLine.append(Component.literal(icon).withStyle(color))
                                .append(nameComp);
                        first = false;
                    }
                }
                if (!first) {
                    tooltip.add(traitsLine);
                }
            }

            if (Screen.hasShiftDown()) {
                addShiftSummary(tooltip, data);
            }
        }

        if (Screen.hasShiftDown() && ChronicleEligibility.isArmor(stack) && ModCommonConfig.isForgedUnityEnabled()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                int count = ForgedUnityService.countMatchingPieces(mc.player, stack);
                if (ForgedUnityService.hasForgedUnity(mc.player) && count == 4) {
                    tooltip.add(Component.translatable("chronicle.tooltip.forged_unity_active")
                            .withStyle(ChatFormatting.GREEN));
                } else {
                    tooltip.add(Component.translatable("chronicle.tooltip.forged_unity_progress", count, 4)
                            .withStyle(ChatFormatting.GRAY));
                }
            }
        }

        if (ModClientConfig.showTooltipHint()) {
            Component keyName = ModKeyMappings.OPEN_CHRONICLE.get().getTranslatedKeyMessage();
            tooltip.add(Component.translatable("chronicle.tooltip.hint", keyName)
                    .withStyle(ChatFormatting.DARK_GRAY));
            if (data != null && !Screen.hasShiftDown()) {
                tooltip.add(Component.translatable("chronicle.tooltip.shift_hint")
                        .withStyle(ChatFormatting.DARK_GRAY));
            }
        }
    }

    private static void addShiftSummary(List<Component> tooltip, ItemChronicleData data) {
        if (data.totalKills() > 0) {
            tooltip.add(Component.translatable(
                    "chronicle.tooltip.summary.combat",
                    data.totalKills(),
                    data.undeadKills(),
                    data.bossKills()
            ).withStyle(ChatFormatting.GRAY));
        }
        if (data.blocksMined() > 0) {
            tooltip.add(Component.translatable(
                    "chronicle.tooltip.summary.mining",
                    data.blocksMined(),
                    data.deepBlocksMined(),
                    data.oresMined()
            ).withStyle(ChatFormatting.GRAY));
        }
        if (data.damageAbsorbed() > 0.0f || data.repairCount() > 0) {
            String absorbed = String.format(Locale.ROOT, "%.0f", data.damageAbsorbed());
            tooltip.add(Component.translatable(
                    "chronicle.tooltip.summary.defense",
                    absorbed,
                    data.repairCount()
            ).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable(
                "chronicle.tooltip.summary.dimensions",
                data.visitedDimensions().size()
        ).withStyle(ChatFormatting.GRAY));
    }

    private static ChatFormatting bossFrameFormatting(BossTrophyFrame frame) {
        if (frame == null) {
            return ChatFormatting.GOLD;
        }
        return switch (frame) {
            case ENDER_DRAGON -> ChatFormatting.LIGHT_PURPLE;
            case WITHER -> ChatFormatting.RED;
            case WARDEN -> ChatFormatting.AQUA;
            case ABYSSAL_SOVEREIGN -> ChatFormatting.GOLD;
        };
    }
}
