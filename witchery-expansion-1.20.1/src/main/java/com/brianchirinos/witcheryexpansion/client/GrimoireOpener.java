package com.brianchirinos.witcheryexpansion.client;

import net.minecraft.client.Minecraft;

public final class GrimoireOpener {
    private GrimoireOpener() {
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new GrimoireScreen());
    }
}
