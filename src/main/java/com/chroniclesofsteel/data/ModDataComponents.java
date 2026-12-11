package com.chroniclesofsteel.data;

import com.chroniclesofsteel.ChroniclesOfSteel;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister.DataComponents REGISTRAR =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ChroniclesOfSteel.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemChronicleData>> CHRONICLE =
            REGISTRAR.registerComponentType(
                    "chronicle",
                    builder -> builder
                            .persistent(ItemChronicleData.CODEC)
                            .networkSynchronized(ItemChronicleData.STREAM_CODEC)
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SealedSoulData>> SEALED_SOUL =
            REGISTRAR.registerComponentType(
                    "sealed_soul",
                    builder -> builder
                            .persistent(SealedSoulData.CODEC)
                            .networkSynchronized(SealedSoulData.STREAM_CODEC)
            );

    private ModDataComponents() {
    }
}
