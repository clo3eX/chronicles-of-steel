package com.chroniclesofsteel.data;

import net.minecraft.nbt.CompoundTag;

public record SealedSoulData(ItemChronicleData chronicle, String sourceItemName) {
    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.put("Chronicle", chronicle.toTag());
        tag.putString("SourceItemName", sourceItemName);
        return tag;
    }

    public static SealedSoulData fromTag(CompoundTag tag) {
        ItemChronicleData chronicle = ItemChronicleData.fromTag(tag.getCompound("Chronicle"));
        String sourceItemName = tag.getString("SourceItemName");
        return new SealedSoulData(chronicle, sourceItemName);
    }
}
