package com.chroniclesofsteel;

import com.chroniclesofsteel.command.ChroniclesCommand;
import com.chroniclesofsteel.config.ModClientConfig;
import com.chroniclesofsteel.config.ModCommonConfig;
import com.chroniclesofsteel.data.ModDataComponents;
import com.chroniclesofsteel.event.ChronicleCombatHandler;
import com.chroniclesofsteel.event.ChronicleDefenseHandler;
import com.chroniclesofsteel.event.ChronicleMiningHandler;
import com.chroniclesofsteel.event.ChronicleOriginHandler;
import com.chroniclesofsteel.registry.ModBlockEntities;
import com.chroniclesofsteel.registry.ModBlocks;
import com.chroniclesofsteel.registry.ModCreativeTabs;
import com.chroniclesofsteel.registry.ModItems;
import com.chroniclesofsteel.ritual.MasterMarkService;
import com.chroniclesofsteel.trait.BrokenRelicService;
import com.chroniclesofsteel.trait.ForgedUnityService;
import com.chroniclesofsteel.trait.TraitEffectsHandler;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;

@Mod(ChroniclesOfSteel.MOD_ID)
public class ChroniclesOfSteel {
    public static final String MOD_ID = "chronicles_of_steel";

    public ChroniclesOfSteel(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, ModCommonConfig.SPEC);
        modContainer.registerConfig(ModConfig.Type.CLIENT, ModClientConfig.SPEC);

        ModDataComponents.REGISTRAR.register(modEventBus);
        ModBlocks.REGISTRAR.register(modEventBus);
        ModItems.REGISTRAR.register(modEventBus);
        ModBlockEntities.REGISTRAR.register(modEventBus);
        ModCreativeTabs.REGISTRAR.register(modEventBus);

        NeoForge.EVENT_BUS.register(ChronicleOriginHandler.class);
        NeoForge.EVENT_BUS.register(ChronicleCombatHandler.class);
        NeoForge.EVENT_BUS.register(ChronicleMiningHandler.class);
        NeoForge.EVENT_BUS.register(ChronicleDefenseHandler.class);
        NeoForge.EVENT_BUS.register(TraitEffectsHandler.class);
        NeoForge.EVENT_BUS.register(BrokenRelicService.class);
        NeoForge.EVENT_BUS.register(ForgedUnityService.class);
        NeoForge.EVENT_BUS.register(MasterMarkService.class);
        NeoForge.EVENT_BUS.register(ChroniclesCommand.class);
    }
}
