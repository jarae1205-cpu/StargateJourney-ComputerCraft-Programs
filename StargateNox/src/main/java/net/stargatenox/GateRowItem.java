package net.stargatenox;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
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
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Gate Row: every Stargate of the mod side by side on a stone-brick plaza, each with a lane
 * in front and its own DHD beside the lane. Left to right: Movie, Milky Way, Nox, Tollan, Ori,
 * Pegasus, Universe and Infinity (see GateType.ROW).
 */
public class GateRowItem extends Item {
    /** Blocks between the centres of two gates. */
    public static final int SPACING = 10;
    /** How far the plaza reaches past the outer gates' centres, to the sides. */
    private static final int SIDE_MARGIN = 5;
    /** Rows of plaza behind the gates and in front of them. */
    private static final int BACK = -4;
    private static final int FRONT = 14;
    /** The lane in front of each gate: its edge lines are this far either side of the gate's centre. */
    private static final int LANE = 2;
    /** Where each DHD stands: beside the lane, a little way in front of its gate. */
    private static final int DHD_SIDE = 4;
    private static final int DHD_F = 8;
    /** How far in front of the player the gates go. */
    private static final int AHEAD = FRONT + 2;
    private static final int CLEAR = 11;

    public GateRowItem(Properties props) {
        super(props);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Right-click the ground to build " + GateType.ROW.length + " Stargates in a row:").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal(names(0, 4) + ",").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal(names(4, GateType.ROW.length) + ",").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("each with its own DHD in front, on a stone-brick plaza.").withStyle(ChatFormatting.GRAY));
        int w = 2 * (gateOffset(GateType.ROW.length - 1) + SIDE_MARGIN) + 1;
        tooltip.add(Component.literal("Clears the space it needs (about " + w + " x " + (FRONT - BACK + 1) + " blocks).").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (!(level instanceof ServerLevel sl)) {
            return InteractionResult.SUCCESS;
        }

        BlockPos origin = ctx.getClickedPos().relative(ctx.getClickedFace());
        if (ctx.getClickedFace() != Direction.UP) {
            origin = ctx.getClickedPos().above();
        }

        ItemStack stack = ctx.getItemInHand();
        String name = stack.hasCustomHoverName() ? stack.getHoverName().getString() : null;
        List<GateType> built = build(sl, origin, ctx.getHorizontalDirection(), name);
        level.playSound(null, origin, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.5F, 0.75F);
        Player player = ctx.getPlayer();
        if (player != null) {
            String msg;
            if (built.size() == GateType.ROW.length) {
                msg = "Built the gate row: " + names(0, GateType.ROW.length) + " Stargates, each with its DHD.";
            } else if (built.isEmpty()) {
                msg = "Built the plaza, but something in the way left no room for the Stargates.";
            } else {
                List<String> missing = new ArrayList<>();
                for (GateType t : GateType.ROW) {
                    if (!built.contains(t)) {
                        missing.add(t.displayName());
                    }
                }
                msg = "Built the gate row, but something was in the way of the " + String.join(", ", missing) + " Stargate"
                    + (missing.size() > 1 ? "s." : ".");
            }

            player.displayClientMessage(Component.literal(msg), false);
            if (!player.getAbilities().instabuild && !built.isEmpty()) {
                stack.shrink(1);
            }
        }

        return InteractionResult.CONSUME;
    }

    /** The names of gates from to to - 1 of the row, as a list: "Movie, Milky Way and Nox". */
    private static String names(int from, int to) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < to; i++) {
            if (i > from) {
                sb.append(i == to - 1 && to == GateType.ROW.length ? " and " : ", ");
            }
            sb.append(GateType.ROW[i].displayName());
        }
        return sb.toString();
    }

    /** The centre of gate i across the row, in blocks from the middle of the row. */
    public static int gateOffset(int i) {
        // with an even number of gates the middle falls between two of them, half a spacing from each
        return (2 * i - (GateType.ROW.length - 1)) * SPACING / 2;
    }

    /** The DHD that goes in front of a gate in the row. */
    private static Block dhdFor(GateType type) {
        // the Nox gate has the Carter DHD, as on the Nox Gate Dais
        return type == GateType.NOX ? (Block)ModRegistry.CARTER_DHD.get() : ModRegistry.dhdFor(type);
    }

    /** Where build() puts gate i. */
    public static BlockPos gatePos(BlockPos origin, Direction ahead, int i) {
        return new NoxDaisItem.Frame(origin.relative(ahead, AHEAD), ahead.getClockWise(), ahead.getOpposite()).at(gateOffset(i), 0, 0);
    }

    /** Where build() puts the DHD of gate i. */
    public static BlockPos dhdPos(BlockPos origin, Direction ahead, int i) {
        return new NoxDaisItem.Frame(origin.relative(ahead, AHEAD), ahead.getClockWise(), ahead.getOpposite()).at(gateOffset(i) + DHD_SIDE, DHD_F, 0);
    }

    /** Builds the row in front of origin, the player looking ahead. Returns the gates that were placed. */
    public static List<GateType> build(ServerLevel level, BlockPos origin, Direction ahead, @Nullable String name) {
        Direction facing = ahead.getOpposite();
        Direction side = ahead.getClockWise();
        NoxDaisItem.Frame fr = new NoxDaisItem.Frame(origin.relative(ahead, AHEAD), side, facing);
        BlockState floor = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState lane = Blocks.SMOOTH_STONE.defaultBlockState();
        BlockState line = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState rim = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        BlockState light = Blocks.SEA_LANTERN.defaultBlockState();
        int reach = gateOffset(GateType.ROW.length - 1) + SIDE_MARGIN;

        for (int s = -reach; s <= reach; s++) {
            for (int f = BACK; f <= FRONT; f++) {
                // nearest gate's centre, and how far across from it this column is
                int first = gateOffset(0);
                int nearest = first + Math.round((float)(s - first) / SPACING) * SPACING;
                int across = s - nearest;
                boolean inRow = Math.abs(nearest) <= gateOffset(GateType.ROW.length - 1);
                BlockState st = floor;
                if (inRow && f >= 1 && f <= FRONT - 1) {
                    if (Math.abs(across) == LANE) {
                        st = line;
                    } else if (Math.abs(across) < LANE) {
                        st = f == FRONT - 1 && across == 0 ? light : lane;
                    }
                }

                if (s == -reach || s == reach || f == BACK || f == FRONT) {
                    st = rim;
                }

                BlockPos p = fr.at(s, f, -1);
                NoxDaisItem.put(level, p, st);
                foundation(level, p.below());
                NoxDaisItem.clearAbove(level, fr.at(s, f, 0), CLEAR);
            }
        }

        List<GateType> built = new ArrayList<>();
        for (int i = 0; i < GateType.ROW.length; i++) {
            GateType type = GateType.ROW[i];
            int gs = gateOffset(i);
            BlockPos base = fr.at(gs, 0, 0);
            if (NoxDaisItem.roomFor(level, base, facing, type)) {
                String gateName = name != null ? name + " " + type.displayName() : type.displayName();
                StargateBlock.placeGate(level, base, facing, gateName, type);
                built.add(type);
            }

            BlockPos dhd = fr.at(gs + DHD_SIDE, DHD_F, 0);
            if (level.getBlockState(dhd).canBeReplaced()) {
                level.setBlock(dhd, dhdFor(type).defaultBlockState().setValue(DhdBlock.FACING, facing), 3);
            }
        }

        return built;
    }

    private static void foundation(ServerLevel level, BlockPos from) {
        for (int d = 0; d < 16; d++) {
            BlockPos p = from.below(d);
            if (level.isOutsideBuildHeight(p) || !level.getBlockState(p).canBeReplaced()) {
                break;
            }

            level.setBlock(p, Blocks.STONE.defaultBlockState(), 2);
        }
    }
}
