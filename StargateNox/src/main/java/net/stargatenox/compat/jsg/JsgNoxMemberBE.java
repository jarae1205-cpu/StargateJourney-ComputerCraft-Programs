package net.stargatenox.compat.jsg;

import dev.tauri.jsg.common.blockentity.stargate.StargateMilkyWayMemberBE;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class JsgNoxMemberBE extends StargateMilkyWayMemberBE {
    public JsgNoxMemberBE(BlockPos var1, BlockState var2) {
        super((BlockEntityType)JsgNox.MEMBER_BE.get(), var1, var2);
    }

    public Block getBaseBlock() {
        return JsgNox.base(JsgNoxBlocks.lookOf(this.getBlockState().getBlock()));
    }
}
