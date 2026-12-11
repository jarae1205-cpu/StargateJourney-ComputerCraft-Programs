package net.stargatenox.compat.cc;

import dan200.computercraft.api.lua.IArguments;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.stargatenox.GateNetwork;
import net.stargatenox.StargateBlockEntity;
import org.jetbrains.annotations.Nullable;

public class GatePeripheral implements IPeripheral {
    private final ServerLevel level;
    private final BlockPos pos;
    final Set<IComputerAccess> computers = new CopyOnWriteArraySet<>();

    GatePeripheral(ServerLevel level, BlockPos pos) {
        this.level = level;
        this.pos = pos.immutable();
    }

    boolean isIn(ServerLevel l) {
        return this.level == l;
    }

    public String getType() {
        return "noxgate";
    }

    public void attach(IComputerAccess computer) {
        this.computers.add(computer);
    }

    public void detach(IComputerAccess computer) {
        this.computers.remove(computer);
    }

    public boolean equals(@Nullable IPeripheral other) {
        if (other instanceof GatePeripheral g && g.level == this.level && g.pos.equals(this.pos)) {
            return true;
        }

        return false;
    }

    @Nullable
    public Object getTarget() {
        return this.gateOrNull();
    }

    @Nullable
    private StargateBlockEntity gateOrNull() {
        return this.level.isLoaded(this.pos) && this.level.getBlockEntity(this.pos) instanceof StargateBlockEntity be ? be : null;
    }

    private StargateBlockEntity gate() throws LuaException {
        StargateBlockEntity be = this.gateOrNull();
        if (be == null) {
            throw new LuaException("The Stargate is gone");
        } else {
            return be;
        }
    }

    private static Object[] result(@Nullable String error) {
        return error == null ? new Object[]{true} : new Object[]{false, error};
    }

    @LuaFunction(
        mainThread = true
    )
    public final String getName() throws LuaException {
        return this.gate().name;
    }

    @LuaFunction(
        mainThread = true
    )
    public final List<Integer> getAddress() throws LuaException {
        List<Integer> out = new ArrayList<>();

        for (int g : this.gate().address) {
            out.add(g);
        }

        return out;
    }

    @LuaFunction(
        mainThread = true
    )
    public final String getGateType() throws LuaException {
        return this.gate().type().id();
    }

    @LuaFunction(
        mainThread = true
    )
    public final String getState() throws LuaException {
        return this.gate().state.name().toLowerCase(Locale.ROOT);
    }

    @LuaFunction(
        mainThread = true
    )
    public final boolean isOpen() throws LuaException {
        return this.gate().state == StargateBlockEntity.State.OPEN;
    }

    @LuaFunction(
        mainThread = true
    )
    public final int getChevronsLocked() throws LuaException {
        return this.gate().chevronsLocked();
    }

    @LuaFunction(
        mainThread = true
    )
    @Nullable
    public final String getConnectedGate() throws LuaException {
        StargateBlockEntity be = this.gate();
        return be.state != StargateBlockEntity.State.IDLE && !be.linkName.isEmpty() ? be.linkName : null;
    }

    @LuaFunction(
        mainThread = true
    )
    public final boolean isOutgoing() throws LuaException {
        return this.gate().outgoing;
    }

    @LuaFunction(
        mainThread = true
    )
    public final Map<String, Object> getStatus() throws LuaException {
        StargateBlockEntity be = this.gate();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", be.name);
        m.put("address", this.getAddress());
        m.put("type", be.type().id());
        m.put("state", be.state.name().toLowerCase(Locale.ROOT));
        String other = this.getConnectedGate();
        if (other != null) {
            m.put("connectedGate", other);
        }

        m.put("outgoing", be.outgoing);
        m.put("chevrons", be.chevronsLocked());
        m.put("hasIris", be.hasIris);
        if (be.hasIris) {
            m.put("irisType", be.type().shieldIris() ? "shield" : "iris");
        }

        m.put("irisClosed", be.irisShut());
        return m;
    }

    @LuaFunction(
        mainThread = true
    )
    public final List<Map<String, Object>> getGates() throws LuaException {
        StargateBlockEntity be = this.gate();
        List<Map<String, Object>> out = new ArrayList<>();

        for (GateNetwork.Entry e : GateNetwork.get(this.level.getServer()).all()) {
            if (!e.dim.equals(this.level.dimension()) || !e.pos.equals(this.pos)) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("name", e.name);
                List<Integer> a = new ArrayList<>();

                for (int g : e.address) {
                    a.add(g);
                }

                m.put("address", a);
                m.put("dimension", StargateBlockEntity.prettyDim(e.dim));
                if (e.dim.equals(this.level.dimension())) {
                    m.put("distance", (int)Math.round(Math.sqrt(e.pos.distSqr(be.getBlockPos()))));
                }

                out.add(m);
            }
        }

        out.sort(
            (x, y) -> Integer.compare(
                    x.get("distance") instanceof Integer i ? i : Integer.MAX_VALUE, y.get("distance") instanceof Integer j ? j : Integer.MAX_VALUE
                )
        );
        return out;
    }

    @LuaFunction(
        mainThread = true
    )
    public final Object[] dial(IArguments args) throws LuaException {
        StargateBlockEntity be = this.gate();
        Object target = args.get(0);
        String key;
        if (target instanceof Map<?, ?> table) {
            int[] a = new int[6];

            for (int i = 0; i < 6; i++) {
                if (!(table.get((double)(i + 1)) instanceof Number n)) {
                    throw new LuaException("An address needs 6 symbol numbers");
                }

                a[i] = n.intValue();
            }

            key = GateNetwork.keyOf(a);
        } else {
            if (!(target instanceof String s)) {
                throw new LuaException("Give dial() a gate name, an address string or a table of 6 numbers");
            }

            GateNetwork.Entry e = StargateBlockEntity.findGate(GateNetwork.get(this.level.getServer()), s);
            if (e == null) {
                return new Object[]{false, "No Stargate called " + s};
            }

            key = e.key;
        }

        return result(be.dial(key, null));
    }

    @LuaFunction(
        mainThread = true
    )
    public final boolean disconnect() throws LuaException {
        StargateBlockEntity be = this.gate();
        if (be.state == StargateBlockEntity.State.IDLE) {
            return false;
        } else {
            be.closeConnection();
            return true;
        }
    }

    @LuaFunction(
        mainThread = true
    )
    public final boolean hasIris() throws LuaException {
        return this.gate().hasIris;
    }

    @LuaFunction(
        mainThread = true
    )
    @Nullable
    public final String getIrisType() throws LuaException {
        StargateBlockEntity be = this.gate();
        return !be.hasIris ? null : (be.type().shieldIris() ? "shield" : "iris");
    }

    @LuaFunction(
        mainThread = true
    )
    public final boolean isIrisClosed() throws LuaException {
        return this.gate().irisShut();
    }

    @LuaFunction(
        mainThread = true
    )
    public final Object[] closeIris() throws LuaException {
        return result(this.gate().setIris(true));
    }

    @LuaFunction(
        mainThread = true
    )
    public final Object[] openIris() throws LuaException {
        return result(this.gate().setIris(false));
    }

    @LuaFunction(
        mainThread = true
    )
    public final Object[] toggleIris() throws LuaException {
        StargateBlockEntity be = this.gate();
        return result(be.setIris(!be.irisClosed));
    }
}
