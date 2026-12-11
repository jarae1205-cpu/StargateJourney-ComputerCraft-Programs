package net.stargatenox;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class GatePartBlock extends Block {
    public static final BooleanProperty LOW = BooleanProperty.create("low");
    private static final VoxelShape LOW_SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 8.0, 16.0);

    public GatePartBlock(Properties props) {
        super(props);
        this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(LOW, false));
    }

    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(new Property[]{LOW});
    }

    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(LOW) ? LOW_SHAPE : Shapes.block();
    }

    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos base = StargateBlock.findBase(level, pos);
        if (base != null && level.getBlockEntity(base) instanceof StargateBlockEntity be) {
            if (be.useItem(player, hand)) {
                return InteractionResult.sidedSuccess(level.isClientSide);
            }

            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                be.openScreenFor(sp);
            }
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide) {
            BlockPos base = StargateBlock.findBase(level, pos);
            if (base != null) {
                level.destroyBlock(base, !player.isCreative(), player);
            }
        }

        super.playerWillDestroy(level, pos, state, player);
    }

    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!level.isClientSide && !state.is(newState.getBlock())) {
            BlockPos base = StargateBlock.findBase(level, pos);
            if (base != null) {
                level.destroyBlock(base, true);
            }
        }

        super.onRemove(state, level, pos, newState, moving);
    }

    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        BlockPos base = StargateBlock.findBase(level, pos);
        return base != null ? new ItemStack(level.getBlockState(base).getBlock()) : new ItemStack((ItemLike)ModRegistry.NOX_STARGATE_ITEM.get());
    }
}
