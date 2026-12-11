package com.chroniclesofsteel.ritual;

import com.chroniclesofsteel.data.ChronicleEvent;
import com.chroniclesofsteel.data.ItemChronicleData;
import com.chroniclesofsteel.data.ModDataComponents;
import com.chroniclesofsteel.title.BossTrophyFrame;
import com.chroniclesofsteel.title.ChronicleTitle;
import com.chroniclesofsteel.trait.AwakenedTrait;
import com.chroniclesofsteel.trait.TraitRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class TomeExportService {
    private static final int MILESTONES_PER_PAGE = 4;

    private TomeExportService() {
    }

    public static ItemStack exportItemToBook(ItemStack relicStack, String authorName) {
        if (relicStack == null || relicStack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemChronicleData data = relicStack.get(ModDataComponents.CHRONICLE.get());
        if (data == null) {
            return ItemStack.EMPTY;
        }

        List<Filterable<Component>> pages = new ArrayList<>();
        pages.add(Filterable.passThrough(buildRelicCoverPage(relicStack, data)));
        pages.add(Filterable.passThrough(buildStatsAndTraitsPage(data)));
        appendMilestonesPages(pages, data);

        String title = clampTitle(relicStack.getHoverName().getString(), "Chronicle");
        String safeAuthor = (authorName == null || authorName.isBlank()) ? data.creatorName() : authorName;
        return createWrittenBook(title, safeAuthor, pages);
    }

    public static ItemStack exportArmoryToBook(
            List<ItemStack> slots,
            boolean forgedUnity,
            String unityMaster,
            int totalScore,
            String authorName
    ) {
        List<ItemStack> safeSlots = slots == null ? List.of() : slots;
        List<Filterable<Component>> pages = new ArrayList<>();
        pages.add(Filterable.passThrough(buildArmoryCoverPage(safeSlots, forgedUnity, unityMaster, totalScore)));

        for (ItemStack slotStack : safeSlots) {
            if (slotStack != null && !slotStack.isEmpty()) {
                pages.add(Filterable.passThrough(buildArmorySlotPage(slotStack)));
            }
        }

        String rawTitle = (unityMaster != null && !unityMaster.isBlank())
                ? unityMaster + "'s Armory"
                : "Armory Chronicle";
        String title = clampTitle(rawTitle, "Armory Chronicle");
        String safeAuthor = (authorName == null || authorName.isBlank())
                ? ((unityMaster != null && !unityMaster.isBlank()) ? unityMaster : "Chronicler")
                : authorName;
        return createWrittenBook(title, safeAuthor, pages);
    }

    private static Component buildRelicCoverPage(ItemStack relicStack, ItemChronicleData data) {
        MutableComponent page = Component.empty();
        page.append(relicStack.getHoverName().copy().withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));

        if (data.activeTitle().isPresent()) {
            ChronicleTitle title = ChronicleTitle.byId(data.activeTitle().get());
            if (title != null) {
                page.append("\n").append(
                        Component.literal("«").append(Component.translatable(title.getNameKey())).append("»")
                                .withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC)
                );
            }
        }

        page.append("\n\n").append(
                Component.translatable("chronicle.screen.created_by", data.creatorName(), data.createdDay())
                        .withStyle(ChatFormatting.DARK_GRAY)
        );

        if (data.masterMotto().isPresent() && !data.masterMotto().get().isEmpty()) {
            page.append("\n").append(
                    Component.translatableWithFallback("chronicle.tome.master_motto", "Mark: \"%1$s\"", data.masterMotto().get())
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC)
            );
        }

        if (data.bossFrame().isPresent()) {
            ResourceLocation frameId = data.bossFrame().get();
            BossTrophyFrame frame = BossTrophyFrame.byId(frameId);
            Component frameName = frame != null
                    ? Component.translatable(frame.getNameKey())
                    : Component.literal(frameId.toString());
            page.append("\n").append(
                    Component.translatableWithFallback("chronicle.tome.boss_frame", "Trophy: %1$s", frameName)
                            .withStyle(ChatFormatting.DARK_RED)
            );
        }

        if (data.redeemed()) {
            page.append("\n").append(
                    Component.translatableWithFallback("chronicle.tome.redeemed_badge", "✦ Redeemed Steel")
                            .withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD)
            );
        }

        page.append("\n\n").append(
                Component.translatableWithFallback("chronicle.tome.legacy_score", "Legacy Score: %1$s", data.computeLegacyScore())
                        .withStyle(ChatFormatting.DARK_BLUE, ChatFormatting.BOLD)
        );
        return page;
    }

    private static Component buildStatsAndTraitsPage(ItemChronicleData data) {
        MutableComponent page = Component.empty();
        page.append(Component.translatable("chronicle.screen.stats_header").withStyle(ChatFormatting.BOLD));
        page.append("\n").append(Component.translatable(
                "chronicle.tooltip.summary.combat",
                data.totalKills(),
                data.undeadKills(),
                data.bossKills()
        ).withStyle(ChatFormatting.DARK_GRAY));
        page.append("\n").append(Component.translatable(
                "chronicle.tooltip.summary.mining",
                data.blocksMined(),
                data.deepBlocksMined(),
                data.oresMined()
        ).withStyle(ChatFormatting.DARK_GRAY));
        page.append("\n").append(Component.translatable(
                "chronicle.tooltip.summary.defense",
                String.format(Locale.ROOT, "%.0f", data.damageAbsorbed()),
                data.repairCount()
        ).withStyle(ChatFormatting.DARK_GRAY));
        page.append("\n").append(Component.translatable(
                "chronicle.tooltip.summary.dimensions",
                data.visitedDimensions().size()
        ).withStyle(ChatFormatting.DARK_GRAY));

        page.append("\n\n").append(Component.translatable("chronicle.screen.traits_header").withStyle(ChatFormatting.BOLD));
        if (data.unlockedTraits().isEmpty()) {
            page.append("\n").append(
                    Component.translatableWithFallback("chronicle.tome.no_traits", "None awakened yet.")
                            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)
            );
        } else {
            for (ResourceLocation traitId : data.unlockedTraits()) {
                AwakenedTrait trait = TraitRegistry.byId(traitId);
                if (trait == null) {
                    continue;
                }
                ChatFormatting color = trait.isCursed() ? ChatFormatting.DARK_RED : ChatFormatting.DARK_GREEN;
                String prefix = trait.isCursed() ? "☠ " : "★ ";
                page.append("\n").append(
                        Component.literal(prefix).append(Component.translatable(trait.getNameKey())).withStyle(color)
                );
            }
        }
        return page;
    }

    private static void appendMilestonesPages(List<Filterable<Component>> pages, ItemChronicleData data) {
        List<ChronicleEvent> milestones = data.milestones();
        boolean showColophon = data.createdDay() == 0L || data.unlockedTraits().size() >= 3;

        if (milestones.isEmpty()) {
            MutableComponent page = Component.empty()
                    .append(Component.translatable("chronicle.screen.timeline_header").withStyle(ChatFormatting.BOLD))
                    .append("\n\n")
                    .append(Component.translatable("chronicle.screen.empty_timeline").withStyle(ChatFormatting.GRAY));
            if (showColophon) {
                appendColophon(page, data);
            }
            pages.add(Filterable.passThrough(page));
            return;
        }

        int totalPages = (milestones.size() + MILESTONES_PER_PAGE - 1) / MILESTONES_PER_PAGE;
        for (int p = 0; p < totalPages; p++) {
            int start = p * MILESTONES_PER_PAGE;
            int end = Math.min(milestones.size(), start + MILESTONES_PER_PAGE);
            MutableComponent page = Component.empty();
            if (p == 0) {
                page.append(Component.translatable("chronicle.screen.timeline_header").withStyle(ChatFormatting.BOLD));
            }
            for (int i = start; i < end; i++) {
                ChronicleEvent entry = milestones.get(i);
                if (p > 0 || i > start) {
                    page.append("\n");
                }
                if (p == 0 && i == start) {
                    page.append("\n");
                }
                page.append(
                        Component.translatable("chronicle.screen.day", entry.day()).withStyle(ChatFormatting.DARK_BLUE)
                ).append(": ").append(entry.toDescriptionComponent().withStyle(ChatFormatting.BLACK));
            }
            boolean isLast = (p == totalPages - 1);
            if (isLast && showColophon) {
                if (end - start < MILESTONES_PER_PAGE) {
                    appendColophon(page, data);
                } else {
                    pages.add(Filterable.passThrough(page));
                    MutableComponent colophonPage = Component.empty();
                    appendColophon(colophonPage, data);
                    pages.add(Filterable.passThrough(colophonPage));
                    return;
                }
            }
            pages.add(Filterable.passThrough(page));
        }
    }

    private static void appendColophon(MutableComponent page, ItemChronicleData data) {
        String epigraphKey = resolveColophonEpigraphKey(data);
        if (!page.getString().isEmpty()) {
            page.append("\n\n");
        }
        if (epigraphKey != null) {
            page.append(Component.translatable(epigraphKey).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC))
                    .append("\n");
        }
        page.append(
                Component.translatableWithFallback(
                        "chronicle.tome.colophon",
                        "— Recorded in the Archives of Steel —"
                ).withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC)
        );
    }

    private static String resolveColophonEpigraphKey(ItemChronicleData data) {
        boolean hasRadiant = false;
        boolean hasCursed = false;
        for (ResourceLocation id : data.unlockedTraits()) {
            AwakenedTrait trait = TraitRegistry.byId(id);
            if (trait != null) {
                if (trait.isCursed()) {
                    hasCursed = true;
                } else {
                    hasRadiant = true;
                }
            }
        }
        if (hasRadiant && hasCursed) {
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

    private static Component buildArmoryCoverPage(
            List<ItemStack> slots,
            boolean forgedUnity,
            String unityMaster,
            int totalScore
    ) {
        int occupied = 0;
        for (ItemStack slot : slots) {
            if (slot != null && !slot.isEmpty()) {
                occupied++;
            }
        }

        MutableComponent page = Component.empty();
        page.append(
                Component.translatableWithFallback("chronicle.tome.armory_header", "Armory Chronicle")
                        .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD)
        );
        page.append("\n\n").append(
                Component.translatableWithFallback("chronicle.tome.armory_relics", "Displayed Relics: %1$s", occupied)
                        .withStyle(ChatFormatting.DARK_GRAY)
        );
        page.append("\n").append(
                Component.translatableWithFallback("chronicle.tome.total_score", "Total Legacy Score: %1$s", totalScore)
                        .withStyle(ChatFormatting.DARK_BLUE, ChatFormatting.BOLD)
        );

        page.append("\n\n");
        if (forgedUnity) {
            page.append(
                    Component.translatableWithFallback("chronicle.tome.forged_unity_active", "✦ Forged Unity Active")
                            .withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD)
            );
            if (unityMaster != null && !unityMaster.isBlank()) {
                page.append("\n").append(
                        Component.translatableWithFallback("chronicle.tome.unity_master", "Master Smith: %1$s", unityMaster)
                                .withStyle(ChatFormatting.GOLD)
                );
            }
        } else {
            page.append(
                    Component.translatableWithFallback("chronicle.tome.forged_unity_inactive", "Forged Unity: Incomplete")
                            .withStyle(ChatFormatting.GRAY)
            );
        }
        return page;
    }

    private static Component buildArmorySlotPage(ItemStack slotStack) {
        MutableComponent page = Component.empty();
        page.append(slotStack.getHoverName().copy().withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
        ItemChronicleData data = slotStack.get(ModDataComponents.CHRONICLE.get());
        if (data == null) {
            page.append("\n\n").append(Component.translatable("chronicle.screen.untested").withStyle(ChatFormatting.GRAY));
            return page;
        }

        if (data.activeTitle().isPresent()) {
            ChronicleTitle title = ChronicleTitle.byId(data.activeTitle().get());
            if (title != null) {
                page.append("\n").append(
                        Component.literal("«").append(Component.translatable(title.getNameKey())).append("»")
                                .withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC)
                );
            }
        }

        page.append("\n").append(
                Component.translatable("chronicle.screen.created_by", data.creatorName(), data.createdDay())
                        .withStyle(ChatFormatting.DARK_GRAY)
        );

        if (data.masterMotto().isPresent() && !data.masterMotto().get().isEmpty()) {
            page.append("\n").append(
                    Component.translatableWithFallback("chronicle.tome.master_motto", "Mark: \"%1$s\"", data.masterMotto().get())
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC)
            );
        }

        if (data.redeemed()) {
            page.append("\n").append(
                    Component.translatableWithFallback("chronicle.tome.redeemed_badge", "✦ Redeemed Steel")
                            .withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD)
            );
        }

        page.append("\n\n").append(
                Component.translatableWithFallback("chronicle.tome.legacy_score", "Legacy Score: %1$s", data.computeLegacyScore())
                        .withStyle(ChatFormatting.DARK_BLUE)
        );
        page.append("\n").append(
                Component.translatable(
                        "chronicle.command.info_stats",
                        data.totalKills(),
                        data.blocksMined(),
                        String.format(Locale.ROOT, "%.0f", data.damageAbsorbed()),
                        data.repairCount()
                ).withStyle(ChatFormatting.DARK_GRAY)
        );

        if (!data.unlockedTraits().isEmpty()) {
            page.append("\n\n").append(Component.translatable("chronicle.screen.traits_header").withStyle(ChatFormatting.BOLD));
            for (ResourceLocation traitId : data.unlockedTraits()) {
                AwakenedTrait trait = TraitRegistry.byId(traitId);
                if (trait != null) {
                    ChatFormatting color = trait.isCursed() ? ChatFormatting.DARK_RED : ChatFormatting.DARK_GREEN;
                    page.append("\n").append(
                            Component.literal("• ").append(Component.translatable(trait.getNameKey())).withStyle(color)
                    );
                }
            }
        }
        return page;
    }

    private static ItemStack createWrittenBook(String title, String author, List<Filterable<Component>> pages) {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        WrittenBookContent content = new WrittenBookContent(
                Filterable.passThrough(title),
                author,
                0,
                List.copyOf(pages),
                true
        );
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, content);
        return book;
    }

    private static String clampTitle(String raw, String fallback) {
        String trimmed = raw == null ? "" : raw.trim();
        if (trimmed.isEmpty()) {
            trimmed = fallback;
        }
        if (trimmed.length() > WrittenBookContent.TITLE_MAX_LENGTH) {
            return trimmed.substring(0, WrittenBookContent.TITLE_MAX_LENGTH);
        }
        return trimmed;
    }
}
