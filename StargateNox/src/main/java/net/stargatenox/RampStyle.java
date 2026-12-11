package net.stargatenox;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class RampStyle {
    public final String id;
    public final String name;
    public final String about;
    public final RampStyle.Shape shape;
    public final int height;
    public final int halfWidth;
    public final int back;
    public final int front;
    public final int pathHalfWidth;
    public final boolean gentle;
    public final boolean hollow;
    public final BlockState body;
    public final BlockState step;
    public final BlockState top;
    public final BlockState trim;
    public final BlockState pathTop;
    @Nullable
    public final BlockState stairs;
    @Nullable
    public final BlockState slab;
    @Nullable
    public final BlockState stripeStairs;
    @Nullable
    public final BlockState light;
    public final RampStyle.Gate gate;
    public final Set<RampStyle.Extra> extras;
    public final String icon;
    private static final List<RampStyle> ALL = new ArrayList<>();
    public static final RampStyle STONE = add(
        new RampStyle.Builder("stone", "Stone Gate Ramp", RampStyle.Shape.PYRAMID, 3)
            .about("Grey stone steps up to the gate, like a temple.")
            .body(Blocks.STONE_BRICKS)
            .top(Blocks.POLISHED_ANDESITE)
            .trim(Blocks.CHISELED_STONE_BRICKS)
            .stairs(Blocks.STONE_BRICK_STAIRS)
            .pathTop(Blocks.SMOOTH_STONE)
            .icon("stone_brick_stairs")
    );
    public static final RampStyle SANDSTONE = add(
        new RampStyle.Builder("sandstone", "Sandstone Gate Ramp", RampStyle.Shape.PYRAMID, 3)
            .about("A stepped sandstone pyramid, like on Abydos.")
            .body(Blocks.SANDSTONE)
            .step(Blocks.CUT_SANDSTONE)
            .top(Blocks.SMOOTH_SANDSTONE)
            .trim(Blocks.CHISELED_SANDSTONE)
            .stairs(Blocks.SANDSTONE_STAIRS)
            .pathTop(Blocks.CUT_SANDSTONE)
            .icon("sandstone_stairs")
    );
    public static final RampStyle SMOOTH_SANDSTONE = add(
        new RampStyle.Builder("smooth_sandstone", "Smooth Sandstone Gate Ramp", RampStyle.Shape.PYRAMID, 3)
            .about("Smooth sandstone steps with a red path.")
            .body(Blocks.SMOOTH_SANDSTONE)
            .trim(Blocks.CUT_SANDSTONE)
            .stairs(Blocks.SMOOTH_SANDSTONE_STAIRS)
            .pathTop(Blocks.CUT_RED_SANDSTONE)
            .icon("smooth_sandstone_stairs")
    );
    public static final RampStyle NETHER = add(
        new RampStyle.Builder("nether", "Nether Brick Gate Ramp", RampStyle.Shape.PYRAMID, 3)
            .about("Dark nether brick steps, with an Ori gate on top.")
            .body(Blocks.NETHER_BRICKS)
            .trim(Blocks.RED_NETHER_BRICKS)
            .stairs(Blocks.NETHER_BRICK_STAIRS)
            .pathTop(Blocks.RED_NETHER_BRICKS)
            .light(Blocks.SHROOMLIGHT)
            .extra(RampStyle.Extra.LIGHTS)
            .gate(RampStyle.Gate.ORI)
            .icon("nether_brick_stairs")
    );
    public static final RampStyle MAGMA = add(
        new RampStyle.Builder("magma", "Magma Gate Ramp", RampStyle.Shape.PYRAMID, 3)
            .about("Glowing magma steps. Walk up the stairs: magma is hot!")
            .body(Blocks.BLACKSTONE)
            .step(Blocks.MAGMA_BLOCK)
            .top(Blocks.POLISHED_BLACKSTONE_BRICKS)
            .trim(Blocks.POLISHED_BLACKSTONE)
            .stairs(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS)
            .pathTop(Blocks.POLISHED_BLACKSTONE)
            .icon("magma_block")
    );
    public static final RampStyle TEMPLE = add(
        new RampStyle.Builder("temple", "Temple Gate Platform", RampStyle.Shape.PYRAMID, 2)
            .about("A grey platform with stone spikes, like on Chulak.")
            .body(Blocks.POLISHED_ANDESITE)
            .trim(Blocks.STONE_BRICKS)
            .stairs(Blocks.POLISHED_ANDESITE_STAIRS)
            .pathTop(Blocks.SMOOTH_STONE)
            .extra(RampStyle.Extra.DRIPSTONE_SPIKES)
            .icon("polished_andesite_stairs")
    );
    public static final RampStyle ROUND = add(
        new RampStyle.Builder("round", "Round Gate Platform", RampStyle.Shape.ROUND, 2)
            .about("A round stone platform with steps all the way round.")
            .body(Blocks.STONE_BRICKS)
            .top(Blocks.SMOOTH_STONE)
            .trim(Blocks.STONE_BRICKS)
            .stairs(Blocks.STONE_BRICK_STAIRS)
            .icon("chiseled_stone_bricks")
    );
    public static final RampStyle STEPS = add(
        new RampStyle.Builder("steps", "Small Gate Step", RampStyle.Shape.RAMP, 1)
            .about("A small metal-grey step to stand the gate on.")
            .size(3, -1, 1, 3)
            .body(Blocks.SMOOTH_STONE)
            .trim(Blocks.POLISHED_ANDESITE)
            .slab(Blocks.SMOOTH_STONE_SLAB)
            .gentle(true)
            .icon("smooth_stone_slab")
    );
    public static final RampStyle SGC = add(
        new RampStyle.Builder("sgc", "SGC Gate Ramp", RampStyle.Shape.RAMP, 3)
            .about("The metal ramp from the SGC gate room, with railings.")
            .gentle(true)
            .hollow(true)
            .body(Blocks.POLISHED_DEEPSLATE)
            .top(Blocks.DEEPSLATE_TILES)
            .trim(Blocks.POLISHED_DEEPSLATE)
            .pathTop(Blocks.DEEPSLATE_TILES)
            .slab(Blocks.DEEPSLATE_TILE_SLAB)
            .extra(RampStyle.Extra.RAILINGS)
            .extra(RampStyle.Extra.HAZARD_STRIPES)
            .icon("deepslate_tile_slab")
    );
    public static final RampStyle DESTINY = add(
        new RampStyle.Builder("destiny", "Destiny Gate Ramp", RampStyle.Shape.RAMP, 2)
            .about("A black ramp with white stripes and spikes, like on Destiny.")
            .body(Blocks.BLACK_CONCRETE)
            .trim(Blocks.WHITE_CONCRETE)
            .stairs(Blocks.POLISHED_BLACKSTONE_STAIRS)
            .stripeStairs(Blocks.QUARTZ_STAIRS)
            .light(Blocks.SEA_LANTERN)
            .extra(RampStyle.Extra.LIGHTS)
            .extra(RampStyle.Extra.ROD_SPIKES)
            .gate(RampStyle.Gate.UNIVERSE)
            .icon("polished_blackstone_stairs")
    );
    public static final RampStyle MOSSY = add(
        new RampStyle.Builder("mossy", "Mossy Gate Ramp", RampStyle.Shape.RAMP, 2)
            .about("An old mossy ramp, like the Nox gate in the forest.")
            .body(Blocks.MOSSY_STONE_BRICKS)
            .trim(Blocks.MOSSY_COBBLESTONE)
            .stairs(Blocks.MOSSY_STONE_BRICK_STAIRS)
            .extra(RampStyle.Extra.OVERGROWN)
            .gate(RampStyle.Gate.NOX)
            .icon("mossy_stone_brick_stairs")
    );
    public static final RampStyle ATLANTIS = add(
        new RampStyle.Builder("atlantis", "Atlantis Gate Ramp", RampStyle.Shape.RAMP, 2)
            .about("Sea-green steps with lights, with an Atlantis gate on top.")
            .body(Blocks.PRISMARINE_BRICKS)
            .top(Blocks.DARK_PRISMARINE)
            .trim(Blocks.PRISMARINE_BRICKS)
            .stairs(Blocks.PRISMARINE_BRICK_STAIRS)
            .light(Blocks.SEA_LANTERN)
            .extra(RampStyle.Extra.LIGHTS)
            .gate(RampStyle.Gate.ATLANTIS)
            .icon("prismarine_brick_stairs")
    );

    private RampStyle(RampStyle.Builder b) {
        this.id = b.id;
        this.name = b.name;
        this.about = b.about;
        this.shape = b.shape;
        this.height = b.height;
        this.halfWidth = b.halfWidth;
        this.back = b.back;
        this.front = b.front;
        this.pathHalfWidth = b.pathHalfWidth;
        this.gentle = b.gentle;
        this.hollow = b.hollow;
        this.body = b.body.defaultBlockState();
        this.step = (b.step != null ? b.step : b.body).defaultBlockState();
        this.top = (b.top != null ? b.top : b.body).defaultBlockState();
        this.trim = (b.trim != null ? b.trim : b.body).defaultBlockState();
        this.pathTop = (b.pathTop != null ? b.pathTop : this.top.getBlock()).defaultBlockState();
        this.stairs = b.stairs == null ? null : b.stairs.defaultBlockState();
        this.slab = b.slab == null ? null : b.slab.defaultBlockState();
        this.stripeStairs = b.stripeStairs == null ? null : b.stripeStairs.defaultBlockState();
        this.light = b.light == null ? null : b.light.defaultBlockState();
        this.gate = b.gate;
        this.extras = Collections.unmodifiableSet(b.extras);
        this.icon = b.icon;
    }

    public int frontExtent() {
        return switch (this.shape) {
            case PYRAMID -> this.front + this.height;
            case RAMP -> this.front + (this.gentle ? 2 * this.height : this.height);
            case ROUND -> this.roundRadius() + this.height;
        };
    }

    public int sideExtent() {
        return switch (this.shape) {
            case PYRAMID -> this.halfWidth + this.height - 1;
            case RAMP -> this.halfWidth + (this.extras.contains(RampStyle.Extra.OVERGROWN) ? 1 : 0);
            case ROUND -> this.roundRadius() + this.height;
        };
    }

    public int backExtent() {
        return switch (this.shape) {
            case PYRAMID -> this.back - this.height + 1;
            case RAMP -> this.back;
            case ROUND -> -(this.roundRadius() + this.height);
        };
    }

    public int roundRadius() {
        return this.halfWidth + 1;
    }

    public boolean has(RampStyle.Extra e) {
        return this.extras.contains(e);
    }

    public static List<RampStyle> all() {
        return Collections.unmodifiableList(ALL);
    }

    private static RampStyle add(RampStyle.Builder b) {
        RampStyle s = new RampStyle(b);
        ALL.add(s);
        return s;
    }

    private static final class Builder {
        final String id;
        final String name;
        final RampStyle.Shape shape;
        final int height;
        String about = "";
        int halfWidth = 6;
        int back = -2;
        int front = 2;
        int pathHalfWidth = 2;
        boolean gentle;
        boolean hollow;
        Block body = Blocks.STONE_BRICKS;
        Block step;
        Block top;
        Block trim;
        Block pathTop;
        Block stairs;
        Block slab;
        Block stripeStairs;
        Block light;
        RampStyle.Gate gate = RampStyle.Gate.MILKY_WAY;
        final EnumSet<RampStyle.Extra> extras = EnumSet.noneOf(RampStyle.Extra.class);
        String icon = "stone_bricks";

        Builder(String id, String name, RampStyle.Shape shape, int height) {
            this.id = id;
            this.name = name;
            this.shape = shape;
            this.height = height;
        }

        RampStyle.Builder about(String s) {
            this.about = s;
            return this;
        }

        RampStyle.Builder size(int halfWidth, int back, int front, int pathHalfWidth) {
            this.halfWidth = halfWidth;
            this.back = back;
            this.front = front;
            this.pathHalfWidth = pathHalfWidth;
            return this;
        }

        RampStyle.Builder gentle(boolean g) {
            this.gentle = g;
            return this;
        }

        RampStyle.Builder hollow(boolean h) {
            this.hollow = h;
            return this;
        }

        RampStyle.Builder body(Block b) {
            this.body = b;
            return this;
        }

        RampStyle.Builder step(Block b) {
            this.step = b;
            return this;
        }

        RampStyle.Builder top(Block b) {
            this.top = b;
            return this;
        }

        RampStyle.Builder trim(Block b) {
            this.trim = b;
            return this;
        }

        RampStyle.Builder pathTop(Block b) {
            this.pathTop = b;
            return this;
        }

        RampStyle.Builder stairs(Block b) {
            this.stairs = b;
            return this;
        }

        RampStyle.Builder slab(Block b) {
            this.slab = b;
            return this;
        }

        RampStyle.Builder stripeStairs(Block b) {
            this.stripeStairs = b;
            return this;
        }

        RampStyle.Builder light(Block b) {
            this.light = b;
            return this;
        }

        RampStyle.Builder gate(RampStyle.Gate g) {
            this.gate = g;
            return this;
        }

        RampStyle.Builder extra(RampStyle.Extra e) {
            this.extras.add(e);
            return this;
        }

        RampStyle.Builder icon(String i) {
            this.icon = i;
            return this;
        }
    }

    public static enum Extra {
        DRIPSTONE_SPIKES,
        ROD_SPIKES,
        LIGHTS,
        OVERGROWN,
        RAILINGS,
        HAZARD_STRIPES;
    }

    public static enum Gate {
        MILKY_WAY("milkyway"),
        NOX("nox"),
        ATLANTIS("atlantis"),
        ORI("ori"),
        UNIVERSE("universe");

        public final String key;

        private Gate(String key) {
            this.key = key;
        }
    }

    public static enum Shape {
        PYRAMID,
        RAMP,
        ROUND;
    }
}
