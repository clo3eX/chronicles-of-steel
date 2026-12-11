package com.chroniclesofsteel.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class ChronicleStorage {
    public static final String TAG_KEY = "ChroniclesOfSteel";
    public static final String SEALED_SOUL_TAG = "SealedSoul";

    private ChronicleStorage() {
    }

    @Nullable
    public static ItemChronicleData get(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        CompoundTag tag = stack.getTagElement(TAG_KEY);
        return tag != null ? ItemChronicleData.fromTag(tag) : null;
    }

    public static boolean has(ItemStack stack) {
        return !stack.isEmpty() && stack.getTagElement(TAG_KEY) != null;
    }

    public static void set(ItemStack stack, ItemChronicleData data) {
        if (stack.isEmpty() || data == null) {
            return;
        }
        stack.getOrCreateTag().put(TAG_KEY, data.toTag());
    }

    @Nullable
    public static SealedSoulData getSealedSoul(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        CompoundTag tag = stack.getTagElement(SEALED_SOUL_TAG);
        return tag != null ? SealedSoulData.fromTag(tag) : null;
    }

    public static boolean hasSealedSoul(ItemStack stack) {
        return !stack.isEmpty() && stack.getTagElement(SEALED_SOUL_TAG) != null;
    }

    public static void setSealedSoul(ItemStack stack, @Nullable SealedSoulData data) {
        if (stack.isEmpty()) {
            return;
        }
        if (data == null) {
            stack.removeTagKey(SEALED_SOUL_TAG);
            return;
        }
        stack.getOrCreateTag().put(SEALED_SOUL_TAG, data.toTag());
    }
}
