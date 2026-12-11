package net.stargatenox;

import java.util.Locale;

/**
 * The kinds of Stargate this mod builds. They all share one size (7 x 7 blocks), one dialing
 * network and one block entity; they differ in how they look (see client.StargateRenderer).
 * NOX is the mossy gate; the other five are the gate row (picture: five gates side by side,
 * each with its DHD in front).
 */
public enum GateType {
    NOX(1.0F, "Nox"),
    MILKY_WAY(1.0F, "Milky Way"),
    MOVIE(1.0F, "Movie"),
    PEGASUS(1.0F, "Pegasus"),
    ORI(1.0F, "Ori"),
    UNIVERSE(1.0F, "Universe");

    /** The five gates of the gate row, left to right. */
    public static final GateType[] ROW = {MILKY_WAY, MOVIE, PEGASUS, ORI, UNIVERSE};

    public final float scale;
    private final String displayName;

    GateType(float scale, String displayName) {
        this.scale = scale;
        this.displayName = displayName;
    }

    public int[][] cells() {
        return GateGeometry.cells(this.scale);
    }

    public int[][] innerCells() {
        return GateGeometry.innerCells(this.scale);
    }

    public double centerY() {
        return 3.5 * (double)this.scale;
    }

    public int span() {
        return (int)Math.ceil((double)(7.0F * this.scale));
    }

    public boolean shieldIris() {
        return false;
    }

    /** True for gates whose whole ring turns while dialing (the Universe gate), not an inner track. */
    public boolean wholeGateTurns() {
        return this == UNIVERSE;
    }

    /** True for gates that do not turn at all while dialing: a light runs round the symbols instead (Pegasus). */
    public boolean lightRunsRound() {
        return this == PEGASUS;
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    /** The registry name of this gate's block and item. */
    public String blockId() {
        return this.id() + "_stargate";
    }

    public String displayName() {
        return this.displayName;
    }
}
