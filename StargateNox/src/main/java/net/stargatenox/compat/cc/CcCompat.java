package net.stargatenox.compat.cc;

import dan200.computercraft.api.ForgeComputerCraftAPI;
import dan200.computercraft.api.peripheral.IComputerAccess;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.util.LazyOptional;
import net.stargatenox.CurvedDhdBlock;
import net.stargatenox.DhdBlock;
import net.stargatenox.GatePartBlock;
import net.stargatenox.StargateBlock;
import net.stargatenox.StargateBlockEntity;
import net.stargatenox.StargateNox;
import org.jetbrains.annotations.Nullable;

public final class CcCompat {
    private static final Map<GlobalPos, GatePeripheral> PERIPHERALS = new ConcurrentHashMap<>();

    private CcCompat() {
    }

    public static void init() {
        ForgeComputerCraftAPI.registerPeripheralProvider((level, pos, side) -> {
            GatePeripheral p = level instanceof ServerLevel sl ? peripheralAt(sl, pos) : null;
            return p == null ? LazyOptional.empty() : LazyOptional.of(() -> p);
        });
        StargateBlockEntity.LISTENERS.add(CcCompat::onGateEvent);
        StargateNox.LOGGER.info("Stargate Nox: CC: Tweaked computers can now control Stargates");
    }

    @Nullable
    private static GatePeripheral peripheralAt(ServerLevel level, BlockPos pos) {
        Block b = level.getBlockState(pos).getBlock();
        BlockPos gate = null;
        if (b instanceof StargateBlock) {
            gate = pos;
        } else if (b instanceof GatePartBlock) {
            gate = StargateBlock.findBase(level, pos);
        } else if (b instanceof DhdBlock || b instanceof CurvedDhdBlock) {
            StargateBlockEntity be = DhdBlock.nearestGate(level, pos);
            if (be != null) {
                gate = be.getBlockPos();
            }
        }

        if (gate != null && level.getBlockEntity(gate) instanceof StargateBlockEntity) {
            GlobalPos key = GlobalPos.of(level.dimension(), gate.immutable());
            GatePeripheral p = PERIPHERALS.get(key);
            if (p == null || !p.isIn(level)) {
                p = new GatePeripheral(level, gate);
                PERIPHERALS.put(key, p);
            }

            return p;
        } else {
            return null;
        }
    }

    private static void onGateEvent(StargateBlockEntity gate, String event, Object... args) {
        if (gate.getLevel() != null) {
            GatePeripheral p = PERIPHERALS.get(GlobalPos.of(gate.getLevel().dimension(), gate.getBlockPos()));
            if (p != null) {
                for (IComputerAccess c : p.computers) {
                    Object[] full = new Object[args.length + 1];
                    full[0] = c.getAttachmentName();
                    System.arraycopy(args, 0, full, 1, args.length);
                    c.queueEvent(event, full);
                }
            }
        }
    }
}
