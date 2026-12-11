package com.chroniclesofsteel.client;

import com.chroniclesofsteel.ChroniclesOfSteel;
import com.chroniclesofsteel.data.ChronicleEligibility;
import com.chroniclesofsteel.data.ItemChronicleData;
import com.chroniclesofsteel.data.ModDataComponents;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

public final class ModClientEvents {
    private ModClientEvents() {
    }

    @EventBusSubscriber(modid = ChroniclesOfSteel.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        private ModBus() {
        }

        @SubscribeEvent
        public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
            event.register(ModKeyMappings.OPEN_CHRONICLE.get());
        }

        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                ItemProperties.registerGeneric(
                        ResourceLocation.fromNamespaceAndPath(ChroniclesOfSteel.MOD_ID, "awakened_level"),
                        (stack, level, entity, seed) -> {
                            ItemChronicleData d = stack.get(ModDataComponents.CHRONICLE.get());
                            return (d == null || d.broken()) ? 0.0f : (float) Math.min(3, d.unlockedTraits().size());
                        }
                );
                ItemProperties.registerGeneric(
                        ResourceLocation.fromNamespaceAndPath(ChroniclesOfSteel.MOD_ID, "broken_relic"),
                        (stack, level, entity, seed) -> {
                            ItemChronicleData d = stack.get(ModDataComponents.CHRONICLE.get());
                            return (d != null && d.broken()) ? 1.0f : 0.0f;
                        }
                );
            });
        }
    }

    @EventBusSubscriber(modid = ChroniclesOfSteel.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
    public static final class GameBus {
        private GameBus() {
        }

        @SubscribeEvent
        public static void onClientTickPost(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            while (ModKeyMappings.OPEN_CHRONICLE.get().consumeClick()) {
                if (mc.screen != null || mc.player == null) {
                    continue;
                }
                ItemStack main = mc.player.getMainHandItem();
                if (ChronicleEligibility.isEligible(main)) {
                    mc.setScreen(new ChronicleScreen(
                            main,
                            null,
                            ChronicleScreen.TitleTarget.playerInventory(mc.player.getInventory().selected)
                    ));
                    continue;
                }
                ItemStack off = mc.player.getOffhandItem();
                if (ChronicleEligibility.isEligible(off)) {
                    mc.setScreen(new ChronicleScreen(
                            off,
                            null,
                            ChronicleScreen.TitleTarget.playerInventory(Inventory.SLOT_OFFHAND)
                    ));
                }
            }
        }

        @SubscribeEvent
        public static void onScreenKeyPressedPre(ScreenEvent.KeyPressed.Pre event) {
            if (!(event.getScreen() instanceof AbstractContainerScreen<?> container)) {
                return;
            }
            if (container.getFocused() instanceof EditBox editBox && editBox.canConsumeInput()) {
                return;
            }
            InputConstants.Key pressed = InputConstants.getKey(event.getKeyCode(), event.getScanCode());
            if (!ModKeyMappings.OPEN_CHRONICLE.get().isActiveAndMatches(pressed)) {
                return;
            }
            Slot hovered = container.getSlotUnderMouse();
            if (hovered == null || !hovered.hasItem()) {
                return;
            }
            ItemStack hoveredStack = hovered.getItem();
            if (!ChronicleEligibility.isEligible(hoveredStack)) {
                return;
            }
            event.setCanceled(true);
            Minecraft.getInstance().setScreen(new ChronicleScreen(
                    hoveredStack,
                    container,
                    ChronicleScreen.TitleTarget.containerSlot(hovered.index)
            ));
        }

        @SubscribeEvent
        public static void onItemTooltip(ItemTooltipEvent event) {
            ChronicleTooltipHandler.onItemTooltip(event);
        }
    }
}
