package net.stargatenox.compat.jsg;

import com.mojang.blaze3d.platform.NativeImage;
import dev.tauri.jsg.api.JSGApi;
import dev.tauri.jsg.common.loader.ElementEnum;
import dev.tauri.jsgcore.client.loader.texture.Texture;
import dev.tauri.jsgcore.client.loader.texture.TextureLoader;
import dev.tauri.jsgcore.client.texture.ITexture;
import dev.tauri.jsgcore.client.texture.ITextureLoader;
import dev.tauri.jsgcore.common.entity.BiomeOverlayInstance;
import dev.tauri.jsgcore.common.registry.CoreBiomeOverlays;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.fml.loading.FMLPaths;
import net.stargatenox.StargateNox;
import org.jetbrains.annotations.Nullable;

public final class JsgLookTextures {
    private static final ResourceLocation GATERING = new ResourceLocation("jsg", "textures/tesr/milkyway/gatering.webp");
    private static final String SGCRAFT_DIR = "assets/sgcraft/textures/tileentity/";
    private static final Map<JsgLook, JsgLookTextures.Picture> PICTURES = new EnumMap<>(JsgLook.class);
    @Nullable
    private static Field loadedField;
    private static boolean broken;
    private static int lastSize = -1;

    private JsgLookTextures() {
    }

    public static void init() {
        readSgcraftJar();
        MinecraftForge.EVENT_BUS.addListener(JsgLookTextures::onClientTick);
    }

    private static void readSgcraftJar() {
        Path var0 = FMLPaths.MODSDIR.get();

        List<Path> var1;
        try (Stream<Path> var2 = Files.list(var0)) {
            var1 = var2.filter(var0x -> {
                String var1x = var0x.getFileName().toString().toLowerCase(Locale.ROOT);
                return var1x.endsWith(".jar") && var1x.contains("sgcraft");
            }).sorted().toList();
        } catch (Exception var21) {
            StargateNox.LOGGER.warn("Stargate Nox: could not look through the mods folder for SGCraft", var21);
            return;
        }

        for (Path var3 : var1) {
            try (ZipFile var4 = new ZipFile(var3.toFile())) {
                for (JsgLook var8 : JsgLook.values()) {
                    if (var8.sgcraftTexture != null && !PICTURES.containsKey(var8)) {
                        ZipEntry var9 = var4.getEntry("assets/sgcraft/textures/tileentity/" + var8.sgcraftTexture);
                        if (var9 != null && var9.getSize() <= 33554432L) {
                            BufferedImage var10;
                            try (InputStream var11 = var4.getInputStream(var9)) {
                                var10 = ImageIO.read(var11);
                            }

                            if (var10 != null) {
                                int var27 = var10.getWidth();
                                int var12 = var10.getHeight();
                                PICTURES.put(var8, new JsgLookTextures.Picture(var27, var12, var10.getRGB(0, 0, var27, var12, null, 0, var27)));
                                StargateNox.LOGGER
                                    .info("Stargate Nox: {} gate ring read from {} ({}x{})", new Object[]{var8.displayName, var3.getFileName(), var27, var12});
                            }
                        }
                    }
                }
            } catch (Exception var20) {
                StargateNox.LOGGER.warn("Stargate Nox: could not read {}", var3.getFileName(), var20);
            }
        }

        for (JsgLook var26 : JsgLook.values()) {
            if (var26.sgcraftTexture != null && !PICTURES.containsKey(var26)) {
                StargateNox.LOGGER
                    .info(
                        "Stargate Nox: no SGCraft jar with {} in the mods folder; the JSG {} gate will look like JSG's plain Milky Way gate",
                        var26.sgcraftTexture,
                        var26.displayName
                    );
            }
        }
    }

    private static void onClientTick(ClientTickEvent var0) {
        if (var0.phase == Phase.END && !broken) {
            try {
                sync();
            } catch (ConcurrentModificationException var2) {
            } catch (Throwable var3) {
                broken = true;
                StargateNox.LOGGER.error("Stargate Nox: could not give JSG the Atlantis and Ori gate textures; those gates will look plain", var3);
            }
        }
    }

    private static void sync() throws ReflectiveOperationException {
        ITextureLoader var0 = JSGApi.JSG_LOADERS_HOLDER.texture();
        if (var0 instanceof TextureLoader) {
            Map<ResourceLocation, Texture> var1 = loaded(var0);
            int var2 = var1.size();
            if (var2 != 0) {
                ResourceLocation var3 = withSuffix(GATERING, JsgLook.ATLANTIS.overlay().suffix());
                if (var2 != lastSize || !var0.isTextureLoaded(var3)) {
                    for (JsgLook var7 : JsgLook.values()) {
                        JsgLookTextures.Picture var8 = PICTURES.get(var7);
                        if (var8 != null) {
                            ResourceLocation var9 = withSuffix(GATERING, var7.overlay().suffix());
                            if (!var0.isTextureLoaded(var9)) {
                                var0.putTexture(var9, new Texture(toNativeImage(var8), var9));
                            }
                        }
                    }

                    ArrayList var15 = new ArrayList();

                    for (BiomeOverlayInstance var19 : BiomeOverlayInstance.values()) {
                        if (!var19.suffix().isEmpty()) {
                            var15.add(var19.suffix());
                        }
                    }

                    for (Entry<ResourceLocation, Texture> var20 : new ArrayList<>(var1.entrySet())) {
                        if (!hasSuffix((ResourceLocation)var20.getKey(), var15)) {
                            for (JsgLook var10 : JsgLook.values()) {
                                if (var10.sgcraftTexture != null) {
                                    ResourceLocation var11 = withSuffix((ResourceLocation)var20.getKey(), var10.overlay().suffix());
                                    if (!var1.containsKey(var11)) {
                                        var0.putTexture(var11, (ITexture)var20.getValue());
                                    }
                                }
                            }
                        }
                    }

                    for (ElementEnum var25 : ElementEnum.values()) {
                        Map var27 = var25.biomeTextureResourceMap;
                        ResourceLocation var28 = (ResourceLocation)var27.get(CoreBiomeOverlays.NORMAL.get());
                        if (var28 != null) {
                            for (JsgLook var14 : JsgLook.values()) {
                                if (var14.sgcraftTexture != null) {
                                    var27.putIfAbsent(var14.overlay(), withSuffix(var28, var14.overlay().suffix()));
                                }
                            }
                        }
                    }

                    lastSize = var1.size();
                }
            }
        }
    }

    private static Map<ResourceLocation, Texture> loaded(ITextureLoader var0) throws ReflectiveOperationException {
        if (loadedField == null) {
            Field var1 = TextureLoader.class.getDeclaredField("LOADED_TEXTURES");
            var1.setAccessible(true);
            loadedField = var1;
        }

        return (Map<ResourceLocation, Texture>)loadedField.get(var0);
    }

    private static ResourceLocation withSuffix(ResourceLocation var0, String var1) {
        String var2 = var0.getPath();
        int var3 = var2.lastIndexOf(47);
        int var4 = var2.indexOf(46, var3 + 1);
        return var4 < 0
            ? new ResourceLocation(var0.getNamespace(), var2 + var1)
            : new ResourceLocation(var0.getNamespace(), var2.substring(0, var4) + var1 + var2.substring(var4));
    }

    private static boolean hasSuffix(ResourceLocation var0, List<String> var1) {
        String var2 = var0.getPath();
        int var3 = var2.lastIndexOf(47);
        int var4 = var2.indexOf(46, var3 + 1);
        String var5 = var4 < 0 ? var2 : var2.substring(0, var4);

        for (String var7 : var1) {
            if (var5.endsWith(var7)) {
                return true;
            }
        }

        return false;
    }

    private static NativeImage toNativeImage(JsgLookTextures.Picture var0) {
        NativeImage var1 = new NativeImage(var0.width, var0.height, false);

        for (int var2 = 0; var2 < var0.height; var2++) {
            for (int var3 = 0; var3 < var0.width; var3++) {
                int var4 = var0.argb[var2 * var0.width + var3];
                var1.setPixelRGBA(var3, var2, var4 & 0xFF000000 | (var4 & 0xFF) << 16 | var4 & 0xFF00 | var4 >> 16 & 0xFF);
            }
        }

        return var1;
    }

    private static record Picture(int width, int height, int[] argb) {
    }
}
