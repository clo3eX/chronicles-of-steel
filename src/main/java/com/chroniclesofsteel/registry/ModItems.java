package com.chroniclesofsteel.registry;

import com.chroniclesofsteel.ChroniclesOfSteel;
import com.chroniclesofsteel.item.ChroniclerTomeItem;
import com.chroniclesofsteel.item.MemoryShardItem;
import com.chroniclesofsteel.item.SmithingStampItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = ChroniclesOfSteel.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ModItems {
    public static final DeferredRegister.Items REGISTRAR =
            DeferredRegister.createItems(ChroniclesOfSteel.MOD_ID);

    public static final DeferredItem<BlockItem> CHRONICLER_PEDESTAL =
            REGISTRAR.registerSimpleBlockItem("chronicler_pedestal", ModBlocks.CHRONICLER_PEDESTAL);

    public static final DeferredItem<BlockItem> ARMORY_STAND =
            REGISTRAR.registerSimpleBlockItem("armory_stand", ModBlocks.ARMORY_STAND);

    public static final DeferredItem<MemoryShardItem> MEMORY_SHARD =
            REGISTRAR.registerItem(
                    "memory_shard",
                    MemoryShardItem::new,
                    new Item.Properties().stacksTo(1)
            );

    public static final DeferredItem<SmithingStampItem> SMITHING_STAMP =
            REGISTRAR.registerItem(
                    "smithing_stamp",
                    SmithingStampItem::new,
                    new Item.Properties().stacksTo(1)
            );

    public static final DeferredItem<ChroniclerTomeItem> CHRONICLER_TOME =
            REGISTRAR.registerItem(
                    "chronicler_tome",
                    ChroniclerTomeItem::new,
                    new Item.Properties().stacksTo(16)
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
