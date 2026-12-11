package com.chroniclesofsteel.event;

import com.chroniclesofsteel.data.ChronicleEligibility;
import com.chroniclesofsteel.data.ChronicleEvent;
import com.chroniclesofsteel.data.ItemChronicleData;
import com.chroniclesofsteel.data.ModDataComponents;
import com.chroniclesofsteel.title.TitleUnlockService;
import com.chroniclesofsteel.trait.TraitUnlockService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.function.UnaryOperator;

public final class ChronicleUpdater {
    private ChronicleUpdater() {
    }

    public static long currentDay(ServerLevel level) {
        return level.getDayTime() / 24000L;
    }

    public static String dimensionId(ServerLevel level) {
        return level.dimension().location().toString();
    }

    public static void ensureInitialized(ItemStack stack, ServerPlayer player, ServerLevel level) {
        if (!ChronicleEligibility.isEligible(stack) || player == null || player instanceof FakePlayer || level == null) {
            return;
        }
        if (stack.has(ModDataComponents.CHRONICLE.get())) {
            return;
        }
        ItemChronicleData created = ItemChronicleData.create(
                player.getGameProfile().getName(),
                currentDay(level),
                dimensionId(level)
        );
        stack.set(ModDataComponents.CHRONICLE.get(), created);
    }

    public static void update(
            ItemStack stack,
            ServerPlayer player,
            ServerLevel level,
            UnaryOperator<ItemChronicleData> mutator
    ) {
        if (!ChronicleEligibility.isEligible(stack) || player == null || player instanceof FakePlayer || level == null) {
            return;
        }
        long day = currentDay(level);
        String dimId = dimensionId(level);
        ItemChronicleData existing = stack.get(ModDataComponents.CHRONICLE.get());
        ItemChronicleData current = existing != null
                ? existing
                : ItemChronicleData.create(player.getGameProfile().getName(), day, dimId);

        if (existing != null && !current.visitedDimensions().contains(dimId)) {
            current = current.withVisitedDimension(dimId)
                    .addMilestone(ChronicleEvent.of(day, "chronicle.event.dimension_visit", dimId));
        }

        ItemChronicleData updated = mutator.apply(current);
        updated = TraitUnlockService.evaluateAndUnlock(stack, updated, player, level, day, dimId);
        updated = TitleUnlockService.evaluateAndUnlock(updated, player, level, day, dimId);
        if (!updated.equals(existing)) {
            stack.set(ModDataComponents.CHRONICLE.get(), updated);
        }
    }
}
