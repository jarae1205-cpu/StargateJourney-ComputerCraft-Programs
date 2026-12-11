package net.stargatenox.client;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.stargatenox.ModRegistry;
import net.stargatenox.compat.jsg.JsgCompat;
import net.stargatenox.compat.jsg.JsgLookTextures;
import net.stargatenox.compat.jsg.JsgNox;

public final class ClientSetup {
    private ClientSetup() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(ClientSetup::registerRenderers);
        if (JsgCompat.LOADED) {
            modBus.addListener(JsgNox::registerRenderers);
            JsgLookTextures.init();
        }

        modBus.addListener(JsgParts::register);
        if ("true".equals(System.getProperty("sgn.rig"))) {
            MinecraftForge.EVENT_BUS.register(DevRig.class);
        }
    }

    private static void registerRenderers(RegisterRenderers event) {
        event.registerBlockEntityRenderer((BlockEntityType)ModRegistry.STARGATE_BE.get(), StargateRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType)ModRegistry.CURVED_DHD_BE.get(), CurvedDhdRenderer::new);
    }
}
