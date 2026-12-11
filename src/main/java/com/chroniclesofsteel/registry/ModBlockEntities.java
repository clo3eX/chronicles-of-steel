package com.chroniclesofsteel.registry;

import com.chroniclesofsteel.ChroniclesOfSteel;
import com.chroniclesofsteel.block.ArmoryStandBlockEntity;
import com.chroniclesofsteel.block.ChroniclerPedestalBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> REGISTRAR =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ChroniclesOfSteel.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChroniclerPedestalBlockEntity>> CHRONICLER_PEDESTAL =
            REGISTRAR.register(
                    "chronicler_pedestal",
                    () -> BlockEntityType.Builder.of(
                            ChroniclerPedestalBlockEntity::new,
                            ModBlocks.CHRONICLER_PEDESTAL.get()
                    ).build(null)
            );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArmoryStandBlockEntity>> ARMORY_STAND =
            REGISTRAR.register(
                    "armory_stand",
                    () -> BlockEntityType.Builder.of(
                            ArmoryStandBlockEntity::new,
                            ModBlocks.ARMORY_STAND.get()
                    ).build(null)
            );

    private ModBlockEntities() {
    }
}
