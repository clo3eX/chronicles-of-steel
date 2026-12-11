package com.chroniclesofsteel.compat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class AccessorySlotCompat {
    private static final String CURIOS_MOD_ID = "curios";

    private static volatile boolean reflectionInitialized;
    private static Method getCuriosInventoryMethod;
    private static Method lazyResolveMethod;
    private static Method getEquippedCuriosMethod;
    private static Method getSlotsMethod;
    private static Method getStackInSlotMethod;

    private AccessorySlotCompat() {
    }

    public static List<ItemStack> getEquippedAccessories(LivingEntity entity) {
        if (entity == null || !ModList.get().isLoaded(CURIOS_MOD_ID)) {
            return List.of();
        }
        initReflection();
        if (getCuriosInventoryMethod == null || lazyResolveMethod == null
                || getEquippedCuriosMethod == null || getSlotsMethod == null || getStackInSlotMethod == null) {
            return List.of();
        }
        try {
            Object lazy = getCuriosInventoryMethod.invoke(null, entity);
            if (lazy == null) {
                return List.of();
            }
            Object opt = lazyResolveMethod.invoke(lazy);
            if (!(opt instanceof Optional<?> optional) || optional.isEmpty()) {
                return List.of();
            }
            Object handler = optional.get();
            Object itemHandler = getEquippedCuriosMethod.invoke(handler);
            if (itemHandler == null) {
                return List.of();
            }
            int slots = (int) getSlotsMethod.invoke(itemHandler);
            List<ItemStack> result = new ArrayList<>();
            for (int i = 0; i < slots; i++) {
                Object stackObj = getStackInSlotMethod.invoke(itemHandler, i);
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
                Class<?> curiosApi = Class.forName("top.theillusivec4.curios.api.CuriosApi");
                Class<?> lazyOptional = Class.forName("net.minecraftforge.common.util.LazyOptional");
                Class<?> itemHandler = Class.forName("top.theillusivec4.curios.api.type.capability.ICuriosItemHandler");
                Class<?> modHandler = Class.forName("net.minecraftforge.items.IItemHandlerModifiable");
                getCuriosInventoryMethod = curiosApi.getMethod("getCuriosInventory", LivingEntity.class);
                lazyResolveMethod = lazyOptional.getMethod("resolve");
                getEquippedCuriosMethod = itemHandler.getMethod("getEquippedCurios");
                getSlotsMethod = modHandler.getMethod("getSlots");
                getStackInSlotMethod = modHandler.getMethod("getStackInSlot", int.class);
            } catch (Throwable ignored) {
                getCuriosInventoryMethod = null;
                lazyResolveMethod = null;
                getEquippedCuriosMethod = null;
                getSlotsMethod = null;
                getStackInSlotMethod = null;
            } finally {
                reflectionInitialized = true;
            }
        }
    }
}
