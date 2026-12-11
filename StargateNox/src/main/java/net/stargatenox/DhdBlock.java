package net.stargatenox;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class DhdBlock extends HorizontalDirectionalBlock {
    public static final int RANGE = 24;
    private static final VoxelShape SHAPE = Shapes.or(Block.box(3.0, 0.0, 3.0, 13.0, 9.0, 13.0), Block.box(0.0, 8.0, 0.0, 16.0, 13.0, 16.0));

    public DhdBlock(Properties props) {
        super(props);
        this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH));
    }

    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(new Property[]{FACING});
    }

    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return (BlockState)this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            StargateBlockEntity gate = nearestGate((ServerLevel)level, pos);
            if (gate == null) {
                sp.displayClientMessage(Component.literal("No Stargate nearby. Build one within 24 blocks of this DHD."), true);
            } else {
                gate.openScreenFor(sp);
            }
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static StargateBlockEntity nearestGate(ServerLevel level, BlockPos pos) {
        StargateBlockEntity best = null;
        double bestD = 576.0;

        for (GateNetwork.Entry e : GateNetwork.get(level.getServer()).all()) {
            if (e.dim.equals(level.dimension())) {
                double d = e.pos.distSqr(pos);
                if (d <= bestD && level.getBlockEntity(e.pos) instanceof StargateBlockEntity be) {
                    best = be;
                    bestD = d;
                }
            }
        }

        return best;
    }
}
