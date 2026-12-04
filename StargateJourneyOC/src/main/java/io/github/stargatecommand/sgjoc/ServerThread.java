package io.github.stargatecommand.sgjoc;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaTask;
import dan200.computercraft.api.lua.MethodResult;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Runs a peripheral's server-thread work for an OpenComputers computer.
 *
 * OpenComputers calls peripheral methods on the computer's own thread. Stargate Journey
 * does anything that touches the gate (engaging a symbol, turning the ring, the iris)
 * as a main-thread task, the way CC: Tweaked wants it. The computer must not wait for
 * the server thread there: it holds its machine's lock while it runs, and the server
 * thread takes that lock to save the computer, so waiting can block both. Instead the
 * call stops with {@link Needed}, and {@link PeripheralEnvironment} has OpenComputers
 * call it again on the server thread (a synchronized call), where the task runs at once.
 */
final class ServerThread implements ILuaContext {
    private static final AtomicLong TASK_IDS = new AtomicLong();

    /** Thrown off the server thread when a call has server-thread work to do. */
    static final class Needed extends RuntimeException {
        static final Needed INSTANCE = new Needed();

        private Needed() {
            super("This call has to run on the server thread", null, false, false);
        }
    }

    private final Access access;

    ServerThread(Access access) {
        this.access = access;
    }

    /** True on the server thread, where main-thread tasks can run straight away. */
    static boolean onServerThread() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server != null && server.isSameThread();
    }

    /** Runs the task now if this is the server thread, otherwise throws {@link Needed}. */
    static Object[] call(LuaTask task) throws LuaException {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) throw new LuaException("The server is not running");
        if (!server.isSameThread()) throw Needed.INSTANCE;
        return task.execute();
    }

    @Override
    public MethodResult executeMainThreadTask(LuaTask task) throws LuaException {
        Object[] r = call(task);
        return r == null ? MethodResult.of() : MethodResult.of(r);
    }

    /** The CC: Tweaked way without waiting: a task_complete event follows with the results. */
    @Override
    public long issueMainThreadTask(LuaTask task) throws LuaException {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) throw new LuaException("The server is not running");
        long id = TASK_IDS.incrementAndGet();
        server.execute(() -> {
            Object[] event;
            try {
                Object[] r = task.execute();
                r = r == null ? new Object[0] : r;
                event = new Object[r.length + 2];
                event[0] = id;
                event[1] = true;
                System.arraycopy(r, 0, event, 2, r.length);
            } catch (LuaException e) {
                event = new Object[] { id, false, e.getMessage() };
            }
            access.queueEvent("task_complete", event);
        });
        return id;
    }
}
