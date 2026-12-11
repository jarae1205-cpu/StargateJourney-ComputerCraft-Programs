package net.stargatenox.client;

import net.minecraft.client.Minecraft;
import net.stargatenox.net.OpenDialScreenMsg;

public final class ClientHooks {
    private ClientHooks() {
    }

    public static void openDialScreen(OpenDialScreenMsg msg) {
        Minecraft.getInstance().setScreen(new DialScreen(msg));
    }
}
