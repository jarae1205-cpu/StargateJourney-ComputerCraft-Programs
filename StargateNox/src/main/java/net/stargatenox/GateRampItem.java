package net.stargatenox;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraft.world.level.block.state.properties.Property;
import net.stargatenox.compat.jsg.JsgCompat;
import net.stargatenox.compat.jsg.JsgNox;
import org.jetbrains.annotations.Nullable;

public class GateRampItem extends Item {
    private final RampStyle style;

    public GateRampItem(Properties props, RampStyle style) {
        super(props);
        this.style = style;
    }

    public RampStyle style() {
        return this.style;
    }

    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(this.style.about).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Right-click the ground to build it in front of you,").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("with a Stargate on top (" + gateName(defaultGate(this.style)) + " in creative).").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Hold a Stargate base in your other hand to use that gate.").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Sneak to build only the ramp.").withStyle(ChatFormatting.GRAY));
        int w = 2 * this.style.sideExtent() + 1;
        int d = this.style.frontExtent() - this.style.backExtent() + 1;
        tooltip.add(Component.literal("Clears the space it needs (about " + w + " x " + (d + 4) + " blocks).").withStyle(ChatFormatting.DARK_GRAY));
    }

    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (level instanceof ServerLevel sl) {
            BlockPos origin = ctx.getClickedPos().relative(ctx.getClickedFace());
            if (ctx.getClickedFace() != Direction.UP) {
                origin = ctx.getClickedPos().above();
            }

            Player player = ctx.getPlayer();
            boolean creative = player != null && player.getAbilities().instabuild;
            boolean sneaking = player != null && player.isSecondaryUseActive();
            ItemStack offhand = player != null ? player.getOffhandItem() : ItemStack.EMPTY;
            GateRampItem.GateChoice choice = sneaking ? GateRampItem.GateChoice.NONE : choose(offhand, creative, this.style);
            BlockPos gate = build(sl, origin, ctx.getHorizontalDirection(), this.style, choice, creative);
            level.playSound(null, origin, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.5F, 0.8F);
            if (player != null) {
                String msg;
                if (gate != null) {
                    msg = "Built the " + this.style.name + " with a " + gateName(choice) + " on top.";
                } else if (choice.any()) {
                    msg = "Built the " + this.style.name + ", but something was in the way of the Stargate.";
                } else if (sneaking) {
                    msg = "Built the " + this.style.name + " without a gate.";
                } else {
                    msg = "Built the " + this.style.name + ". Hold a Stargate base in your other hand to get a gate on top.";
                }

                player.displayClientMessage(Component.literal(msg), false);
                if (!creative) {
                    if (gate != null && choice.fromOffhand()) {
                        offhand.shrink(1);
                    }

                    ctx.getItemInHand().shrink(1);
                }
            }

            return InteractionResult.CONSUME;
        } else {
            return InteractionResult.SUCCESS;
        }
    }

    public static GateRampItem.GateChoice choose(ItemStack offhand, boolean creative, RampStyle style) {
        if (!offhand.isEmpty() && offhand.getItem() instanceof BlockItem bi) {
            Block b = bi.getBlock();
            if (JsgCompat.LOADED && JsgNox.isGateBase(b)) {
                return new GateRampItem.GateChoice(b, null, true);
            }

            if (b instanceof StargateBlock sb) {
                return new GateRampItem.GateChoice(null, sb.type, true);
            }
        }

        return creative ? defaultGate(style) : GateRampItem.GateChoice.NONE;
    }

    public static GateRampItem.GateChoice defaultGate(RampStyle style) {
        if (JsgCompat.LOADED) {
            Block base = JsgNox.gateBase(style.gate.key);
            if (base != null) {
                return new GateRampItem.GateChoice(base, null, false);
            }
        }

        return new GateRampItem.GateChoice(null, GateType.NOX, false);
    }

    private static String gateName(GateRampItem.GateChoice c) {
        if (c.jsgBase() != null) {
            String n = new ItemStack(c.jsgBase()).getHoverName().getString();
            return n.endsWith(" Base") ? n.substring(0, n.length() - 5) : n;
        } else {
            return c.standalone() != null ? c.standalone().displayName() + " Stargate" : "no gate";
        }
    }

    @Nullable
    public static BlockPos build(ServerLevel level, BlockPos origin, Direction ahead, RampStyle st, GateRampItem.GateChoice gate, boolean creative) {
        Direction facing = ahead.getOpposite();
        Direction side = ahead.getClockWise();
        int dhdF = st.frontExtent() + 2;
        BlockPos ground = origin.relative(ahead, dhdF + 3);
        NoxDaisItem.Frame fr = new NoxDaisItem.Frame(ground, side, facing);
        GateRampItem.Builder b = new GateRampItem.Builder(level, fr, st, ahead, facing, side, RandomSource.create(origin.asLong() ^ (long)st.id.hashCode()));
        switch (st.shape) {
            case PYRAMID:
                b.pyramid();
                break;
            case RAMP:
                b.ramp();
                break;
            case ROUND:
                b.round();
        }

        b.forecourt(dhdF);
        b.clearGateSpace();
        b.extras(dhdF);
        int H = st.height;
        BlockPos base = fr.at(0, 0, H);
        BlockPos dhd = st.shape == RampStyle.Shape.ROUND ? fr.at(0, st.roundRadius() - 2, H) : fr.at(st.pathHalfWidth + 3, dhdF, 0);
        if (gate.jsgBase() != null) {
            Block dhdBlock = creative ? JsgNox.dhdFor(gate.jsgBase()) : null;
            if (dhdBlock != null) {
                JsgNox.placeDhd(level, dhd, facing, true, dhdBlock);
            }

            return JsgNox.buildGate(level, base, facing, gate.jsgBase());
        } else {
            GateType type = gate.standalone();
            if (type != null) {
                if (creative && level.getBlockState(dhd).canBeReplaced()) {
                    level.setBlock(dhd, (BlockState)ModRegistry.dhdFor(type).defaultBlockState().setValue(DhdBlock.FACING, facing), 3);
                }

                if (NoxDaisItem.roomFor(level, base, facing, type)) {
                    StargateBlock.placeGate(level, base, facing, null, type);
                    return base;
                }
            }

            return null;
        }
    }

    private static final class Builder {
        final ServerLevel level;
        final NoxDaisItem.Frame fr;
        final RampStyle st;
        final Direction ahead;
        final Direction facing;
        final Direction side;
        final RandomSource rnd;
        final int H;
        final int W;
        final int B;
        final int F;
        final int P;
        final int clearTop;

        Builder(ServerLevel level, NoxDaisItem.Frame fr, RampStyle st, Direction ahead, Direction facing, Direction side, RandomSource rnd) {
            this.level = level;
            this.fr = fr;
            this.st = st;
            this.ahead = ahead;
            this.facing = facing;
            this.side = side;
            this.rnd = rnd;
            this.H = st.height;
            this.W = st.halfWidth;
            this.B = st.back;
            this.F = st.front;
            this.P = st.pathHalfWidth;
            this.clearTop = this.H + 14;
        }

        void put(int s, int f, int y, BlockState state) {
            NoxDaisItem.put(this.level, this.fr.at(s, f, y), state);
        }

        void column(int s, int f, boolean foundation) {
            NoxDaisItem.clearAbove(this.level, this.fr.at(s, f, 0), this.clearTop);
            if (foundation) {
                this.fill(this.fr.at(s, f, -1));
            }
        }

        void fill(BlockPos from) {
            for (int d = 0; d < 16; d++) {
                BlockPos p = from.below(d);
                if (this.level.isOutsideBuildHeight(p) || !this.level.getBlockState(p).canBeReplaced()) {
                    break;
                }

                this.level.setBlock(p, this.st.body, 2);
            }
        }

        BlockState stairs(Direction dir, boolean stripe) {
            BlockState s = stripe && this.st.stripeStairs != null ? this.st.stripeStairs : (this.st.stairs != null ? this.st.stairs : this.st.body);
            return s.hasProperty(StairBlock.FACING) ? (BlockState)s.setValue(StairBlock.FACING, dir) : s;
        }

        BlockState top(int s, int f) {
            if (Math.abs(s) <= this.P && f >= 1) {
                return this.st.pathTop;
            } else {
                return Math.abs(s) != this.W && f != this.B && f != this.F ? this.st.top : this.st.trim;
            }
        }

        void pyramid() {
            for (int s = -(this.W + this.H - 1); s <= this.W + this.H - 1; s++) {
                for (int f = this.B - this.H + 1; f <= this.F + this.H; f++) {
                    if (Math.abs(s) <= this.P && f > this.F) {
                        int k = f - this.F;
                        this.column(s, f, true);

                        for (int y = 0; y < this.H - k; y++) {
                            this.put(s, f, y, this.st.body);
                        }

                        this.put(s, f, this.H - k, this.stairs(this.ahead, Math.abs(s) == this.P));
                    } else {
                        int k = Math.max(0, Math.max(Math.abs(s) - this.W, Math.max(f - this.F, this.B - f)));
                        if (k < this.H) {
                            int t = this.H - k;
                            this.column(s, f, true);

                            for (int y = 0; y < t - 1; y++) {
                                this.put(s, f, y, this.st.body);
                            }

                            this.put(s, f, t - 1, k > 0 ? this.st.step : this.top(s, f));
                        }
                    }
                }
            }
        }

        int rampLength() {
            return this.st.gentle ? 2 * this.H : this.H;
        }

        int rampHalf(int i) {
            return this.st.gentle ? 2 * this.H - i : 2 * (this.H - i + 1);
        }

        void ramp() {
            for (int s = -this.W; s <= this.W; s++) {
                for (int f = this.B; f <= this.F; f++) {
                    this.column(s, f, true);

                    for (int y = 0; y < this.H - 1; y++) {
                        this.put(s, f, y, this.st.body);
                    }

                    this.put(s, f, this.H - 1, this.top(s, f));
                }
            }

            int L = this.rampLength();

            for (int i = 1; i <= L; i++) {
                int f = this.F + i;

                for (int s = -this.P; s <= this.P; s++) {
                    this.column(s, f, !this.st.hollow);
                    if (!this.st.gentle) {
                        int y0 = this.H - i;

                        for (int y = 0; y < y0; y++) {
                            this.put(s, f, y, this.st.body);
                        }

                        this.put(s, f, y0, this.stairs(this.ahead, Math.abs(s) == this.P));
                    } else {
                        int half = this.rampHalf(i);
                        if (half > 0) {
                            int full = half / 2;

                            for (int y = this.st.hollow ? Math.max(0, full - 1) : 0; y < full; y++) {
                                this.put(s, f, y, y == full - 1 ? this.st.pathTop : this.st.body);
                            }

                            if (half % 2 == 1 && this.st.slab != null) {
                                this.put(s, f, full, this.st.slab);
                            }
                        }
                    }
                }
            }
        }

        void round() {
            int R = this.st.roundRadius();

            for (int s = -(R + this.H); s <= R + this.H; s++) {
                for (int f = -(R + this.H); f <= R + this.H; f++) {
                    double d = Math.hypot((double)s, (double)f);
                    int k = d <= (double)R + 0.5 ? 0 : (int)Math.ceil(d - (double)R - 0.5);
                    if (k <= this.H) {
                        this.column(s, f, true);
                        if (k == 0) {
                            for (int y = 0; y < this.H - 1; y++) {
                                this.put(s, f, y, this.st.body);
                            }

                            this.put(s, f, this.H - 1, d > (double)R - 0.5 ? this.st.trim : this.st.top);
                        } else {
                            for (int y = 0; y < this.H - k; y++) {
                                this.put(s, f, y, this.st.body);
                            }

                            this.put(s, f, this.H - k, this.stairs(this.towardCentre(s, f), false));
                        }
                    }
                }
            }
        }

        Direction towardCentre(int s, int f) {
            if (Math.abs(s) > Math.abs(f)) {
                return s > 0 ? this.side.getOpposite() : this.side;
            } else {
                return f > 0 ? this.ahead : this.facing;
            }
        }

        void forecourt(int dhdF) {
            int fe = this.st.frontExtent();

            for (int s = -(this.P + 5); s <= this.P + 5; s++) {
                for (int f = fe + 1; f <= dhdF + 2; f++) {
                    NoxDaisItem.clearAbove(this.level, this.fr.at(s, f, 0), 5);
                    this.fill(this.fr.at(s, f, -1));
                }
            }
        }

        void clearGateSpace() {
            for (int s = -6; s <= 6; s++) {
                for (int f = -1; f <= 1; f++) {
                    NoxDaisItem.clearAbove(this.level, this.fr.at(s, f, this.H), 13);
                }
            }
        }

        void extras(int dhdF) {
            if (this.st.has(RampStyle.Extra.LIGHTS) && this.st.light != null) {
                this.lights();
            }

            if (this.st.has(RampStyle.Extra.DRIPSTONE_SPIKES)) {
                this.spikes(true);
            }

            if (this.st.has(RampStyle.Extra.ROD_SPIKES)) {
                this.spikes(false);
            }

            if (this.st.has(RampStyle.Extra.RAILINGS)) {
                this.railings();
            }

            if (this.st.has(RampStyle.Extra.HAZARD_STRIPES)) {
                this.stripes();
            }

            if (this.st.has(RampStyle.Extra.OVERGROWN)) {
                this.overgrow();
            }
        }

        void lights() {
            for (int s = -this.W; s <= this.W; s++) {
                for (int f = this.B; f <= this.F; f++) {
                    boolean edge = Math.abs(s) == this.W || f == this.B || f == this.F;
                    if (edge && (Math.abs(s) > this.P || f != this.F)) {
                        boolean corner = Math.abs(s) == this.W && (f == this.B || f == this.F);
                        if (corner || f == this.B && s % 3 == 0 || Math.abs(s) == this.W && f != 0 && (f - this.B) % 3 == 0) {
                            this.put(s, f, this.H - 1, this.st.light);
                        }
                    }
                }
            }
        }

        void spikes(boolean dripstone) {
            for (int s = -this.W; s <= this.W; s += 2) {
                this.spike(s, this.B, this.H, dripstone, Math.abs(s) == this.W);
            }

            this.spike(-this.W, this.F, this.H, dripstone, true);
            this.spike(this.W, this.F, this.H, dripstone, true);
            if (this.st.shape == RampStyle.Shape.PYRAMID && this.H > 1) {
                int e = this.W + this.H - 1;
                this.spike(-e, this.B - this.H + 1, 1, dripstone, true);
                this.spike(e, this.B - this.H + 1, 1, dripstone, true);
                this.spike(-e, this.F + this.H - 1, 1, dripstone, true);
                this.spike(e, this.F + this.H - 1, 1, dripstone, true);
            }
        }

        void spike(int s, int f, int y, boolean dripstone, boolean tall) {
            if (this.level.getBlockState(this.fr.at(s, f, y)).isAir()) {
                if (dripstone) {
                    BlockState d = (BlockState)Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.UP);
                    if (tall) {
                        this.put(s, f, y, (BlockState)d.setValue(PointedDripstoneBlock.THICKNESS, DripstoneThickness.BASE));
                        this.put(s, f, y + 1, (BlockState)d.setValue(PointedDripstoneBlock.THICKNESS, DripstoneThickness.FRUSTUM));
                        this.put(s, f, y + 2, (BlockState)d.setValue(PointedDripstoneBlock.THICKNESS, DripstoneThickness.TIP));
                    } else {
                        this.put(s, f, y, (BlockState)d.setValue(PointedDripstoneBlock.THICKNESS, DripstoneThickness.FRUSTUM));
                        this.put(s, f, y + 1, (BlockState)d.setValue(PointedDripstoneBlock.THICKNESS, DripstoneThickness.TIP));
                    }
                } else {
                    BlockState rod = (BlockState)Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP);
                    this.put(s, f, y, rod);
                    if (tall) {
                        this.put(s, f, y + 1, rod);
                    }
                }
            }
        }

        void railings() {
            int L = this.rampLength();

            for (int i = 1; i <= L; i++) {
                int f = this.F + i;
                int half = this.rampHalf(i);
                int yRail = Math.max(0, (half + 1) / 2);

                for (int sgn = -1; sgn <= 1; sgn += 2) {
                    int s = sgn * (this.P + 1);
                    this.column(s, f, false);

                    for (int y = yRail; y <= yRail + 1; y++) {
                        BlockState bars = (BlockState)((BlockState)Blocks.IRON_BARS
                                .defaultBlockState()
                                .setValue((Property)PipeBlock.PROPERTY_BY_DIRECTION.get(this.ahead), i > 1))
                            .setValue((Property)PipeBlock.PROPERTY_BY_DIRECTION.get(this.facing), i < L);
                        this.put(s, f, y, bars);
                    }

                    if (this.st.hollow && i % 2 == 0) {
                        int under = half / 2 - 1;

                        for (int y = 0; y < under; y++) {
                            this.put(sgn * this.P, f, y, Blocks.CHAIN.defaultBlockState());
                        }

                        if (under > 0) {
                            this.fill(this.fr.at(sgn * this.P, f, -1));
                        }
                    }
                }
            }
        }

        void stripes() {
            int f0 = this.F + this.rampLength() + 1;

            for (int f = f0; f <= f0 + 1; f++) {
                for (int s = -(this.P + 1); s <= this.P + 1; s++) {
                    this.put(s, f, -1, Math.floorMod(s, 2) == 0 ? Blocks.YELLOW_CONCRETE.defaultBlockState() : Blocks.BLACK_CONCRETE.defaultBlockState());
                }
            }
        }

        void overgrow() {
            BlockState mossy = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();

            for (int s = -this.W; s <= this.W; s++) {
                for (int f = this.B; f <= this.F + this.rampLength(); f++) {
                    for (int y = 0; y <= this.H; y++) {
                        BlockPos p = this.fr.at(s, f, y);
                        BlockState old = this.level.getBlockState(p);
                        float r = this.rnd.nextFloat();
                        if (old == mossy) {
                            if (r < 0.3F) {
                                this.put(s, f, y, Blocks.STONE_BRICKS.defaultBlockState());
                            } else if (r < 0.45F) {
                                this.put(s, f, y, Blocks.CRACKED_STONE_BRICKS.defaultBlockState());
                            }
                        } else if (old.is(Blocks.MOSSY_STONE_BRICK_STAIRS) && r < 0.35F) {
                            this.put(
                                s,
                                f,
                                y,
                                (BlockState)Blocks.STONE_BRICK_STAIRS
                                    .defaultBlockState()
                                    .setValue(StairBlock.FACING, (Direction)old.getValue(StairBlock.FACING))
                            );
                        }
                    }
                }
            }

            for (int s = -this.W; s <= this.W; s++) {
                for (int f = this.B; f <= this.F; f++) {
                    if (f != 0
                        && (Math.abs(s) > this.P || f <= 0)
                        && !(this.rnd.nextFloat() > 0.35F)
                        && this.level.getBlockState(this.fr.at(s, f, this.H)).isAir()) {
                        this.put(s, f, this.H, Blocks.MOSS_CARPET.defaultBlockState());
                    }
                }
            }

            for (int fx = this.B; fx <= this.F; fx++) {
                for (int yx = 0; yx < this.H; yx++) {
                    this.vine(-(this.W + 1), fx, yx, this.side);
                    this.vine(this.W + 1, fx, yx, this.side.getOpposite());
                }
            }

            for (int s = -this.W; s <= this.W; s++) {
                if (Math.abs(s) > this.P) {
                    for (int yx = 0; yx < this.H; yx++) {
                        this.vine(s, this.F + 1, yx, this.ahead);
                    }
                }
            }

            BlockState leaves = (BlockState)Blocks.AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
            BlockState flowering = (BlockState)Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);

            for (int sgn = -1; sgn <= 1; sgn += 2) {
                this.bush(sgn * this.W, this.B, this.H, flowering);
                this.bush(sgn * (this.W - 1), this.B, this.H, leaves);
                this.bush(sgn * this.W, this.B + 1, this.H, leaves);
                this.bush(sgn * this.W, this.B, this.H + 1, this.rnd.nextBoolean() ? flowering : leaves);
            }
        }

        void bush(int s, int f, int y, BlockState state) {
            if (this.level.getBlockState(this.fr.at(s, f, y)).canBeReplaced()) {
                this.put(s, f, y, state);
            }
        }

        void vine(int s, int f, int y, Direction wall) {
            if (!(this.rnd.nextFloat() > 0.5F)) {
                BlockPos p = this.fr.at(s, f, y);
                if (this.level.getBlockState(p).isAir()
                    && this.level.getBlockState(p.relative(wall)).isFaceSturdy(this.level, p.relative(wall), wall.getOpposite())) {
                    this.put(s, f, y, (BlockState)Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(wall), true));
                }
            }
        }
    }

    /** jsgBase: a JSG gate to build; standalone: one of this mod's own gates; fromOffhand: taken from the player's other hand. */
    public static record GateChoice(@Nullable Block jsgBase, @Nullable GateType standalone, boolean fromOffhand) {
        public static final GateRampItem.GateChoice NONE = new GateRampItem.GateChoice(null, null, false);

        public boolean any() {
            return this.jsgBase != null || this.standalone != null;
        }
    }
}
