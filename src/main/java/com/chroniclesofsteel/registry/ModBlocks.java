package com.chroniclesofsteel.registry;

import com.chroniclesofsteel.ChroniclesOfSteel;
import com.chroniclesofsteel.block.ArmoryStandBlock;
import com.chroniclesofsteel.block.ChroniclerPedestalBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> REGISTRAR =
            DeferredRegister.create(ForgeRegistries.BLOCKS, ChroniclesOfSteel.MOD_ID);

    public static final RegistryObject<ChroniclerPedestalBlock> CHRONICLER_PEDESTAL =
            REGISTRAR.register(
                    "chronicler_pedestal",
                    () -> new ChroniclerPedestalBlock(
                            BlockBehaviour.Properties.of()
                                    .mapColor(MapColor.DEEPSLATE)
                                    .strength(3.5f, 6.0f)
                                    .requiresCorrectToolForDrops()
                                    .sound(SoundType.DEEPSLATE)
                                    .noOcclusion()
                                    .lightLevel(state -> state.getValue(ChroniclerPedestalBlock.AURA_LIGHT))
                    )
            );

    public static final RegistryObject<ArmoryStandBlock> ARMORY_STAND =
            REGISTRAR.register(
                    "armory_stand",
                    () -> new ArmoryStandBlock(
                            BlockBehaviour.Properties.of()
                                    .mapColor(MapColor.DEEPSLATE)
                                    .strength(3.0f, 6.0f)
                                    .requiresCorrectToolForDrops()
                                    .sound(SoundType.WOOD)
                                    .noOcclusion()
                                    .lightLevel(state -> state.getValue(ArmoryStandBlock.UNITY_LIT) ? 10 : 0)
                    )
            );

    private ModBlocks() {
    }
}
