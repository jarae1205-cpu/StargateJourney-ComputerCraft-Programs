package net.stargatenox.compat.jsg;

import dev.tauri.jsg.common.blockentity.stargate.StargateAbstractBaseBE;
import dev.tauri.jsg.common.multistructure.mergehelper.StargateMilkyWayMergeHelper;
import net.minecraft.world.level.block.Block;

public class JsgNoxMergeHelper extends StargateMilkyWayMergeHelper {
    private final JsgLook look;

    public JsgNoxMergeHelper(StargateAbstractBaseBE<?, ?> var1, JsgLook var2) {
        super(var1);
        this.look = var2;
    }

    public Block getRingBlock() {
        return JsgNox.ring(this.look);
    }

    public Block getChevronBlock() {
        return JsgNox.chevron(this.look);
    }
}
