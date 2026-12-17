package net.stargatenox;

import java.util.Locale;

/**
 * The kinds of Stargate this mod builds. They all share one size (7 x 7 blocks), one dialing
 * network and one block entity; they differ in how they look (see client.StargateRenderer).
 * NOX is the mossy gate. The gate row (since 1.4.0) has all eight side by side, each with its
 * DHD in front, in the order the series met them.
 */
public enum GateType {
    NOX(1.0F, "Nox"),
    MILKY_WAY(1.0F, "Milky Way"),
    MOVIE(1.0F, "Movie"),
    PEGASUS(1.0F, "Pegasus"),
    ORI(1.0F, "Ori"),
    UNIVERSE(1.0F, "Universe"),
    /** The Tollan's own gate (SG-1, "Pretense"): a slim silver ring with no symbols, which does not turn. */
    TOLLAN(1.0F, "Tollan"),
    /** The gate from the animated series Stargate Infinity: a pale cartoon gate with ink outlines. */
    INFINITY(1.0F, "Infinity");

    /**
     * The gates of the gate row, left to right: the film, then SG-1 (its gate, the Nox's, the
     * Tollan's and the Ori's), Atlantis, Universe and Infinity.
     */
    public static final GateType[] ROW = {MOVIE, MILKY_WAY, NOX, TOLLAN, ORI, PEGASUS, UNIVERSE, INFINITY};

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

    /** True for gates with no symbols that do not turn: each chevron's light warms up while it is encoded (Tollan). */
    public boolean stillRing() {
        return this == TOLLAN;
    }

    /** How much wider than the others this gate's opening is: the Tollan ring is slim. */
    public float horizonScale() {
        return this == TOLLAN ? 1.1F : 1.0F;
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
