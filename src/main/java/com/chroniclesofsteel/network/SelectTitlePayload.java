package com.chroniclesofsteel.network;

import com.chroniclesofsteel.ChroniclesOfSteel;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

public record SelectTitlePayload(
        int targetKind,
        int slotIndex,
        BlockPos pedestalPos,
        Optional<ResourceLocation> titleId
) implements CustomPacketPayload {
    public static final int TARGET_PLAYER_INV = 0;
    public static final int TARGET_CONTAINER = 1;
    public static final int TARGET_PEDESTAL = 2;

    public static final CustomPacketPayload.Type<SelectTitlePayload> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(ChroniclesOfSteel.MOD_ID, "select_title")
    );

    public static final StreamCodec<ByteBuf, SelectTitlePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            SelectTitlePayload::targetKind,
            ByteBufCodecs.VAR_INT,
            SelectTitlePayload::slotIndex,
            BlockPos.STREAM_CODEC,
            SelectTitlePayload::pedestalPos,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC),
            SelectTitlePayload::titleId,
            SelectTitlePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
