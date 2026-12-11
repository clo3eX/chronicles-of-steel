package com.chroniclesofsteel.trait;

import com.chroniclesofsteel.config.ModCommonConfig;
import com.chroniclesofsteel.data.ChronicleEligibility;
import com.chroniclesofsteel.data.ChronicleEvent;
import com.chroniclesofsteel.data.ChronicleStorage;
import com.chroniclesofsteel.data.ItemChronicleData;
import com.chroniclesofsteel.event.ChronicleUpdater;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.jetbrains.annotations.Nullable;

public final class BrokenRelicService {
    private BrokenRelicService() {
    }

    public static boolean isBroken(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        ItemChronicleData data = ChronicleStorage.get(stack);
        return data != null && data.broken();
    }

    public static boolean canBecomeBrokenRelic(ItemStack stack) {
        if (stack.isEmpty() || !ModCommonConfig.isBrokenRelicEnabled() || !ChronicleEligibility.isEligible(stack)) {
            return false;
        }
        ItemChronicleData data = ChronicleStorage.get(stack);
        return data != null && (!data.unlockedTraits().isEmpty() || !data.unlockedTitles().isEmpty());
    }

    public static boolean tryProtectFromBreaking(ItemStack stack, @Nullable ServerPlayer player) {
        if (!canBecomeBrokenRelic(stack)) {
            return false;
        }
        int maxDamage = stack.getMaxDamage();
        if (maxDamage <= 1) {
            return false;
        }
        stack.setDamageValue(maxDamage - 1);
        ItemChronicleData data = ChronicleStorage.get(stack);
        if (data != null && !data.broken()) {
            ServerLevel level = player != null ? player.serverLevel() : null;
            long day = level != null ? ChronicleUpdater.currentDay(level) : 0L;
            String dimId = level != null ? ChronicleUpdater.dimensionId(level) : "minecraft:overworld";
            ChronicleStorage.set(
                    stack,
                    data.withBroken(true).addMilestone(ChronicleEvent.of(day, "chronicle.event.relic_broken", dimId))
            );
            if (player != null) {
                player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.8f, 0.75f);
                player.displayClientMessage(
                        Component.translatable("chronicle.message.relic_broken", stack.getHoverName())
                                .withStyle(ChatFormatting.RED),
                        true
                );
            }
        }
        return true;
    }

    public static boolean restoreIfRepaired(ItemStack stack, @Nullable ServerPlayer player, @Nullable ServerLevel level) {
        if (!isBroken(stack)) {
            return false;
        }
        int maxDamage = stack.getMaxDamage();
        if (maxDamage > 1 && stack.getDamageValue() >= maxDamage - 1) {
            return false;
        }
        ItemChronicleData data = ChronicleStorage.get(stack);
        if (data == null) {
            return false;
        }
        long day = level != null ? ChronicleUpdater.currentDay(level) : 0L;
        String dimId = level != null ? ChronicleUpdater.dimensionId(level) : "minecraft:overworld";
        ChronicleStorage.set(
                stack,
                data.withBroken(false).addMilestone(ChronicleEvent.of(day, "chronicle.event.relic_restored", dimId))
        );
        if (player != null) {
            player.displayClientMessage(
                    Component.translatable("chronicle.message.relic_restored", stack.getHoverName())
                            .withStyle(ChatFormatting.GREEN),
                    true
            );
        }
        return true;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onItemAttributeModifiers(ItemAttributeModifierEvent event) {
        if (!isBroken(event.getItemStack())) {
            return;
        }
        event.removeAttribute(Attributes.ATTACK_DAMAGE);
        event.removeAttribute(Attributes.ARMOR);
        event.removeAttribute(Attributes.ARMOR_TOUGHNESS);
        event.removeAttribute(Attributes.KNOCKBACK_RESISTANCE);
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (isBroken(event.getEntity().getMainHandItem())) {
            event.setNewSpeed(1.0f);
        }
    }

    @SubscribeEvent
    public static void onShieldBlock(ShieldBlockEvent event) {
        LivingEntity entity = event.getEntity();
        ItemStack active = entity.getUseItem();
        if (isBroken(active) || (active.isEmpty() && isBroken(entity.getOffhandItem()))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseItemStart(LivingEntityUseItemEvent.Start event) {
        if (isBroken(event.getItem())) {
            event.setCanceled(true);
            if (event.getEntity() instanceof Player player && !player.level().isClientSide()) {
                player.displayClientMessage(
                        Component.translatable("chronicle.message.relic_broken_use").withStyle(ChatFormatting.RED),
                        true
                );
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (event.getSource().getEntity() instanceof Player attacker && isBroken(attacker.getMainHandItem())) {
            event.setAmount(Math.min(event.getAmount(), 1.0f));
        }
    }
}
