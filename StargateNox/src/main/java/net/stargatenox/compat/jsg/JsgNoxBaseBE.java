package net.stargatenox.compat.jsg;

import dev.tauri.jsg.common.blockentity.stargate.StargateMilkyWayBaseBE;
import dev.tauri.jsgcore.common.blockstate.JSGProperties;
import dev.tauri.jsgcore.common.entity.BiomeOverlayInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class JsgNoxBaseBE extends StargateMilkyWayBaseBE {
    public JsgNoxBaseBE(BlockPos var1, BlockState var2) {
        super((BlockEntityType)JsgNox.BASE_BE.get(), var1, var2);
    }

    public JsgLook look() {
        return JsgNoxBlocks.lookOf(this.getBlockState().getBlock());
    }

    public void generateMergeHelper() {
        this.mergeHelper = new JsgNoxMergeHelper(this, this.look());
        this.mergeHelper.horizontalFacing = (Direction)this.getBlockState().getValue(JSGProperties.FACING_HORIZONTAL_PROPERTY);
        this.mergeHelper.verticalFacing = JSGProperties.getDirectionByVerticalFacing(
            (Integer)this.getBlockState().getValue(JSGProperties.FACING_VERTICAL_PROPERTY)
        );
        this.mergeHelper.basePos = this.getBlockPos();
    }

    public BiomeOverlayInstance getBiomeOverlayWithOverride() {
        return this.look().overlay();
    }

    public ItemStack getDropBaseBlock(ServerPlayer var1) {
        ItemStack var2 = super.getDropBaseBlock(var1);
        ItemStack var3 = new ItemStack(JsgNox.baseItem(this.look()), Math.max(1, var2.getCount()));
        if (var2.getTag() != null) {
            var3.setTag(var2.getTag().copy());
        }

        return var3;
    }
}
