package net.stargatenox;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.stargatenox.compat.jsg.JsgNox;
import org.jetbrains.annotations.Nullable;

public class NoxDaisItem extends Item {
    private static final int H = 2;
    private static final int TOP_SIDE = 5;
    private static final int TOP_BACK = -2;
    private static final int TOP_FRONT = 4;
    private static final int SLOPE = 3;
    private static final int DHD_F = 11;
    private static final double PAD_R = 2.5;
    private static final int AHEAD = 15;
    private final boolean jsg;

    public NoxDaisItem(Properties props) {
        this(props, false);
    }

    public NoxDaisItem(Properties props, boolean jsg) {
        super(props);
        this.jsg = jsg;
    }

    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (this.jsg) {
            tooltip.add(Component.literal("Right-click the ground to build a JSG Nox Stargate").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("on a stone dais, with a red ramp and JSG's DHD in front.").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("The gate is a Just Stargate Mod gate: it dials other JSG gates.").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.literal("Right-click the ground to build a Nox Stargate").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("on a stone dais, with a red ramp and a DHD in front.").withStyle(ChatFormatting.GRAY));
        }

        tooltip.add(Component.literal("Clears the space it needs (about 17 x 19 blocks).").withStyle(ChatFormatting.DARK_GRAY));
    }

    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (!(level instanceof ServerLevel sl)) {
            return InteractionResult.SUCCESS;
        } else {
            BlockPos origin = ctx.getClickedPos().relative(ctx.getClickedFace());
            if (ctx.getClickedFace() != Direction.UP) {
                origin = ctx.getClickedPos().above();
            }

            ItemStack stack = ctx.getItemInHand();
            String name = stack.hasCustomHoverName() ? stack.getHoverName().getString() : null;
            Player user = ctx.getPlayer();
            boolean creative = user != null && user.getAbilities().instabuild;
            BlockPos gate = build(sl, origin, ctx.getHorizontalDirection(), name, this.jsg, creative);
            level.playSound(null, origin, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.5F, 0.7F);
            Player player = ctx.getPlayer();
            if (player != null) {
                player.displayClientMessage(
                    Component.literal(
                        gate != null
                            ? (this.jsg ? "Built a JSG Nox Stargate on its dais." : "Built a Nox Stargate on its dais.")
                            : "Built the dais, but something in the way left no room for the Stargate."
                    ),
                    false
                );
                if (!player.getAbilities().instabuild && gate != null) {
                    stack.shrink(1);
                }
            }

            return InteractionResult.CONSUME;
        }
    }

    @Nullable
    public static BlockPos build(ServerLevel level, BlockPos origin, Direction ahead, @Nullable String name) {
        return build(level, origin, ahead, name, false, false);
    }

    @Nullable
    public static BlockPos build(ServerLevel level, BlockPos origin, Direction ahead, @Nullable String name, boolean jsg, boolean creative) {
        Direction facing = ahead.getOpposite();
        Direction side = ahead.getClockWise();
        BlockPos ground = origin.relative(ahead, 15);
        NoxDaisItem.Frame fr = new NoxDaisItem.Frame(ground, side, facing);
        BlockState fill = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState top = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState trim = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState slab = Blocks.POLISHED_DEEPSLATE_SLAB.defaultBlockState();
        BlockState red = Blocks.RED_NETHER_BRICKS.defaultBlockState();
        BlockState redSlab = Blocks.RED_NETHER_BRICK_SLAB.defaultBlockState();

        for (int s = -8; s <= 8; s++) {
            for (int f = -5; f <= 7; f++) {
                int k = Math.max(0, Math.max(Math.abs(s) - 5, Math.max(f - 4, -2 - f)));
                int half = 4 - k;
                boolean carpet = Math.abs(s) <= 1 && f >= 0;
                boolean edge = k == 0 && (Math.abs(s) == 5 || f == -2 || f == 4);
                int full = half / 2;

                for (int y = 0; y < full; y++) {
                    boolean surface = y == full - 1 && half % 2 == 0;
                    BlockState st = !surface ? fill : (carpet ? red : (k > 0 ? top : (edge ? trim : top)));
                    put(level, fr.at(s, f, y), st);
                }

                if (half % 2 == 1) {
                    put(level, fr.at(s, f, full), carpet ? redSlab : slab);
                }

                foundation(level, fr.at(s, f, -1));
                clearAbove(level, fr.at(s, f, (half + 1) / 2), 2 + (jsg ? 14 : 9) - (half + 1) / 2);
            }
        }

        for (int s = -3; s <= 3; s++) {
            for (int f = 8; f <= 14; f++) {
                double d = Math.hypot((double)s, (double)(f - 11));
                boolean strip = Math.abs(s) <= 1 && f <= 11;
                if (!(d > 2.5) || strip) {
                    BlockPos p = fr.at(s, f, -1);
                    put(level, p, !strip && !(d <= 1.6) ? top : red);
                    foundation(level, p.below());
                    clearAbove(level, p.above(), 4);
                }
            }
        }

        BlockPos base = fr.at(0, 0, 2);
        BlockPos dhd = fr.at(0, 11, 0);
        if (jsg) {
            JsgNox.placeDhd(level, dhd, facing, creative);
            return JsgNox.buildGate(level, base, facing);
        } else {
            BlockPos result = null;
            if (roomFor(level, base, facing, GateType.NOX)) {
                StargateBlock.placeGate(level, base, facing, name, GateType.NOX);
                result = base;
            }

            if (level.getBlockState(dhd).canBeReplaced()) {
                level.setBlock(dhd, (BlockState)((Block)ModRegistry.CARTER_DHD.get()).defaultBlockState().setValue(DhdBlock.FACING, facing), 3);
            }

            return result;
        }
    }

    static void put(ServerLevel level, BlockPos p, BlockState st) {
        if (!level.isOutsideBuildHeight(p)) {
            BlockState old = level.getBlockState(p);
            if (level.getBlockEntity(p) == null && !(old.getDestroySpeed(level, p) < 0.0F)) {
                if (!(old.getBlock() instanceof StargateBlock) && !(old.getBlock() instanceof GatePartBlock) && !(old.getBlock() instanceof IrisBlock)) {
                    level.setBlock(p, st, 3);
                }
            }
        }
    }

    private static void foundation(ServerLevel level, BlockPos from) {
        for (int d = 0; d < 16; d++) {
            BlockPos p = from.below(d);
            BlockState s = level.getBlockState(p);
            if (!s.canBeReplaced() || level.isOutsideBuildHeight(p)) {
                break;
            }

            level.setBlock(p, Blocks.COBBLED_DEEPSLATE.defaultBlockState(), 2);
        }
    }

    static boolean roomFor(ServerLevel level, BlockPos base, Direction facing, GateType type) {
        for (int[] c : type.cells()) {
            BlockPos p = GateGeometry.cellPos(base, facing, c[0], c[1]);
            if (!level.getBlockState(p).canBeReplaced()) {
                return false;
            }
        }

        return level.getBlockState(base).canBeReplaced();
    }

    static void clearAbove(ServerLevel level, BlockPos from, int height) {
        for (int h = 0; h < height; h++) {
            BlockPos p = from.above(h);
            BlockState s = level.getBlockState(p);
            if (!s.isAir()
                && !(s.getDestroySpeed(level, p) < 0.0F)
                && level.getBlockEntity(p) == null
                && !(s.getBlock() instanceof StargateBlock)
                && !(s.getBlock() instanceof GatePartBlock)
                && !(s.getBlock() instanceof IrisBlock)) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    static record Frame(BlockPos ground, Direction side, Direction front) {
        BlockPos at(int s, int f, int y) {
            return this.ground.relative(this.side, s).relative(this.front, f).above(y);
        }
    }
}
