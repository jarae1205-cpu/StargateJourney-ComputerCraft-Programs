package net.stargatenox.compat.jsg;

import dev.tauri.jsgcore.common.entity.BiomeOverlayInstance;
import dev.tauri.jsgcore.common.registry.CoreBiomeOverlays;
import dev.tauri.jsgcore.common.registry.JSGCoreRegistries;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

public enum JsgLook {
    NOX("nox", "Nox", null, ChatFormatting.DARK_GREEN),
    ATLANTIS("atlantis", "Atlantis", "gatering7_atlantis.jpg", ChatFormatting.AQUA),
    ORI("ori", "Ori", "gatering7_ori.jpg", ChatFormatting.WHITE);

    public final String id;
    public final String displayName;
    @Nullable
    public final String sgcraftTexture;
    private final Supplier<BiomeOverlayInstance> overlay;

    private JsgLook(String nullxx, String nullxxx, @Nullable String nullxxxx, ChatFormatting nullxxxxx) {
        this.id = nullxx;
        this.displayName = nullxxx;
        this.sgcraftTexture = nullxxxx;
        if (nullxxxx == null) {
            this.overlay = CoreBiomeOverlays.MOSSY::get;
        } else {
            int var7 = nullxxxxx.getColor() == null ? 16777215 : nullxxxxx.getColor();
            RegistryObject var8 = JsgLook.Overlays.REGISTER.register("sgcraft_" + nullxx, () -> new BiomeOverlayInstance("sgcraft_" + nullxx, var7));
            this.overlay = var8;
        }
    }

    static void register(IEventBus var0) {
        JsgLook.Overlays.REGISTER.register(var0);
    }

    public BiomeOverlayInstance overlay() {
        return this.overlay.get();
    }

    public String blockId(String var1) {
        return "jsg_" + this.id + "_stargate_" + var1;
    }

    private static final class Overlays {
        static final DeferredRegister<BiomeOverlayInstance> REGISTER = DeferredRegister.create(JSGCoreRegistries.BIOME_OVERLAY, "stargatenox");
    }
}
