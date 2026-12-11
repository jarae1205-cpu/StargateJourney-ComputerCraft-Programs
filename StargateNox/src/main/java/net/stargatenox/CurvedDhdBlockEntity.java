package net.stargatenox;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class CurvedDhdBlockEntity extends BlockEntity {
    public CurvedDhdBlockEntity(BlockPos pos, BlockState state) {
        super((BlockEntityType)ModRegistry.CURVED_DHD_BE.get(), pos, state);
    }

    public Direction facing() {
        BlockState s = this.getBlockState();
        return s.hasProperty(CurvedDhdBlock.FACING) ? (Direction)s.getValue(CurvedDhdBlock.FACING) : Direction.NORTH;
    }

    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition).inflate(1.5);
    }
}
