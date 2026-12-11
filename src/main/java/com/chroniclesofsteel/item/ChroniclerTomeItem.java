package com.chroniclesofsteel.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ChroniclerTomeItem extends Item {
    public ChroniclerTomeItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatableWithFallback(
                "item.chronicles_of_steel.chronicler_tome.tooltip.hint",
                "Right-click a Chronicler's Pedestal or Armory Stand to record a signed chronicle book."
        ).withStyle(ChatFormatting.GRAY));
    }
}
