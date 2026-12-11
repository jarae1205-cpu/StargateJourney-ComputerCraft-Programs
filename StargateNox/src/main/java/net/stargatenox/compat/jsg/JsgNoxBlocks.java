package net.stargatenox.compat.jsg;

import dev.tauri.jsg.api.block.stargate.IStargateChevronBlock;
import dev.tauri.jsg.api.block.stargate.IStargateRingBlock;
import dev.tauri.jsg.common.block.stargate.StargateMilkyWayBaseBlock;
import dev.tauri.jsg.common.block.stargate.StargateMilkyWayMemberBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class JsgNoxBlocks {
    private JsgNoxBlocks() {
    }

    public static JsgLook lookOf(Block var0) {
        return var0 instanceof JsgNoxBlocks.HasLook var1 ? var1.look() : JsgLook.NOX;
    }

    public static class Base extends StargateMilkyWayBaseBlock implements JsgNoxBlocks.HasLook {
        private final JsgLook look;

        public Base(JsgLook var1) {
            this.look = var1;
        }

        @Override
        public JsgLook look() {
            return this.look;
        }

        public BlockEntity newBlockEntity(BlockPos var1, BlockState var2) {
            return new JsgNoxBaseBE(var1, var2);
        }
    }

    public static class Chevron extends StargateMilkyWayMemberBlock implements IStargateChevronBlock, JsgNoxBlocks.HasLook {
        private final JsgLook look;

        public Chevron(JsgLook var1) {
            this.look = var1;
        }

        @Override
        public JsgLook look() {
            return this.look;
        }

        public BlockEntity newBlockEntity(BlockPos var1, BlockState var2) {
            return new JsgNoxMemberBE(var1, var2);
        }
    }

    public interface HasLook {
        JsgLook look();
    }

    public static class Ring extends StargateMilkyWayMemberBlock implements IStargateRingBlock, JsgNoxBlocks.HasLook {
        private final JsgLook look;

        public Ring(JsgLook var1) {
            this.look = var1;
        }

        @Override
        public JsgLook look() {
            return this.look;
        }

        public BlockEntity newBlockEntity(BlockPos var1, BlockState var2) {
            return new JsgNoxMemberBE(var1, var2);
        }
    }
}
