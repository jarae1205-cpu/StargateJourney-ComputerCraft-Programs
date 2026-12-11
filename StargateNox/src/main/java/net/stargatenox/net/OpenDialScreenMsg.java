package net.stargatenox.net;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.stargatenox.client.ClientHooks;

public record OpenDialScreenMsg(
    BlockPos pos, String name, String typeName, int[] address, int state, String status, int iris, boolean shield, List<OpenDialScreenMsg.Dest> destinations
) {
    public static final int NO_IRIS = 0;
    public static final int IRIS_OPEN = 1;
    public static final int IRIS_CLOSED = 2;

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(this.pos);
        buf.writeUtf(this.name);
        buf.writeUtf(this.typeName);
        buf.writeVarIntArray(this.address);
        buf.writeVarInt(this.state);
        buf.writeUtf(this.status);
        buf.writeVarInt(this.iris);
        buf.writeBoolean(this.shield);
        buf.writeCollection(this.destinations, (b, d) -> {
            b.writeUtf(d.key());
            b.writeUtf(d.name());
            b.writeUtf(d.dimension());
            b.writeVarIntArray(d.address());
            b.writeVarInt(d.distance());
        });
    }

    public static OpenDialScreenMsg decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        String name = buf.readUtf();
        String typeName = buf.readUtf();
        int[] address = buf.readVarIntArray();
        int state = buf.readVarInt();
        String status = buf.readUtf();
        int iris = buf.readVarInt();
        boolean shield = buf.readBoolean();
        List<OpenDialScreenMsg.Dest> dests = buf.readList(
            b -> new OpenDialScreenMsg.Dest(b.readUtf(), b.readUtf(), b.readUtf(), b.readVarIntArray(), b.readVarInt())
        );
        return new OpenDialScreenMsg(pos, name, typeName, address, state, status, iris, shield, dests);
    }

    public void handle(Supplier<Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openDialScreen(this));
        ctx.get().setPacketHandled(true);
    }

    public static record Dest(String key, String name, String dimension, int[] address, int distance) {
    }
}
