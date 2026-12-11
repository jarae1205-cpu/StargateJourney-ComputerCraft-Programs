package net.stargatenox.net;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;
import net.stargatenox.StargateBlockEntity;

public record GateActionMsg(BlockPos pos, int action, String key) {
    public static final int DIAL = 0;
    public static final int CLOSE = 1;
    public static final int TOGGLE_IRIS = 2;

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(this.pos);
        buf.writeVarInt(this.action);
        buf.writeUtf(this.key);
    }

    public static GateActionMsg decode(FriendlyByteBuf buf) {
        return new GateActionMsg(buf.readBlockPos(), buf.readVarInt(), buf.readUtf());
    }

    public void handle(Supplier<Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        ctx.get().setPacketHandled(true);
        if (sp != null && !(sp.distanceToSqr((double)this.pos.getX() + 0.5, (double)this.pos.getY() + 3.5, (double)this.pos.getZ() + 0.5) > 1600.0)) {
            if (sp.level().isLoaded(this.pos) && sp.level().getBlockEntity(this.pos) instanceof StargateBlockEntity be) {
                switch (this.action) {
                    case 0:
                        be.dial(this.key, sp);
                        break;
                    case 1:
                        be.closeConnection();
                        break;
                    case 2:
                        String err = be.setIris(!be.irisClosed);
                        if (err != null) {
                            sp.displayClientMessage(Component.literal(err), true);
                        }

                        be.openScreenFor(sp);
                }
            }
        }
    }
}
