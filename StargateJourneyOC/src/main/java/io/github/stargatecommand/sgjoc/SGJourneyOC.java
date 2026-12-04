package io.github.stargatecommand.sgjoc;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * Stargate Journey's computer interfaces as OpenComputers components.
 *
 * Stargate Journey speaks to computers through CC: Tweaked only. OpenComputers Community
 * Edition can show CC: Tweaked peripherals to its computers, but its bridge leaves out the
 * interface's plain methods (getChevronsEngaged, isStargateConnected, ...) and skips the
 * ones that run on the server thread (engageSymbol, rotateClockwise, openIris, ...), so a
 * gate cannot be dialed that way. This mod puts its own driver in front of those blocks:
 * an OpenComputers Adapter next to a basic, crystal or advanced crystal interface (or a
 * transceiver, or transport rings) gives the computer a component with the same name and
 * the same methods and events as the CC: Tweaked peripheral.
 */
@Mod(SGJourneyOC.MOD_ID)
public final class SGJourneyOC {
    public static final String MOD_ID = "sgjoc";
    public static final Logger LOG = LogUtils.getLogger();

    public SGJourneyOC() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        bus.addListener(this::setup);
        bus.addListener(this::enqueueIMC);
    }

    private void setup(FMLCommonSetupEvent event) {
        // OpenComputers sets up its driver registry in its own setup; enqueued work runs after
        // every mod's setup, and before OpenComputers closes the registry at load complete
        event.enqueueWork(() -> {
            if (li.cil.oc.api.API.driver == null) {
                LOG.error("OpenComputers' driver registry is not ready; Stargate Journey interfaces will not show up as components");
                return;
            }
            li.cil.oc.api.Driver.add(new InterfaceDriver());
            LOG.info("Stargate Journey interfaces registered as OpenComputers components");
        });
    }

    private void enqueueIMC(InterModEnqueueEvent event) {
        // keep OpenComputers' own CC: Tweaked bridge off these blocks, or every event would
        // reach the computer twice and two drivers would answer the same methods
        for (String name : InterfaceDriver.BLOCK_ENTITIES) {
            InterModComms.sendTo("opencomputers", "blacklistPeripheral", () -> name);
        }
    }
}
