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

    static final Capability<IPeripheral> PERIPHERAL = CapabilityManager.get(new CapabilityToken<>() {});

    static boolean isStargateJourneyBlock(BlockEntity be) {
        for (Class<?> c = be.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            if (BLOCK_ENTITIES.contains(c.getName())) return true;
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
        return be != null && isStargateJourneyBlock(be) && peripheralOf(be, side) != null;
    }

    @Override
    public ManagedEnvironment createEnvironment(Level level, BlockPos pos, Direction side) {
        BlockEntity be = level.getBlockEntity(pos);
        IPeripheral p = peripheralOf(be, side);
        return p == null ? null : new PeripheralEnvironment(be, side, p);
    }
}
