package net.stargatenox;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public final class GateGeometry {
    public static final float R_OUT = 3.5F;
    public static final float R_BAND = 3.05F;
    public static final float R_GLYPH = 2.72F;
    public static final float R_IN = 2.62F;
    public static final float HALF_DEPTH = 0.3F;
    public static final double CENTER_Y = 3.5;
    public static final int GLYPHS = 39;
    public static final double GLYPH_ANGLE = 0.16110731556870733;
    public static final int SPIN = 26;
    public static final int LOCK = 10;
    public static final int PER_CHEVRON = 36;
    public static final int CHEVRONS = 7;
    public static final int DIAL_TICKS = 252;
    public static final int LOCK_AT = 31;
    public static final int FLASH = 8;
    public static final int KAWOOSH_END = 36;
    public static final int OPENING_TICKS = 42;
    public static final int CLOSING_TICKS = 24;
    public static final int OPEN_MAX_TICKS = 6000;
    public static final float[] CHEVRON_DEG = new float[]{40.0F, 80.0F, 120.0F, 240.0F, 280.0F, 320.0F, 0.0F, 160.0F, 200.0F};
    private static final Map<Float, int[][]> CELL_CACHE = new ConcurrentHashMap<>();
    private static final Map<Float, int[][]> INNER_CACHE = new ConcurrentHashMap<>();
    public static final int IRIS_TICKS = 30;

    private GateGeometry() {
    }

    public static int[][] cells(float scale) {
        return CELL_CACHE.computeIfAbsent(scale, s -> {
            List<int[]> out = new ArrayList<>();
            double cy = 3.5 * (double)s.floatValue();
            double inner = (double)(2.62F * s) - 0.35;
            double outer = (double)(3.5F * s) + 1.0E-6;
            int n = (int)Math.ceil((double)(3.5F * s));

            for (int up = 0; up <= 2 * n; up++) {
                for (int side = -n; side <= n; side++) {
                    double d = Math.hypot((double)side, (double)up + 0.5 - cy);
                    if (d > inner && d <= outer) {
                        out.add(new int[]{side, up});
                    }
                }
            }

            return out.toArray(new int[0][]);
        });
    }

    public static int[][] innerCells(float scale) {
        return INNER_CACHE.computeIfAbsent(scale, s -> {
            List<int[]> out = new ArrayList<>();
            double cy = 3.5 * (double)s.floatValue();
            double inner = (double)(2.62F * s) - 0.35;
            int n = (int)Math.ceil((double)(3.5F * s));

            for (int up = 0; up <= 2 * n; up++) {
                for (int side = -n; side <= n; side++) {
                    if (Math.hypot((double)side, (double)up + 0.5 - cy) <= inner) {
                        out.add(new int[]{side, up});
                    }
                }
            }

            return out.toArray(new int[0][]);
        });
    }

    public static Direction right(Direction facing) {
        return facing.getCounterClockWise();
    }

    public static BlockPos cellPos(BlockPos base, Direction facing, int side, int up) {
        Direction r = right(facing);
        return base.offset(r.getStepX() * side, up, r.getStepZ() * side);
    }

    public static int lockedAt(double e) {
        if (e < 0.0) {
            return 0;
        } else {
            int k = (int)Math.floor(e / 36.0);
            double phase = e - (double)(k * 36);
            int locked = k + (phase >= 31.0 ? 1 : 0);
            return Math.max(0, Math.min(7, locked));
        }
    }

    public static double ringAngle(int[] seq, int startGlyph, double e) {
        double a = (double)startGlyph * 0.16110731556870733;
        if (seq != null && seq.length >= 7) {
            double twoPi = Math.PI * 2;

            for (int k = 0; k < 7; k++) {
                double target = (double)seq[k] * 0.16110731556870733;
                double d = ((target - a) % twoPi + twoPi) % twoPi;
                if (k % 2 == 1) {
                    d -= twoPi;
                }

                double start = (double)k * 36.0;
                if (e < start) {
                    return a;
                }

                if (e < start + 26.0) {
                    double t = (e - start) / 26.0;
                    t = t * t * (3.0 - 2.0 * t);
                    return a + d * t;
                }

                a += d;
            }

            return a;
        } else {
            return a;
        }
    }

    public static int nearestGlyph(double angle) {
        int g = (int)Math.round(angle / 0.16110731556870733) % 39;
        return g < 0 ? g + 39 : g;
    }
}
