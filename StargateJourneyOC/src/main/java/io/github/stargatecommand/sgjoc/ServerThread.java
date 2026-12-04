package io.github.stargatecommand.sgjoc;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaTask;
import dan200.computercraft.api.lua.MethodResult;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Runs a peripheral's server-thread work for an OpenComputers computer.
 *
 * OpenComputers calls peripheral methods on the computer's own thread. Stargate Journey
 * does anything that touches the gate (engaging a symbol, turning the ring, the iris)
 * as a main-thread task, the way CC: Tweaked wants it. Here that task is handed to the
 * server thread and the computer waits for it, usually less than a tick.
 */
final class ServerThread implements ILuaContext {
    private static final AtomicLong TASK_IDS = new AtomicLong();
    private static final long TIMEOUT_SECONDS = 10;

    private final Access access;

    ServerThread(Access access) {
        this.access = access;
    }

    /** Runs the task on the server thread and waits for its results. */
    static Object[] call(LuaTask task) throws LuaException {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) throw new LuaException("The server is not running");
        if (server.isSameThread()) return task.execute();
        CompletableFuture<Object[]> result = new CompletableFuture<>();
        server.execute(() -> {
            try {
                result.complete(task.execute());
            } catch (Throwable t) {
                result.completeExceptionally(t);
            }
        });
        try {
            return result.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof LuaException le) throw le;
            if (cause instanceof RuntimeException re) throw re;
            throw new LuaException(String.valueOf(cause));
        } catch (TimeoutException e) {
            throw new LuaException("The server did not answer in time");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LuaException("Interrupted");
        }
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
