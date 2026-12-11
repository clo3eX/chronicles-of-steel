package com.chroniclesofsteel.network;

import com.chroniclesofsteel.ChroniclesOfSteel;
import com.chroniclesofsteel.block.ChroniclerPedestalBlockEntity;
import com.chroniclesofsteel.data.ItemChronicleData;
import com.chroniclesofsteel.data.ModDataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = ChroniclesOfSteel.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ModNetwork {
    private ModNetwork() {
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(SelectTitlePayload.TYPE, SelectTitlePayload.STREAM_CODEC, ModNetwork::handleSelectTitle);
    }

    private static void handleSelectTitle(SelectTitlePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }

            ItemStack target = ItemStack.EMPTY;
            ChroniclerPedestalBlockEntity pedestal = null;

            switch (payload.targetKind()) {
                case SelectTitlePayload.TARGET_PLAYER_INV -> {
                    int slot = payload.slotIndex();
                    if (slot >= 0 && slot < player.getInventory().getContainerSize()) {
                        target = player.getInventory().getItem(slot);
                    }
                }
                case SelectTitlePayload.TARGET_CONTAINER -> {
                    int slot = payload.slotIndex();
                    if (player.containerMenu != null && slot >= 0 && slot < player.containerMenu.slots.size()) {
                        target = player.containerMenu.getSlot(slot).getItem();
                    }
                }
                case SelectTitlePayload.TARGET_PEDESTAL -> {
                    if (player.distanceToSqr(Vec3.atCenterOf(payload.pedestalPos())) <= 64.0
                            && player.level().isLoaded(payload.pedestalPos())
                            && player.level().getBlockEntity(payload.pedestalPos()) instanceof ChroniclerPedestalBlockEntity be) {
                        pedestal = be;
                        target = be.getDisplayedItem();
                    }
                }
                default -> {
                    return;
                }
            }

            if (target.isEmpty()) {
                return;
            }

            ItemChronicleData data = target.get(ModDataComponents.CHRONICLE.get());
            if (data == null) {
                return;
            }
            if (payload.titleId().isPresent() && !data.unlockedTitles().contains(payload.titleId().get())) {
                return;
            }

            ItemChronicleData updated = data.withActiveTitle(payload.titleId());
            if (updated.equals(data)) {
                return;
            }

            target.set(ModDataComponents.CHRONICLE.get(), updated);
            if (pedestal != null) {
                pedestal.setDisplayedItem(target);
            } else if (payload.targetKind() == SelectTitlePayload.TARGET_CONTAINER) {
                player.containerMenu.broadcastChanges();
            } else {
                player.getInventory().setChanged();
            }
        });
    }
}
