package com.chroniclesofsteel.registry;

import com.chroniclesofsteel.ChroniclesOfSteel;
import com.chroniclesofsteel.block.ArmoryStandBlockEntity;
import com.chroniclesofsteel.block.ChroniclerPedestalBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> REGISTRAR =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ChroniclesOfSteel.MOD_ID);

    public static final RegistryObject<BlockEntityType<ChroniclerPedestalBlockEntity>> CHRONICLER_PEDESTAL =
            REGISTRAR.register(
                    "chronicler_pedestal",
                    () -> BlockEntityType.Builder.of(
                            ChroniclerPedestalBlockEntity::new,
                            ModBlocks.CHRONICLER_PEDESTAL.get()
                    ).build(null)
            );

    public static final RegistryObject<BlockEntityType<ArmoryStandBlockEntity>> ARMORY_STAND =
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
