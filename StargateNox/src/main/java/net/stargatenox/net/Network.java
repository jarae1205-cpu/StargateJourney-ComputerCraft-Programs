package net.stargatenox.net;

import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.stargatenox.StargateNox;

public final class Network {
    private static final String VERSION = "2";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(StargateNox.id("main"), () -> "2", "2"::equals, "2"::equals);

    private Network() {
    }

    public static void register() {
        int id = 0;
        CHANNEL.messageBuilder(OpenDialScreenMsg.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(OpenDialScreenMsg::encode)
            .decoder(OpenDialScreenMsg::decode)
            .consumerMainThread(OpenDialScreenMsg::handle)
            .add();
        CHANNEL.messageBuilder(GateActionMsg.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(GateActionMsg::encode)
            .decoder(GateActionMsg::decode)
            .consumerMainThread(GateActionMsg::handle)
            .add();
    }
}
