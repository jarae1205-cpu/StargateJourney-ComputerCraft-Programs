package net.stargatenox.compat.jsg;

import dev.tauri.jsg.api.registry.JSGSymbolTypes;
import dev.tauri.jsg.api.stargate.EnumStargateState;
import dev.tauri.jsg.api.stargate.StargateClosedReasonEnum;
import dev.tauri.jsg.api.stargate.animation.EnumDialingType;
import dev.tauri.jsg.api.stargate.network.address.StargateAddress;
import dev.tauri.jsg.api.stargate.network.address.StargateAddressDynamic;
import dev.tauri.jsg.api.stargate.network.address.symbol.types.SymbolMilkyWayEnum;
import dev.tauri.jsg.common.blockentity.stargate.StargateClassicBaseBE;
import dev.tauri.jsg.common.blockentity.stargate.StargateMilkyWayBaseBE;
import dev.tauri.jsg.common.registry.JSGBlocks;
import dev.tauri.jsgcore.common.blockstate.JSGProperties;
import dev.tauri.jsgcore.common.symbol.SymbolType;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.stargatenox.NoxDaisItem;
import org.jetbrains.annotations.Nullable;

public final class JsgRig {
    private JsgRig() {
    }

    @Nullable
    public static BlockPos buildDais(ServerLevel var0, BlockPos var1, Direction var2) {
        return NoxDaisItem.build(var0, var1, var2, null, true, true);
    }

    @Nullable
    public static BlockPos buildJsgMilkyWay(ServerLevel var0, BlockPos var1, Direction var2) {
        var0.setBlock(
            var1,
            (BlockState)((Block)JSGBlocks.STARGATE_MILKYWAY_BASE_BLOCK.get()).defaultBlockState().setValue(JSGProperties.FACING_HORIZONTAL_PROPERTY, var2),
            3
        );
        if (!(var0.getBlockEntity(var1) instanceof StargateMilkyWayBaseBE var3)) {
            return null;
        } else {
            var3.generateMergeHelper();
            Map<BlockPos, BlockState> var7 = var3.getMergeHelper().getBlocks();

            for (Entry<BlockPos, BlockState> var6 : var7.entrySet()) {
                var0.setBlock((BlockPos)var6.getKey(), (BlockState)var6.getValue(), 3);
            }

            var3.getMergeHelper().updateMemberStateAndCheck(true);
            var3.refresh();
            return var3.isMerged() ? var1 : null;
        }
    }

    public static String describe(Level var0, BlockPos var1) {
        if (var0.getBlockEntity(var1) instanceof StargateClassicBaseBE var2) {
            StargateAddress var4 = var2.getStargateAddress(milkyWay());
            return var2.getClass().getSimpleName()
                + " merged="
                + var2.isMerged()
                + " overlay="
                + var2.getBiomeOverlayWithOverride().getId()
                + " dhd="
                + var2.getLinkedPos()
                + " state="
                + var2.getDialingManager().getStargateState()
                + " address="
                + (var4 == null ? "none" : var4.getNameList());
        } else {
            return "no JSG gate at " + var1;
        }
    }

    public static String dial(ServerLevel var0, BlockPos var1, BlockPos var2) {
        if (!(var0.getBlockEntity(var1) instanceof StargateClassicBaseBE var3)) {
            return "no gate at " + var1;
        } else if (!(var0.getBlockEntity(var2) instanceof StargateClassicBaseBE var4)) {
            return "no gate at " + var2;
        } else {
            StargateAddress var9 = var4.getStargateAddress(milkyWay());
            if (var9 == null) {
                return "the gate at " + var2 + " has no address yet";
            } else {
                StargateAddressDynamic var6 = new StargateAddressDynamic(milkyWay());

                for (int var7 = 0; var7 < 6; var7++) {
                    var6.addSymbol(var9.get(var7));
                }

                var6.addOrigin();
                String var10 = String.valueOf(var3.getDialingManager().checkAddressAndEnergyRequirements(var6, false));
                return var3.getDialingManager().dialAddress(var6, true, false, EnumDialingType.NORMAL) + " (with power needed: " + var10 + ")";
            }
        }
    }

    private static SymbolType<SymbolMilkyWayEnum> milkyWay() {
        return (SymbolType<SymbolMilkyWayEnum>)JSGSymbolTypes.MILKYWAY.get();
    }

    public static String state(Level var0, BlockPos var1) {
        if (var0.getBlockEntity(var1) instanceof StargateClassicBaseBE var2) {
            EnumStargateState var4 = var2.getDialingManager().getStargateState();
            return var4 == null ? "NULL" : var4.name();
        } else {
            return "NONE";
        }
    }

    public static void close(ServerLevel var0, BlockPos var1) {
        if (var0.getBlockEntity(var1) instanceof StargateClassicBaseBE var2) {
            var2.getDialingManager().attemptClose(StargateClosedReasonEnum.REQUESTED);
        }
    }
}
