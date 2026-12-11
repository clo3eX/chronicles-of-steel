package com.chroniclesofsteel.ritual;

import com.chroniclesofsteel.config.ModCommonConfig;
import com.chroniclesofsteel.data.ChronicleEligibility;
import com.chroniclesofsteel.data.ChronicleEvent;
import com.chroniclesofsteel.data.ItemChronicleData;
import com.chroniclesofsteel.data.ModDataComponents;
import com.chroniclesofsteel.event.ChronicleUpdater;
import com.chroniclesofsteel.trait.AwakenedTrait;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.function.Consumer;

public final class RedemptionRitualService {
    private RedemptionRitualService() {
    }

    public static boolean hasCursedTraits(ItemChronicleData data) {
        if (data == null) {
            return false;
        }
        for (AwakenedTrait trait : AwakenedTrait.values()) {
            if (trait.isCursed() && data.hasTrait(trait.getId())) {
                return true;
            }
        }
        return false;
    }

    public static boolean canTriggerWithHands(ItemStack main, ItemStack off) {
        if (main == null || off == null) {
            return false;
        }
        if (main.is(Items.ENCHANTED_GOLDEN_APPLE)) {
            return true;
        }
        if (ModCommonConfig.redemptionRequireEnchantedApple()) {
            return false;
        }
        return (main.is(Items.GOLDEN_APPLE) && off.is(Items.GHAST_TEAR))
                || (main.is(Items.GHAST_TEAR) && off.is(Items.GOLDEN_APPLE));
    }

    public static boolean performRedemption(
            ServerLevel level,
            BlockPos pos,
            ServerPlayer player,
            ItemStack mainHand,
            ItemStack offHand,
            ItemStack targetStack,
            Consumer<ItemStack> onUpdated
    ) {
        if (level == null || player == null || targetStack.isEmpty() || onUpdated == null) {
            return false;
        }
        if (!ModCommonConfig.isRedemptionEnabled() || !ChronicleEligibility.isEligible(targetStack)) {
            return false;
        }
        ItemChronicleData data = targetStack.get(ModDataComponents.CHRONICLE.get());
        if (!hasCursedTraits(data) || !canTriggerWithHands(mainHand, offHand)) {
            return false;
        }

        int cost = ModCommonConfig.redemptionXpLevelCost();
        if (!player.isCreative() && player.experienceLevel < cost) {
            player.displayClientMessage(Component.translatable("chronicle.message.redemption_no_xp", cost), true);
            return false;
        }

        if (!player.isCreative()) {
            if (mainHand.is(Items.ENCHANTED_GOLDEN_APPLE)) {
                mainHand.shrink(1);
            } else {
                mainHand.shrink(1);
                offHand.shrink(1);
            }
            if (cost > 0) {
                player.giveExperienceLevels(-cost);
            }
        }

        long day = ChronicleUpdater.currentDay(level);
        String dimId = ChronicleUpdater.dimensionId(level);
        ItemChronicleData updatedData = data.withRedemptionPurge()
                .addMilestone(ChronicleEvent.of(day, "chronicle.event.redemption", dimId));

        ItemStack updatedStack = targetStack.copy();
        updatedStack.set(ModDataComponents.CHRONICLE.get(), updatedData);
        onUpdated.accept(updatedStack);

        BlockPos effectPos = pos != null ? pos : player.blockPosition();
        level.playSound(null, effectPos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.9f, 1.2f);

        double cx = effectPos.getX() + 0.5;
        double cy = effectPos.getY() + 1.0;
        double cz = effectPos.getZ() + 0.5;
        level.sendParticles(ParticleTypes.END_ROD, cx, cy + 0.6, cz, 24, 0.18, 0.85, 0.18, 0.03);
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, cx, cy + 0.5, cz, 18, 0.22, 0.75, 0.22, 0.08);

        player.displayClientMessage(
                Component.translatable("chronicle.message.redemption_success").withStyle(ChatFormatting.GOLD),
                true
        );
        return true;
    }
}
