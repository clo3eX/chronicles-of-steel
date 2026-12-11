package com.chroniclesofsteel.registry;

import com.chroniclesofsteel.ChroniclesOfSteel;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> REGISTRAR =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ChroniclesOfSteel.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB =
            REGISTRAR.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.chronicles_of_steel"))
                    .icon(() -> new ItemStack(ModItems.CHRONICLER_PEDESTAL.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.CHRONICLER_PEDESTAL.get());
                        output.accept(ModItems.ARMORY_STAND.get());
                        output.accept(ModItems.MEMORY_SHARD.get());
                        output.accept(ModItems.SMITHING_STAMP.get());
                        output.accept(ModItems.CHRONICLER_TOME.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }
}
