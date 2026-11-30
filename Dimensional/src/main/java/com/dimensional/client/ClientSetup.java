package com.dimensional.client;

import com.dimensional.DimPortalBE;
import com.dimensional.Dimensional;
import com.dimensional.ModRegistry;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Dimensional.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void colors(RegisterColorHandlersEvent.Block e) {
        e.register((state, level, pos, tint) -> {
            if (level != null && pos != null && level.getBlockEntity(pos) instanceof DimPortalBE be) return be.color;
            return 0xA020F0;
        }, ModRegistry.PORTAL.get());
    }
}
