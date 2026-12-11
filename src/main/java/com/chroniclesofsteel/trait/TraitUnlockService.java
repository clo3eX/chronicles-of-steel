package com.chroniclesofsteel.trait;

import com.chroniclesofsteel.config.ModCommonConfig;
import com.chroniclesofsteel.data.ChronicleEvent;
import com.chroniclesofsteel.data.ItemChronicleData;
import com.chroniclesofsteel.data.MasterSmithSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

public final class TraitUnlockService {
    private TraitUnlockService() {
    }

    public static ItemChronicleData evaluateAndUnlock(
            ItemStack stack,
            ItemChronicleData data,
            ServerPlayer player,
            ServerLevel level,
            long day,
            String dimensionId
    ) {
        boolean wasEmptyBefore = data.unlockedTraits().isEmpty();
        ItemChronicleData current = data;
        for (AwakenedTrait trait : AwakenedTrait.values()) {
            if (!trait.isEnabled() || !trait.isApplicableTo(stack) || current.hasTrait(trait.getId())) {
                continue;
            }
            if (!trait.isConditionMet(current)) {
                continue;
            }
            current = current.withUnlockedTrait(trait.getId())
                    .addMilestone(ChronicleEvent.of(
                            day,
                            "chronicle.event.trait_unlocked",
                            dimensionId,
                            ChronicleEvent.translatableArg(trait.getNameKey())
                    ));
            notifyAwakening(player, level, stack, trait);
        }
        if (wasEmptyBefore && !current.unlockedTraits().isEmpty()) {
            int count = MasterSmithSavedData.get(level).recordAwakenedItem(player.getUUID());
            if (count == ModCommonConfig.masterSmithRequiredItems()) {
                level.playSound(
                        null,
                        player.getX(),
                        player.getY(),
                        player.getZ(),
                        SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                        SoundSource.PLAYERS,
                        0.9f,
                        1.0f
                );
                player.displayClientMessage(
                        Component.translatable("chronicle.message.master_smith_unlocked", count)
                                .withStyle(ChatFormatting.GOLD),
                        false
                );
            }
        }
        return current;
    }

    private static void notifyAwakening(ServerPlayer player, ServerLevel level, ItemStack stack, AwakenedTrait trait) {
        level.playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                SoundEvents.PLAYER_LEVELUP,
                SoundSource.PLAYERS,
                0.85f,
                1.45f
        );
        level.sendParticles(
                ParticleTypes.ENCHANT,
                player.getX(),
                player.getY() + 1.0,
                player.getZ(),
                28,
                0.45,
                0.65,
                0.45,
                0.15
        );
        player.displayClientMessage(
                Component.translatable(
                        "chronicle.message.trait_awakened",
                        stack.getHoverName(),
                        Component.translatable(trait.getNameKey())
                ).withStyle(ChatFormatting.GOLD),
                true
        );
    }
}
