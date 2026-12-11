package net.stargatenox;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.stargatenox.client.ClientSetup;
import net.stargatenox.compat.cc.CcCompat;
import net.stargatenox.compat.jsg.JsgCompat;
import net.stargatenox.compat.jsg.JsgNox;
import net.stargatenox.net.Network;
import org.slf4j.Logger;

@Mod("stargatenox")
public class StargateNox {
    public static final String MODID = "stargatenox";
    public static final Logger LOGGER = LogUtils.getLogger();

    public StargateNox() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModRegistry.register(modBus);
        if (JsgCompat.LOADED) {
            JsgNox.register(modBus);
        }

        modBus.addListener(this::commonSetup);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientSetup.init(modBus);
        }
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(Network::register);
        if (ModList.get().isLoaded("computercraft")) {
            event.enqueueWork(CcCompat::init);
        }
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation("stargatenox", path);
    }
}
