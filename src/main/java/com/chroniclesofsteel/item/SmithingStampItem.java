package com.chroniclesofsteel.item;

import com.chroniclesofsteel.data.ChronicleEligibility;
import com.chroniclesofsteel.ritual.MasterMarkService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class SmithingStampItem extends Item {
    public SmithingStampItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stampStack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.pass(stampStack);
        }
        ItemStack offhand = player.getOffhandItem();
        if (offhand.isEmpty() || !ChronicleEligibility.isEligible(offhand)) {
            return InteractionResultHolder.pass(stampStack);
        }
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            MasterMarkService.applyStamp(
                    serverLevel,
                    player.blockPosition(),
                    serverPlayer,
                    stampStack,
                    offhand,
                    updated -> player.setItemInHand(InteractionHand.OFF_HAND, updated)
            );
        }
        return InteractionResultHolder.sidedSuccess(stampStack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        if (stack.has(DataComponents.CUSTOM_NAME)) {
            tooltipComponents.add(Component.translatableWithFallback(
                    "item.chronicles_of_steel.smithing_stamp.tooltip.motto",
                    "Motto: \"%1$s\"",
                    stack.getHoverName().copy().withStyle(ChatFormatting.GOLD)
            ).withStyle(ChatFormatting.GRAY));
            tooltipComponents.add(Component.translatableWithFallback(
                    "item.chronicles_of_steel.smithing_stamp.tooltip.use_hint",
                    "Right-click a Chronicler's Pedestal or use with an offhand relic to stamp."
            ).withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC));
            return;
        }
        tooltipComponents.add(Component.translatableWithFallback(
                "item.chronicles_of_steel.smithing_stamp.tooltip.unnamed_hint",
                "Rename on an Anvil to set your motto, then stamp a relic on a Pedestal or in your offhand."
        ).withStyle(ChatFormatting.GRAY));
    }
}
