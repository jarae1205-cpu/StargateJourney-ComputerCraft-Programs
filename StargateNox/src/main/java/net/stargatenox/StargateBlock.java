package net.stargatenox;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class StargateBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape HALF = Block.box(0.0, 0.0, 0.0, 16.0, 8.0, 16.0);
    public final GateType type;

    public StargateBlock(Properties props, GateType type) {
        super(props);
        this.type = type;
        this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH));
    }

    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(new Property[]{FACING});
    }

    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction facing = ctx.getHorizontalDirection().getOpposite();
        Level level = ctx.getLevel();
        BlockPos base = ctx.getClickedPos();

        for (int[] c : this.type.cells()) {
            if (c[0] != 0 || c[1] != 0) {
                BlockPos p = GateGeometry.cellPos(base, facing, c[0], c[1]);
                if (level.isOutsideBuildHeight(p) || !level.getBlockState(p).canBeReplaced(ctx)) {
                    if (level.isClientSide && ctx.getPlayer() != null) {
                        int n = this.type.span();
                        ctx.getPlayer()
                            .displayClientMessage(
                                Component.literal("Not enough room for this Stargate here (it needs " + n + " x " + n + " blocks of space)."), true
                            );
                    }

                    return null;
                }
            }
        }

        return (BlockState)this.defaultBlockState().setValue(FACING, facing);
    }

    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel sl) {
            placeParts(sl, pos, (Direction)state.getValue(FACING), this.type);
            if (stack.hasCustomHoverName() && sl.getBlockEntity(pos) instanceof StargateBlockEntity be) {
                be.rename(stack.getHoverName().getString());
            }
        }
    }

    public static StargateBlockEntity placeGate(ServerLevel level, BlockPos pos, Direction facing, @Nullable String name, GateType type) {
        level.setBlock(pos, (BlockState)ModRegistry.gateBlock(type).defaultBlockState().setValue(FACING, facing), 3);
        placeParts(level, pos, facing, type);
        StargateBlockEntity be = (StargateBlockEntity)level.getBlockEntity(pos);
        if (be != null && name != null) {
            be.rename(name);
        }

        return be;
    }

    private static void placeParts(Level level, BlockPos base, Direction facing, GateType type) {
        boolean lowBottom = type.scale <= 1.0F;

        for (int[] c : type.cells()) {
            if (c[0] != 0 || c[1] != 0) {
                BlockPos p = GateGeometry.cellPos(base, facing, c[0], c[1]);
                level.setBlock(p, (BlockState)((Block)ModRegistry.GATE_PART.get()).defaultBlockState().setValue(GatePartBlock.LOW, lowBottom && c[1] == 0), 3);
            }
        }
    }

    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof StargateBlockEntity be) {
                be.onGateRemoved();
            }

            Direction facing = (Direction)state.getValue(FACING);

            for (int[] c : this.type.cells()) {
                if (c[0] != 0 || c[1] != 0) {
                    BlockPos p = GateGeometry.cellPos(pos, facing, c[0], c[1]);
                    if (level.getBlockState(p).is((Block)ModRegistry.GATE_PART.get())) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 35);
                    }
                }
            }
        }

        super.onRemove(state, level, pos, newState, moving);
    }

    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof StargateBlockEntity be) {
            if (be.useItem(player, hand)) {
                return InteractionResult.sidedSuccess(level.isClientSide);
            }

            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                be.openScreenFor(sp);
            }
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return this.type.scale > 1.0F ? Shapes.block() : HALF;
    }

    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StargateBlockEntity(pos, state);
    }

    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(
            type, (BlockEntityType)ModRegistry.STARGATE_BE.get(), level.isClientSide ? StargateBlockEntity::clientTick : StargateBlockEntity::serverTick
        );
    }

    @Nullable
    public static BlockPos findBase(BlockGetter level, BlockPos part) {
        Set<Float> scales = new HashSet<>();

        for (GateType t : GateType.values()) {
            if (scales.add(t.scale)) {
                for (Direction facing : Plane.HORIZONTAL) {
                    Direction r = GateGeometry.right(facing);

                    for (int[] c : t.cells()) {
                        BlockPos base = part.offset(-r.getStepX() * c[0], -c[1], -r.getStepZ() * c[0]);
                        BlockState s = level.getBlockState(base);
                        if (s.getBlock() instanceof StargateBlock sb && sb.type.scale == t.scale && s.getValue(FACING) == facing) {
                            return base;
                        }
                    }
                }
            }
        }

        return null;
    }

    @Nullable
    public static BlockPos findBaseFromInside(BlockGetter level, BlockPos inside) {
        Set<Float> scales = new HashSet<>();

        for (GateType t : GateType.values()) {
            if (scales.add(t.scale)) {
                for (Direction facing : Plane.HORIZONTAL) {
                    Direction r = GateGeometry.right(facing);

                    for (int[] c : t.innerCells()) {
                        BlockPos base = inside.offset(-r.getStepX() * c[0], -c[1], -r.getStepZ() * c[0]);
                        BlockState s = level.getBlockState(base);
                        if (s.getBlock() instanceof StargateBlock sb && sb.type.scale == t.scale && s.getValue(FACING) == facing) {
                            return base;
                        }
                    }
                }
            }
        }

        return null;
    }
}
