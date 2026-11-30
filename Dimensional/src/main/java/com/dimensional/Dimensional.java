package com.dimensional;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod(Dimensional.MODID)
public class Dimensional {
    public static final String MODID = "dimensional";

    public Dimensional() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModRegistry.register(bus);
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(ModNetwork::init));
        bus.addListener(ModRegistry::addToTab);
        MinecraftForge.EVENT_BUS.register(new ModEvents());
    }
}
