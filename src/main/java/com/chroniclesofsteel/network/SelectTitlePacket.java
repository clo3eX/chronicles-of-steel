package com.chroniclesofsteel.network;

import com.chroniclesofsteel.block.ChroniclerPedestalBlockEntity;
import com.chroniclesofsteel.data.ChronicleStorage;
import com.chroniclesofsteel.data.ItemChronicleData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.Optional;
import java.util.function.Supplier;

public record SelectTitlePacket(
        int targetKind,
        int slotIndex,
        BlockPos pedestalPos,
        Optional<ResourceLocation> titleId
) {
    public static final int TARGET_PLAYER_INV = 0;
    public static final int TARGET_CONTAINER = 1;
    public static final int TARGET_PEDESTAL = 2;

    public SelectTitlePacket {
        pedestalPos = pedestalPos == null ? BlockPos.ZERO : pedestalPos.immutable();
        titleId = titleId == null ? Optional.empty() : titleId;
    }

    public static void encode(SelectTitlePacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.targetKind);
        buf.writeVarInt(packet.slotIndex);
        buf.writeBlockPos(packet.pedestalPos);
        buf.writeBoolean(packet.titleId.isPresent());
        packet.titleId.ifPresent(buf::writeResourceLocation);
    }

    public static SelectTitlePacket decode(FriendlyByteBuf buf) {
        int targetKind = buf.readVarInt();
        int slotIndex = buf.readVarInt();
        BlockPos pedestalPos = buf.readBlockPos();
        Optional<ResourceLocation> titleId = buf.readBoolean()
                ? Optional.of(buf.readResourceLocation())
                : Optional.empty();
        return new SelectTitlePacket(targetKind, slotIndex, pedestalPos, titleId);
    }

    public static void handle(SelectTitlePacket packet, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) {
                return;
            }

            ItemStack target = ItemStack.EMPTY;
            ChroniclerPedestalBlockEntity pedestal = null;

            switch (packet.targetKind()) {
                case TARGET_PLAYER_INV -> {
                    int slot = packet.slotIndex();
                    if (slot >= 0 && slot < player.getInventory().getContainerSize()) {
                        target = player.getInventory().getItem(slot);
                    }
                }
                case TARGET_CONTAINER -> {
                    int slot = packet.slotIndex();
                    if (player.containerMenu != null && slot >= 0 && slot < player.containerMenu.slots.size()) {
                        target = player.containerMenu.getSlot(slot).getItem();
                    }
                }
                case TARGET_PEDESTAL -> {
                    if (player.distanceToSqr(Vec3.atCenterOf(packet.pedestalPos())) <= 64.0
                            && player.level().isLoaded(packet.pedestalPos())
                            && player.level().getBlockEntity(packet.pedestalPos()) instanceof ChroniclerPedestalBlockEntity be) {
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

            ItemChronicleData data = ChronicleStorage.get(target);
            if (data == null) {
                return;
            }
            if (packet.titleId().isPresent() && !data.unlockedTitles().contains(packet.titleId().get())) {
                return;
            }

            ItemChronicleData updated = data.withActiveTitle(packet.titleId());
            if (updated.equals(data)) {
                return;
            }

            ChronicleStorage.set(target, updated);
            if (pedestal != null) {
                pedestal.setDisplayedItem(target);
            } else if (packet.targetKind() == TARGET_CONTAINER) {
                player.containerMenu.broadcastChanges();
            } else {
                player.getInventory().setChanged();
            }
        });
        context.setPacketHandled(true);
    }
}
