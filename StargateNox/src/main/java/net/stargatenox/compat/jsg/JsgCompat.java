package net.stargatenox.compat.jsg;

import net.minecraftforge.fml.ModList;
import net.stargatenox.StargateNox;
import org.apache.maven.artifact.versioning.ArtifactVersion;

public final class JsgCompat {
    public static final boolean INSTALLED = ModList.get().isLoaded("jsg");
    private static final String[] NEEDED = new String[]{
        "dev.tauri.jsg.common.block.stargate.StargateMilkyWayBaseBlock",
        "dev.tauri.jsg.common.block.stargate.StargateMilkyWayMemberBlock",
        "dev.tauri.jsg.common.blockentity.stargate.StargateMilkyWayBaseBE",
        "dev.tauri.jsg.common.blockentity.stargate.StargateMilkyWayMemberBE",
        "dev.tauri.jsg.common.multistructure.mergehelper.StargateMilkyWayMergeHelper",
        "dev.tauri.jsg.client.renderer.blockentity.stargate.StargateMilkyWayRenderer",
        "dev.tauri.jsg.common.registry.JSGBlocks",
        "dev.tauri.jsgcore.common.entity.BiomeOverlayInstance",
        "dev.tauri.jsgcore.common.registry.JSGCoreRegistries"
    };
    public static final boolean LOADED = INSTALLED && supported();

    private JsgCompat() {
    }

    private static boolean supported() {
        ArtifactVersion var0 = ModList.get().getModContainerById("jsg").map(var0x -> var0x.getModInfo().getVersion()).orElse(null);
        if (var0 == null) {
            return false;
        } else if (majorVersion(var0.toString()) != 6) {
            StargateNox.LOGGER
                .warn(
                    "Stargate Nox: Just Stargate Mod {} found, but the JSG Nox, Atlantis and Ori gates are made for JSG 6. They are switched off; the rest of Stargate Nox works as normal.",
                    var0
                );
            return false;
        } else if (!ModList.get().isLoaded("jsg_core")) {
            StargateNox.LOGGER.warn("Stargate Nox: Just Stargate Mod {} found without JSG: Core; the JSG gates are switched off.", var0);
            return false;
        } else {
            ClassLoader var1 = JsgCompat.class.getClassLoader();

            for (String var5 : NEEDED) {
                if (var1.getResource(var5.replace('.', '/') + ".class") == null) {
                    StargateNox.LOGGER.warn("Stargate Nox: Just Stargate Mod {} has no {}; the JSG gates are switched off.", var0, var5);
                    return false;
                }
            }

            return true;
        }
    }

    static int majorVersion(String var0) {
        int var1 = 0;

        while (var1 < var0.length() && Character.isDigit(var0.charAt(var1))) {
            var1++;
        }

        try {
            return var1 == 0 ? -1 : Integer.parseInt(var0.substring(0, var1));
        } catch (NumberFormatException var3) {
            return -1;
        }
    }
}
