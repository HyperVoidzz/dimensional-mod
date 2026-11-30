package com.dimensional.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public class ClientHooks {
    public static void open(BlockPos pos) {
        Minecraft.getInstance().setScreen(new TerminalScreen(pos));
    }
}
