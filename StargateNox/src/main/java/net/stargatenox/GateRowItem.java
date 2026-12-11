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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Gate Row: five Stargates side by side on a stone-brick plaza, each with a lane in front
 * and its own DHD beside the lane (Milky Way, Movie, Pegasus, Ori, Universe, left to right).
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
        tooltip.add(Component.literal("Right-click the ground to build five Stargates in a row:").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Milky Way, Movie, Pegasus, Ori and Universe,").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("each with its own DHD in front, on a stone-brick plaza.").withStyle(ChatFormatting.GRAY));
        int w = 2 * (2 * SPACING + SIDE_MARGIN) + 1;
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
                msg = "Built the gate row: Milky Way, Movie, Pegasus, Ori and Universe Stargates, each with its DHD.";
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

    /** The centre of gate i (0 to 4) across the row, in blocks from the middle gate. */
    public static int gateOffset(int i) {
        return (i - GateType.ROW.length / 2) * SPACING;
    }

    /** Where build() puts gate i (0 to 4). */
    public static BlockPos gatePos(BlockPos origin, Direction ahead, int i) {
        return new NoxDaisItem.Frame(origin.relative(ahead, AHEAD), ahead.getClockWise(), ahead.getOpposite()).at(gateOffset(i), 0, 0);
    }

    /** Where build() puts the DHD of gate i (0 to 4). */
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
                int nearest = Math.round((float)s / SPACING) * SPACING;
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
                level.setBlock(dhd, ModRegistry.dhdFor(type).defaultBlockState().setValue(DhdBlock.FACING, facing), 3);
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
