package io.github.stargatecommand.sgjoc;

import dan200.computercraft.api.lua.IArguments;
import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.lua.ObjectArguments;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IDynamicPeripheral;
import dan200.computercraft.api.peripheral.IPeripheral;
import li.cil.oc.api.Network;
import li.cil.oc.api.driver.NamedBlock;
import li.cil.oc.api.machine.Arguments;
import li.cil.oc.api.machine.Context;
import li.cil.oc.api.machine.LimitReachedException;
import li.cil.oc.api.network.Component;
import li.cil.oc.api.network.ManagedPeripheral;
import li.cil.oc.api.network.Node;
import li.cil.oc.api.network.Visibility;
import li.cil.oc.api.prefab.AbstractManagedEnvironment;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A Stargate Journey block's CC: Tweaked peripheral, as an OpenComputers component.
 *
 * The component has the peripheral's type as its name (basic_interface, crystal_interface,
 * advanced_crystal_interface, transceiver, ...) and all of its methods: the ones the
 * peripheral lists itself, and the ones it marks with @LuaFunction.
 */
final class PeripheralEnvironment extends AbstractManagedEnvironment implements ManagedPeripheral, NamedBlock {
    private final BlockEntity blockEntity;
    private final Direction side;
    private final String type;
    private volatile IPeripheral peripheral;
    private volatile Map<String, Call> calls;
    private final Map<String, Access> accesses = new ConcurrentHashMap<>();
    private int ticks;

    PeripheralEnvironment(BlockEntity blockEntity, Direction side, IPeripheral peripheral) {
        this.blockEntity = blockEntity;
        this.side = side;
        this.peripheral = peripheral;
        this.type = peripheral.getType();
        // like OpenComputers' own drivers inside an Adapter: the Adapter's component carries
        // the name and the methods, this node only joins its network
        setNode(Network.newNode(this, Visibility.Network).create());
    }

    // ------------------------------------------------------------------ naming

    @Override
    public String preferredName() {
        return type;
    }

    @Override
    public int priority() {
        return 10;
    }

    /** The address programs see for this block: the Adapter's component next to this node. */
    String componentAddress() {
        Node own = node();
        if (own == null) return null;
        for (Node n : own.neighbors()) {
            if (n instanceof Component && n.host() != this) return n.address();
        }
        return own.address();
    }

    // ------------------------------------------------------------------ methods

    /** How one method is called: by its index in the peripheral's list, or a Java method. */
    private record Call(int index, Method method, boolean mainThread) {}

    private Map<String, Call> callsFor(IPeripheral p) {
        Map<String, Call> c = calls;
        if (c != null) return c;
        c = new LinkedHashMap<>();
        for (Method m : p.getClass().getMethods()) {
            LuaFunction f = m.getAnnotation(LuaFunction.class);
            if (f == null || Modifier.isStatic(m.getModifiers())) continue;
            String[] names = f.value().length > 0 ? f.value() : new String[] { m.getName() };
            for (String name : names) c.put(name, new Call(-1, m, f.mainThread()));
        }
        if (p instanceof IDynamicPeripheral d) {
            String[] names = d.getMethodNames();
            for (int i = 0; i < names.length; i++) c.put(names[i], new Call(i, null, false));
        }
        calls = c;
        return c;
    }

    @Override
    public String[] methods() {
        return callsFor(peripheral).keySet().toArray(new String[0]);
    }

    @Override
    public Object[] invoke(String method, Context context, Arguments args) throws Exception {
        IPeripheral p = peripheral;
        Call call = callsFor(p).get(method);
        if (call == null) throw new NoSuchMethodException(method);
        Access access = accessFor(context);
        ServerThread lua = new ServerThread(access);
        Object[] in = Values.fromOC(args.toArray());
        MethodResult result;
        try {
            if (call.mainThread && !ServerThread.onServerThread()) throw ServerThread.Needed.INSTANCE;
            if (call.method == null) {
                result = ((IDynamicPeripheral) p).callMethod(access, lua, call.index, new ObjectArguments(in));
            } else {
                result = callJava(p, call.method, access, lua, in);
            }
        } catch (ServerThread.Needed e) {
            // Server-thread work, and this is the computer's thread: OpenComputers takes this
            // as "call again on the server thread", and does, within a tick. The method had
            // only read its arguments so far (Stargate Journey asks for the server thread first).
            throw new LimitReachedException();
        } catch (LuaException e) {
            // an error in Lua, as on CC: Tweaked
            throw new IllegalArgumentException(e.getMessage() == null ? method + " failed" : e.getMessage());
        }
        if (result == null) return new Object[0];
        if (result.getCallback() != null) {
            throw new IllegalArgumentException(method + " waits for an event, which this bridge cannot do on OpenComputers");
        }
        return Values.toOC(result.getResult());
    }

    private static MethodResult callJava(IPeripheral p, Method m, IComputerAccess access, ILuaContext lua, Object[] in)
            throws LuaException {
        Class<?>[] types = m.getParameterTypes();
        Object[] params = new Object[types.length];
        int arg = 0;
        for (int i = 0; i < types.length; i++) {
            Class<?> t = types[i];
            if (t == ILuaContext.class) params[i] = lua;
            else if (t == IComputerAccess.class) params[i] = access;
            else if (t == IArguments.class) params[i] = new ObjectArguments(in);
            else {
                params[i] = coerce(arg < in.length ? in[arg] : null, t, arg + 1);
                arg++;
            }
        }
        Object r;
        try {
            r = m.invoke(p, params);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof LuaException le) throw le;
            if (cause instanceof RuntimeException re) throw re;
            throw new LuaException(String.valueOf(cause));
        } catch (IllegalAccessException e) {
            throw new LuaException("Cannot call " + m.getName());
        }
        if (m.getReturnType() == void.class) return MethodResult.of();
        if (r instanceof MethodResult mr) return mr;
        if (r instanceof Object[] a) return MethodResult.of(a);
        return MethodResult.of(new Object[] { r });
    }

    private static Object coerce(Object v, Class<?> t, int n) throws LuaException {
        if (t == Optional.class) return Optional.ofNullable(v);
        if (t == Object.class) return v;
        if (v == null) {
            if (!t.isPrimitive()) return null;
            throw new LuaException("bad argument #" + n + " (value expected)");
        }
        if (t == int.class || t == Integer.class) return number(v, n).intValue();
        if (t == long.class || t == Long.class) return number(v, n).longValue();
        if (t == double.class || t == Double.class) return number(v, n).doubleValue();
        if (t == float.class || t == Float.class) return number(v, n).floatValue();
        if (t == boolean.class || t == Boolean.class) {
            if (v instanceof Boolean b) return b;
            throw new LuaException("bad argument #" + n + " (boolean expected)");
        }
        if (t == String.class) {
            if (v instanceof String || v instanceof Number) return v.toString();
            throw new LuaException("bad argument #" + n + " (string expected)");
        }
        if (t.isInstance(v)) return v;
        throw new LuaException("bad argument #" + n + " (" + t.getSimpleName() + " expected)");
    }

    private static Number number(Object v, int n) throws LuaException {
        if (v instanceof Number num) return num;
        throw new LuaException("bad argument #" + n + " (number expected)");
    }

    // ------------------------------------------------------------------ computers

    private Access accessFor(Context context) {
        String address = context.node().address();
        Access a = accesses.get(address);
        if (a != null) return a;
        Access created = new Access(this, context);
        a = accesses.putIfAbsent(address, created);
        if (a != null) return a;
        // normally attached in onConnect; CC: Tweaked peripherals take attach from any thread
        peripheral.attach(created);
        return created;
    }

    @Override
    public void onConnect(Node node) {
        super.onConnect(node);
        if (node.host() instanceof Context context && !accesses.containsKey(node.address())) {
            Access a = new Access(this, context);
            if (accesses.putIfAbsent(node.address(), a) == null) peripheral.attach(a);
        }
    }

    @Override
    public void onDisconnect(Node node) {
        super.onDisconnect(node);
        if (node == node()) {
            for (Access a : accesses.values()) peripheral.detach(a);
            accesses.clear();
        } else if (node.host() instanceof Context) {
            Access a = accesses.remove(node.address());
            if (a != null) peripheral.detach(a);
        }
    }

    // ------------------------------------------------------------------ updates

    @Override
    public boolean canUpdate() {
        return true;
    }

    /**
     * Stargate Journey makes a new peripheral when an interface is reset (a different gate
     * in front of it, for one); once a second the computers are moved over to the new one.
     */
    @Override
    public void update() {
        if (++ticks < 20) return;
        ticks = 0;
        IPeripheral now = InterfaceDriver.peripheralOf(blockEntity, side);
        IPeripheral old = peripheral;
        if (now == null || now == old) return;
        for (Access a : accesses.values()) {
            old.detach(a);
            now.attach(a);
        }
        peripheral = now;
        calls = null;
    }
}
