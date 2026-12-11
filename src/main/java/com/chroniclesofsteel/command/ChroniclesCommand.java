package com.chroniclesofsteel.command;

import com.chroniclesofsteel.block.ArmoryStandBlockEntity;
import com.chroniclesofsteel.block.ChroniclerPedestalBlockEntity;
import com.chroniclesofsteel.compat.AccessorySlotCompat;
import com.chroniclesofsteel.data.ChronicleEligibility;
import com.chroniclesofsteel.data.ChronicleEvent;
import com.chroniclesofsteel.data.ItemChronicleData;
import com.chroniclesofsteel.data.ModDataComponents;
import com.chroniclesofsteel.event.ChronicleUpdater;
import com.chroniclesofsteel.title.BossTrophyFrame;
import com.chroniclesofsteel.title.ChronicleTitle;
import com.chroniclesofsteel.trait.AwakenedTrait;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

public final class ChroniclesCommand {
    private record RankedRelic(ItemStack stack, ItemChronicleData data, Component locationLabel, int score) {
    }

    private ChroniclesCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("chronicles")
                .then(Commands.literal("info").executes(ctx -> executeInfo(ctx.getSource())))
                .then(Commands.literal("top").executes(ctx -> executeTop(ctx.getSource())))
                .then(Commands.literal("debug")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("light").executes(ctx -> executeDebug(ctx.getSource(), "light")))
                        .then(Commands.literal("cursed").executes(ctx -> executeDebug(ctx.getSource(), "cursed")))
                        .then(Commands.literal("broken").executes(ctx -> executeDebug(ctx.getSource(), "broken")))
                        .then(Commands.literal("unity").executes(ctx -> executeDebug(ctx.getSource(), "unity")))
                )
        );
    }

    private static int executeDebug(CommandSourceStack source, String preset) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("chronicle.command.player_only"));
            return 0;
        }
        String playerName = player.getGameProfile().getName();
        long day = ChronicleUpdater.currentDay(player.serverLevel());
        switch (preset) {
            case "light" -> {
                ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
                ItemChronicleData data = new ItemChronicleData(
                        playerName,
                        day,
                        420,
                        160,
                        4,
                        0,
                        0,
                        0,
                        0,
                        0,
                        0.0f,
                        6,
                        Set.of("minecraft:overworld", "minecraft:the_nether", "minecraft:the_end"),
                        List.of(
                                ChronicleEvent.of(day, "chronicle.event.forged", "minecraft:overworld", ChronicleEvent.literalArg(playerName)),
                                ChronicleEvent.of(day, "chronicle.event.boss_kill", "minecraft:the_end", ChronicleEvent.translatableArg("entity.minecraft.ender_dragon")),
                                ChronicleEvent.of(day, "chronicle.event.boss_frame", "minecraft:the_end", ChronicleEvent.translatableArg(BossTrophyFrame.ENDER_DRAGON.getNameKey()))
                        ),
                        Set.of(
                                AwakenedTrait.RADIANCE_OF_THE_WARDEN.getId(),
                                AwakenedTrait.SLAYERS_ECHO.getId(),
                                AwakenedTrait.DIMENSION_WALKER.getId()
                        ),
                        Set.of(ChronicleTitle.ABYSS_BANE.getId()),
                        Optional.of(ChronicleTitle.ABYSS_BANE.getId()),
                        Optional.of("Forged in Starlight"),
                        Optional.of(BossTrophyFrame.ENDER_DRAGON.getId()),
                        true,
                        false
                );
                sword.set(ModDataComponents.CHRONICLE.get(), data);
                player.getInventory().placeItemBackInInventory(sword);
            }
            case "cursed" -> {
                ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
                ItemChronicleData data = new ItemChronicleData(
                        playerName,
                        day,
                        180,
                        20,
                        1,
                        45,
                        4,
                        0,
                        0,
                        0,
                        0.0f,
                        0,
                        Set.of("minecraft:overworld"),
                        List.of(
                                ChronicleEvent.of(day, "chronicle.event.forged", "minecraft:overworld", ChronicleEvent.literalArg(playerName)),
                                ChronicleEvent.of(day, "chronicle.event.owner_death", "minecraft:overworld")
                        ),
                        Set.of(AwakenedTrait.BLOODLUST.getId(), AwakenedTrait.UNDYING_OATH.getId()),
                        Set.of(),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.of(BossTrophyFrame.WITHER.getId()),
                        false,
                        false
                );
                sword.set(ModDataComponents.CHRONICLE.get(), data);
                player.getInventory().placeItemBackInInventory(sword);
            }
            case "broken" -> {
                ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
                sword.setDamageValue(Math.max(1, sword.getMaxDamage() - 1));
                ItemChronicleData data = new ItemChronicleData(
                        playerName,
                        day,
                        110,
                        105,
                        0,
                        0,
                        0,
                        0,
                        0,
                        0,
                        0.0f,
                        0,
                        Set.of("minecraft:overworld"),
                        List.of(
                                ChronicleEvent.of(day, "chronicle.event.forged", "minecraft:overworld", ChronicleEvent.literalArg(playerName)),
                                ChronicleEvent.of(day, "chronicle.event.relic_broken", "minecraft:overworld")
                        ),
                        Set.of(AwakenedTrait.RADIANCE_OF_THE_WARDEN.getId()),
                        Set.of(),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        false,
                        true
                );
                sword.set(ModDataComponents.CHRONICLE.get(), data);
                player.getInventory().placeItemBackInInventory(sword);
            }
            case "unity" -> {
                Item[] armor = {
                        Items.NETHERITE_HELMET,
                        Items.NETHERITE_CHESTPLATE,
                        Items.NETHERITE_LEGGINGS,
                        Items.NETHERITE_BOOTS
                };
                ItemChronicleData data = new ItemChronicleData(
                        playerName,
                        day,
                        0,
                        0,
                        0,
                        0,
                        0,
                        0,
                        0,
                        0,
                        550.0f,
                        0,
                        Set.of("minecraft:overworld"),
                        List.of(ChronicleEvent.of(day, "chronicle.event.forged", "minecraft:overworld", ChronicleEvent.literalArg(playerName))),
                        Set.of(AwakenedTrait.BATTLE_HARDENED.getId()),
                        Set.of(),
                        Optional.empty(),
                        Optional.of("Forged Unity"),
                        Optional.empty(),
                        false,
                        false
                );
                for (Item piece : armor) {
                    ItemStack stack = new ItemStack(piece);
                    stack.set(ModDataComponents.CHRONICLE.get(), data);
                    player.getInventory().placeItemBackInInventory(stack);
                }
            }
            default -> {
                return 0;
            }
        }
        source.sendSuccess(() -> Component.translatable("chronicle.command.debug_given", preset).withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int executeInfo(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("chronicle.command.no_item"));
            return 0;
        }
        ItemStack held = player.getMainHandItem();
        if (!ChronicleEligibility.isEligible(held)) {
            source.sendFailure(Component.translatable("chronicle.command.no_item"));
            return 0;
        }
        ItemChronicleData data = held.get(ModDataComponents.CHRONICLE.get());
        if (data == null) {
            source.sendFailure(Component.translatable("chronicle.command.no_item"));
            return 0;
        }

        Component titlePart = resolveActiveTitleComponent(data);
        source.sendSuccess(() -> Component.translatable("chronicle.command.info_header", held.getHoverName(), titlePart)
                .withStyle(ChatFormatting.GOLD), false);
        source.sendSuccess(() -> Component.translatable("chronicle.command.info_creator", data.creatorName(), data.createdDay())
                .withStyle(ChatFormatting.GRAY), false);
        source.sendSuccess(() -> Component.translatable("chronicle.command.info_score", data.computeLegacyScore(), data.visitedDimensions().size())
                .withStyle(ChatFormatting.AQUA), false);
        source.sendSuccess(() -> Component.translatable(
                "chronicle.command.info_stats",
                data.totalKills(),
                data.blocksMined(),
                String.format(Locale.ROOT, "%.0f", data.damageAbsorbed()),
                data.repairCount()
        ).withStyle(ChatFormatting.WHITE), false);
        source.sendSuccess(() -> Component.translatable("chronicle.command.info_traits", data.unlockedTraits().size(), data.unlockedTitles().size())
                .withStyle(ChatFormatting.YELLOW), false);
        return 1;
    }

    private static int executeTop(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        List<RankedRelic> ranked = new ArrayList<>();

        for (ServerPlayer online : server.getPlayerList().getPlayers()) {
            Component ownerLabel = online.getDisplayName();
            for (int i = 0; i < online.getInventory().getContainerSize(); i++) {
                ItemStack stack = online.getInventory().getItem(i);
                ItemChronicleData data = getChronicledData(stack);
                if (data != null) {
                    ranked.add(new RankedRelic(stack, data, ownerLabel, data.computeLegacyScore()));
                }
            }
            for (ItemStack accessory : AccessorySlotCompat.getEquippedAccessories(online)) {
                ItemChronicleData data = getChronicledData(accessory);
                if (data != null) {
                    ranked.add(new RankedRelic(accessory, data, ownerLabel, data.computeLegacyScore()));
                }
            }
        }

        for (ChroniclerPedestalBlockEntity pedestal : ChroniclerPedestalBlockEntity.getLoadedPedestals(server)) {
            ItemStack stack = pedestal.getDisplayedItem();
            ItemChronicleData data = getChronicledData(stack);
            if (data != null) {
                BlockPos pos = pedestal.getBlockPos();
                Component label = Component.translatable("chronicle.command.pedestal_label", pos.getX(), pos.getY(), pos.getZ());
                ranked.add(new RankedRelic(stack, data, label, data.computeLegacyScore()));
            }
        }

        for (ArmoryStandBlockEntity armory : ArmoryStandBlockEntity.getLoadedArmories(server)) {
            BlockPos pos = armory.getBlockPos();
            Component label = Component.translatable("chronicle.command.pedestal_label", pos.getX(), pos.getY(), pos.getZ());
            for (ItemStack stack : armory.getItems()) {
                ItemChronicleData data = getChronicledData(stack);
                if (data != null) {
                    ranked.add(new RankedRelic(stack, data, label, data.computeLegacyScore()));
                }
            }
        }

        if (ranked.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("chronicle.command.top_empty").withStyle(ChatFormatting.GRAY), false);
            return 1;
        }

        ranked.sort(Comparator.comparingInt(RankedRelic::score).reversed());
        int limit = Math.min(5, ranked.size());

        source.sendSuccess(() -> Component.translatable("chronicle.command.top_header").withStyle(ChatFormatting.GOLD), false);
        for (int i = 0; i < limit; i++) {
            RankedRelic entry = ranked.get(i);
            int rank = i + 1;
            Component titlePart = resolveActiveTitleComponent(entry.data());
            source.sendSuccess(() -> Component.translatable(
                    "chronicle.command.top_entry",
                    rank,
                    entry.stack().getHoverName(),
                    titlePart,
                    entry.locationLabel(),
                    entry.data().unlockedTraits().size(),
                    entry.score()
            ).withStyle(ChatFormatting.WHITE), false);
        }
        return limit;
    }

    private static ItemChronicleData getChronicledData(ItemStack stack) {
        if (stack.isEmpty() || !ChronicleEligibility.isEligible(stack)) {
            return null;
        }
        return stack.get(ModDataComponents.CHRONICLE.get());
    }

    private static Component resolveActiveTitleComponent(ItemChronicleData data) {
        if (data.activeTitle().isPresent()) {
            ChronicleTitle title = ChronicleTitle.byId(data.activeTitle().get());
            if (title != null) {
                return Component.literal(" «").append(Component.translatable(title.getNameKey())).append("»")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC);
            }
        }
        return Component.empty();
    }
}
