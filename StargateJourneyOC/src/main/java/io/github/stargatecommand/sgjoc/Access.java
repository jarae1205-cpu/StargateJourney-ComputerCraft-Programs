package io.github.stargatecommand.sgjoc;

import dan200.computercraft.api.filesystem.Mount;
import dan200.computercraft.api.filesystem.WritableMount;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.WorkMonitor;
import li.cil.oc.api.machine.Context;

import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * One OpenComputers computer, as the CC: Tweaked computer a peripheral is attached to.
 * The peripheral's events become signals on that computer.
 */
final class Access implements IComputerAccess {
    private static final WorkMonitor MONITOR = new WorkMonitor() {
        @Override public boolean canWork() { return true; }
        @Override public boolean shouldWork() { return true; }
        @Override public void trackWork(long time, TimeUnit unit) {}
    };

    private final PeripheralEnvironment environment;
    private final Context context;

    Access(PeripheralEnvironment environment, Context context) {
        this.environment = environment;
        this.context = context;
    }

    /**
     * Stargate Journey puts this first in every event, as CC: Tweaked's peripheral name.
     * Here it is the component's address, so a program can tell its gate's events from
     * another gate's, the way it compares peripheral names on CC: Tweaked.
     */
    @Override
    public String getAttachmentName() {
        return environment.componentAddress();
    }

    @Override
    public void queueEvent(String event, Object... arguments) {
        context.signal(event, Values.toOC(arguments));
    }

    @Override
    public int getID() {
        return context.node().address().hashCode() & 0x7fffffff;
    }

    @Override
    public String mount(String desiredLocation, Mount mount, String driveName) {
        return null;
    }

    @Override
    public String mountWritable(String desiredLocation, WritableMount mount, String driveName) {
        return null;
    }

    @Override
    public void unmount(String location) {}

    @Override
    public Map<String, IPeripheral> getAvailablePeripherals() {
        return Map.of();
    }

    @Override
    public IPeripheral getAvailablePeripheral(String name) {
        return null;
    }

    @Override
    public WorkMonitor getMainThreadMonitor() {
        return MONITOR;
    }
}
