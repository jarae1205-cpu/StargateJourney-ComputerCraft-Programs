package io.github.stargatecommand.sgjoc;

import dan200.computercraft.api.peripheral.IPeripheral;
import li.cil.oc.api.driver.DriverBlock;
import li.cil.oc.api.network.ManagedEnvironment;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ForgeCapabilities;

import java.util.List;

/**
 * Finds Stargate Journey's computer blocks next to an OpenComputers Adapter.
 *
 * The blocks are matched by class name, so this mod does not need Stargate Journey's
 * classes to compile, and the peripheral is fetched through CC: Tweaked's capability,
 * so every method Stargate Journey gives CC: Tweaked comes through unchanged.
 */
final class InterfaceDriver implements DriverBlock {
    /** Stargate Journey's block entities that hand CC: Tweaked a peripheral. */
    static final List<String> BLOCK_ENTITIES = List.of(
            // basic, crystal and advanced crystal interface
            "net.povstalec.sgjourney.common.block_entities.tech_interface.AbstractInterfaceEntity",
            "net.povstalec.sgjourney.common.block_entities.tech.TransceiverEntity",
            "net.povstalec.sgjourney.common.block_entities.transporter.AbstractTransporterEntity");

    /** Stargate Journey's blocks that store energy; they offer it only once they have loaded. */
    static final String ENERGY_BLOCK_ENTITY = "net.povstalec.sgjourney.common.block_entities.tech.EnergyBlockEntity";

    static final Capability<IPeripheral> PERIPHERAL = CapabilityManager.get(new CapabilityToken<>() {});

    static boolean isStargateJourneyBlock(BlockEntity be) {
        return extendsAny(be, BLOCK_ENTITIES);
    }

    private static boolean extendsAny(BlockEntity be, List<String> names) {
        for (Class<?> c = be.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            if (names.contains(c.getName())) return true;
        }
        return false;
    }

    /**
     * True once the block has loaded. Stargate Journey gives its blocks their energy storage
     * as they load, and OpenComputers' energy driver joins this one on the same Adapter
     * side. Waiting for it keeps the pair together, so the Adapter finds the same drivers
     * as when it saved, and keeps the component's address over a restart. (It checks its
     * sides again when the interface updates its neighbours on loading.)
     */
    static boolean hasLoaded(BlockEntity be) {
        if (!extendsAny(be, List.of(ENERGY_BLOCK_ENTITY))) return true;
        if (be.getCapability(ForgeCapabilities.ENERGY, null).isPresent()) return true;
        for (Direction d : Direction.values()) {
            if (be.getCapability(ForgeCapabilities.ENERGY, d).isPresent()) return true;
        }
        return false;
    }

    /** The CC: Tweaked peripheral of a block, from the given side or any side. */
    static IPeripheral peripheralOf(BlockEntity be, Direction side) {
        if (be == null || be.isRemoved()) return null;
        IPeripheral p = be.getCapability(PERIPHERAL, side).orElse(null);
        if (p == null) p = be.getCapability(PERIPHERAL, null).orElse(null);
        if (p == null) {
            for (Direction d : Direction.values()) {
                p = be.getCapability(PERIPHERAL, d).orElse(null);
                if (p != null) break;
            }
        }
        return p;
    }

    @Override
    public boolean worksWith(Level level, BlockPos pos, Direction side) {
        BlockEntity be = level.getBlockEntity(pos);
        return be != null && isStargateJourneyBlock(be) && hasLoaded(be) && peripheralOf(be, side) != null;
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        BlockEntity be = level.getBlockEntity(pos);
        IPeripheral p = peripheralOf(be, side);
        return p == null ? null : new PeripheralEnvironment(be, side, p);
    }
}
