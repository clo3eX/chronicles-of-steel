package com.chroniclesofsteel.event;

import com.chroniclesofsteel.compat.AccessorySlotCompat;
import com.chroniclesofsteel.data.ChronicleEligibility;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.function.UnaryOperator;

public final class ChronicleOriginHandler {
    private ChronicleOriginHandler() {
    }

    @SubscribeEvent
    public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        ChronicleUpdater.ensureInitialized(event.getCrafting(), player, level);
    }

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        ItemStack next = event.getTo();
        if (ChronicleEligibility.isEligible(next)) {
            ChronicleUpdater.ensureInitialized(next, player, level);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            if (ChronicleEligibility.isEligible(stack)) {
                ChronicleUpdater.update(stack, player, level, UnaryOperator.identity());
            }
        }
        for (ItemStack accessory : AccessorySlotCompat.getEquippedAccessories(player)) {
            if (ChronicleEligibility.isEligible(accessory)) {
                ChronicleUpdater.update(accessory, player, level, UnaryOperator.identity());
            }
        }
    }
}
