package com.chroniclesofsteel.compat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class AccessorySlotCompat {
    private static final String ACCESSORIES_MOD_ID = "accessories";

    private static volatile boolean reflectionInitialized;
    private static Method getOptionallyMethod;
    private static Method getAllEquippedMethod;
    private static Method entryStackMethod;

    private AccessorySlotCompat() {
    }

    public static List<ItemStack> getEquippedAccessories(LivingEntity entity) {
        if (entity == null || !ModList.get().isLoaded(ACCESSORIES_MOD_ID)) {
            return List.of();
        }
        initReflection();
        if (getOptionallyMethod == null || getAllEquippedMethod == null || entryStackMethod == null) {
            return List.of();
        }
        try {
            Object optCap = getOptionallyMethod.invoke(null, entity);
            if (!(optCap instanceof Optional<?> optional) || optional.isEmpty()) {
                return List.of();
            }
            Object cap = optional.get();
            Object equippedObj = getAllEquippedMethod.invoke(cap);
            if (!(equippedObj instanceof Iterable<?> entries)) {
                return List.of();
            }
            List<ItemStack> result = new ArrayList<>();
            for (Object entry : entries) {
                if (entry == null) {
                    continue;
                }
                Object stackObj = entryStackMethod.invoke(entry);
                if (stackObj instanceof ItemStack stack && !stack.isEmpty()) {
                    result.add(stack);
                }
            }
            return result;
        } catch (Throwable ignored) {
            return List.of();
        }
    }

    private static void initReflection() {
        if (reflectionInitialized) {
            return;
        }
        synchronized (AccessorySlotCompat.class) {
            if (reflectionInitialized) {
                return;
            }
            try {
                Class<?> capClass = Class.forName("io.wispforest.accessories.api.AccessoriesCapability");
                Class<?> refClass = Class.forName("io.wispforest.accessories.api.slot.SlotEntryReference");
                getOptionallyMethod = capClass.getMethod("getOptionally", LivingEntity.class);
                getAllEquippedMethod = capClass.getMethod("getAllEquipped");
                entryStackMethod = refClass.getMethod("stack");
            } catch (Throwable ignored) {
                getOptionallyMethod = null;
                getAllEquippedMethod = null;
                entryStackMethod = null;
            } finally {
                reflectionInitialized = true;
            }
        }
    }
}
