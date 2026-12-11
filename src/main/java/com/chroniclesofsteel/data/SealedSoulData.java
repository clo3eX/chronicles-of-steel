package com.chroniclesofsteel.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record SealedSoulData(ItemChronicleData chronicle, String sourceItemName) {
    public static final Codec<SealedSoulData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemChronicleData.CODEC.fieldOf("chronicle").forGetter(SealedSoulData::chronicle),
            Codec.STRING.fieldOf("source_item_name").forGetter(SealedSoulData::sourceItemName)
    ).apply(instance, SealedSoulData::new));

    public static final StreamCodec<ByteBuf, SealedSoulData> STREAM_CODEC = StreamCodec.composite(
            ItemChronicleData.STREAM_CODEC, SealedSoulData::chronicle,
            ByteBufCodecs.STRING_UTF8, SealedSoulData::sourceItemName,
            SealedSoulData::new
    );
}
