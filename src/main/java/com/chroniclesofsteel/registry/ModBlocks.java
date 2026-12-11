package com.chroniclesofsteel.registry;

import com.chroniclesofsteel.ChroniclesOfSteel;
import com.chroniclesofsteel.block.ArmoryStandBlock;
import com.chroniclesofsteel.block.ChroniclerPedestalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks REGISTRAR =
            DeferredRegister.createBlocks(ChroniclesOfSteel.MOD_ID);

    public static final DeferredBlock<ChroniclerPedestalBlock> CHRONICLER_PEDESTAL =
            REGISTRAR.registerBlock(
                    "chronicler_pedestal",
                    ChroniclerPedestalBlock::new,
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.DEEPSLATE)
                            .strength(3.5f, 6.0f)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.DEEPSLATE)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(ChroniclerPedestalBlock.AURA_LIGHT))
            );

    public static final DeferredBlock<ArmoryStandBlock> ARMORY_STAND =
            REGISTRAR.registerBlock(
                    "armory_stand",
                    ArmoryStandBlock::new,
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.DEEPSLATE)
                            .strength(3.0f, 6.0f)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.WOOD)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(ArmoryStandBlock.UNITY_LIT) ? 10 : 0)
            );

    private ModBlocks() {
    }
}
