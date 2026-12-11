package com.chroniclesofsteel.registry;

import com.chroniclesofsteel.ChroniclesOfSteel;
import com.chroniclesofsteel.item.ChroniclerTomeItem;
import com.chroniclesofsteel.item.MemoryShardItem;
import com.chroniclesofsteel.item.SmithingStampItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = ChroniclesOfSteel.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModItems {
    public static final DeferredRegister<Item> REGISTRAR =
            DeferredRegister.create(ForgeRegistries.ITEMS, ChroniclesOfSteel.MOD_ID);

    public static final RegistryObject<BlockItem> CHRONICLER_PEDESTAL =
            REGISTRAR.register(
                    "chronicler_pedestal",
                    () -> new BlockItem(ModBlocks.CHRONICLER_PEDESTAL.get(), new Item.Properties())
            );

    public static final RegistryObject<BlockItem> ARMORY_STAND =
            REGISTRAR.register(
                    "armory_stand",
                    () -> new BlockItem(ModBlocks.ARMORY_STAND.get(), new Item.Properties())
            );

    public static final RegistryObject<MemoryShardItem> MEMORY_SHARD =
            REGISTRAR.register(
                    "memory_shard",
                    () -> new MemoryShardItem(new Item.Properties().stacksTo(1))
            );

    public static final RegistryObject<SmithingStampItem> SMITHING_STAMP =
            REGISTRAR.register(
                    "smithing_stamp",
                    () -> new SmithingStampItem(new Item.Properties().stacksTo(1))
            );

    public static final RegistryObject<ChroniclerTomeItem> CHRONICLER_TOME =
            REGISTRAR.register(
                    "chronicler_tome",
                    () -> new ChroniclerTomeItem(new Item.Properties().stacksTo(16))
            );

    private ModItems() {
    }

    @SubscribeEvent
    public static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(CHRONICLER_PEDESTAL);
            event.accept(ARMORY_STAND);
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(MEMORY_SHARD);
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(SMITHING_STAMP);
            event.accept(CHRONICLER_TOME);
        }
    }
}
