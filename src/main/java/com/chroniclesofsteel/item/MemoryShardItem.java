package com.chroniclesofsteel.item;

import com.chroniclesofsteel.config.ModCommonConfig;
import com.chroniclesofsteel.data.ModDataComponents;
import com.chroniclesofsteel.data.SealedSoulData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class MemoryShardItem extends Item {
    public MemoryShardItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(ModDataComponents.SEALED_SOUL.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        SealedSoulData sealed = stack.get(ModDataComponents.SEALED_SOUL.get());
        if (sealed != null) {
            tooltipComponents.add(Component.translatableWithFallback(
                    "item.chronicles_of_steel.memory_shard.tooltip.source",
                    "Sealed Soul: %1$s",
                    Component.literal(sealed.sourceItemName()).withStyle(ChatFormatting.AQUA)
            ).withStyle(ChatFormatting.GRAY));
            tooltipComponents.add(Component.translatableWithFallback(
                    "item.chronicles_of_steel.memory_shard.tooltip.creator",
                    "Forged by: %1$s",
                    Component.literal(sealed.chronicle().creatorName()).withStyle(ChatFormatting.WHITE)
            ).withStyle(ChatFormatting.GRAY));
            tooltipComponents.add(Component.translatableWithFallback(
                    "item.chronicles_of_steel.memory_shard.tooltip.contents",
                    "Traits: %1$s | Milestones: %2$s",
                    sealed.chronicle().unlockedTraits().size(),
                    sealed.chronicle().milestones().size()
            ).withStyle(ChatFormatting.GOLD));
            tooltipComponents.add(Component.translatableWithFallback(
                    "item.chronicles_of_steel.memory_shard.tooltip.infuse_hint",
                    "Right-click an item on a Chronicler's Pedestal to infuse this soul."
            ).withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
            return;
        }
        tooltipComponents.add(Component.translatableWithFallback(
                "item.chronicles_of_steel.memory_shard.tooltip.empty_hint",
                "Right-click an item on a Chronicler's Pedestal to seal or transfer its soul (%1$s XP levels).",
                ModCommonConfig.soulTransferXpLevelCost()
        ).withStyle(ChatFormatting.GRAY));
    }
}
