package com.chroniclesofsteel;

import com.chroniclesofsteel.command.ChroniclesCommand;
import com.chroniclesofsteel.config.ModClientConfig;
import com.chroniclesofsteel.config.ModCommonConfig;
import com.chroniclesofsteel.event.ChronicleCombatHandler;
import com.chroniclesofsteel.event.ChronicleDefenseHandler;
import com.chroniclesofsteel.event.ChronicleMiningHandler;
import com.chroniclesofsteel.event.ChronicleOriginHandler;
import com.chroniclesofsteel.network.ModNetwork;
import com.chroniclesofsteel.registry.ModBlockEntities;
import com.chroniclesofsteel.registry.ModBlocks;
import com.chroniclesofsteel.registry.ModCreativeTabs;
import com.chroniclesofsteel.registry.ModItems;
import com.chroniclesofsteel.ritual.MasterMarkService;
import com.chroniclesofsteel.trait.BrokenRelicService;
import com.chroniclesofsteel.trait.ForgedUnityService;
import com.chroniclesofsteel.trait.TraitEffectsHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(ChroniclesOfSteel.MOD_ID)
public class ChroniclesOfSteel {
    public static final String MOD_ID = "chronicles_of_steel";

    public ChroniclesOfSteel() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ModCommonConfig.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ModClientConfig.SPEC);

        ModBlocks.REGISTRAR.register(modEventBus);
        ModItems.REGISTRAR.register(modEventBus);
        ModBlockEntities.REGISTRAR.register(modEventBus);
        ModCreativeTabs.REGISTRAR.register(modEventBus);

        ModNetwork.register();

        MinecraftForge.EVENT_BUS.register(ChronicleOriginHandler.class);
        MinecraftForge.EVENT_BUS.register(ChronicleCombatHandler.class);
        MinecraftForge.EVENT_BUS.register(ChronicleMiningHandler.class);
        MinecraftForge.EVENT_BUS.register(ChronicleDefenseHandler.class);
        MinecraftForge.EVENT_BUS.register(TraitEffectsHandler.class);
        MinecraftForge.EVENT_BUS.register(BrokenRelicService.class);
        MinecraftForge.EVENT_BUS.register(ForgedUnityService.class);
        MinecraftForge.EVENT_BUS.register(MasterMarkService.class);
        MinecraftForge.EVENT_BUS.register(ChroniclesCommand.class);
    }
}
