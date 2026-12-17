package net.stargatenox.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.stargatenox.GateType;
import net.stargatenox.StargateNox;
import org.slf4j.Logger;

public final class JsgParts {
    private static final Logger LOG = LogUtils.getLogger();
    private static final int MAX_TEXTURE = 1024;
    private static final float RING_GAIN = 1.25F;
    /** JSG's Milky Way gate is 10.2 blocks across; this mod's gates are 7. */
    static final float JSG_SCALE = 0.6862745F;
    private static volatile Map<GateType, Model> models = Map.of();

    private JsgParts() {
    }

    /** JSG's model for this gate type, or null to draw the mod's own ring. */
    @Nullable
    public static Model get(GateType type) {
        return models.get(type);
    }

    public static void register(RegisterClientReloadListenersEvent var0) {
        var0.registerReloadListener(new JsgParts.Loader());
    }

    @Nullable
    private static Mesh readObj(ResourceManager var0, String var1) throws IOException {
        Optional var2 = var0.getResource(new ResourceLocation("jsg", var1));
        if (var2.isEmpty()) {
            return null;
        } else {
            Floats var3 = new Floats();
            Floats var4 = new Floats();
            Floats var5 = new Floats();
            Floats var6 = new Floats();
            Floats var7 = new Floats();
            Floats var8 = new Floats();
            boolean[] var9 = new boolean[256];
            int var10 = 0;

            String var11;
            try (BufferedReader var12 = new BufferedReader(new InputStreamReader(((Resource)var2.get()).open(), StandardCharsets.UTF_8))) {
                while ((var11 = var12.readLine()) != null) {
                    var11 = var11.trim();
                    if (var11.startsWith("v ")) {
                        String[] var31 = var11.split("\\s+");
                        var3.add(Float.parseFloat(var31[1]), Float.parseFloat(var31[2]), Float.parseFloat(var31[3]));
                    } else if (var11.startsWith("vt ")) {
                        String[] var30 = var11.split("\\s+");
                        var4.add(Float.parseFloat(var30[1]), var30.length > 2 ? Float.parseFloat(var30[2]) : 0.0F);
                    } else if (var11.startsWith("vn ")) {
                        String[] var29 = var11.split("\\s+");
                        var5.add(Float.parseFloat(var29[1]), Float.parseFloat(var29[2]), Float.parseFloat(var29[3]));
                    } else if (var11.startsWith("f ")) {
                        String[] var13 = var11.split("\\s+");
                        int var14 = var13.length - 1;
                        int[][] var15 = new int[var14][];

                        for (int var16 = 0; var16 < var14; var16++) {
                            var15[var16] = corner(var13[var16 + 1], var3.size / 3, var4.size / 2, var5.size / 3);
                        }

                        for (int var32 = 1; var32 + 1 < var14; var32++) {
                            int[][] var17 = new int[][]{var15[0], var15[var32], var15[var32 + 1]};
                            float var18 = 0.0F;
                            float[] var19 = faceNormal(var3, var17);

                            for (int[] var23 : var17) {
                                var6.add(var3.data[var23[0] * 3], var3.data[var23[0] * 3 + 1], var3.data[var23[0] * 3 + 2]);
                                float var24 = var23[1] >= 0 ? var4.data[var23[1] * 2] : 0.0F;
                                float var25 = var23[1] >= 0 ? var4.data[var23[1] * 2 + 1] : 0.0F;
                                var7.add(var24, 1.0F - var25);
                                var18 += var24;
                                if (var23[2] >= 0) {
                                    var8.add(var5.data[var23[2] * 3], var5.data[var23[2] * 3 + 1], var5.data[var23[2] * 3 + 2]);
                                } else {
                                    var8.add(var19[0], var19[1], var19[2]);
                                }
                            }

                            if (var10 == var9.length) {
                                var9 = Arrays.copyOf(var9, var10 * 2);
                            }

                            var9[var10++] = var18 / 3.0F > 0.5F;
                        }
                    }
                }
            }

            return new Mesh(var6.trim(), var7.trim(), var8.trim(), Arrays.copyOf(var9, var10));
        }
    }

    private static int[] corner(String var0, int var1, int var2, int var3) {
        String[] var4 = var0.split("/", -1);
        int var5 = index(var4[0], var1);
        int var6 = var4.length > 1 && !var4[1].isEmpty() ? index(var4[1], var2) : -1;
        int var7 = var4.length > 2 && !var4[2].isEmpty() ? index(var4[2], var3) : -1;
        return new int[]{var5, var6, var7};
    }

    private static int index(String var0, int var1) {
        int var2 = Integer.parseInt(var0);
        return var2 < 0 ? var1 + var2 : var2 - 1;
    }

    private static float[] faceNormal(Floats var0, int[][] var1) {
        float[] var2 = new float[3];
        float[] var3 = new float[3];

        for (int var4 = 0; var4 < 3; var4++) {
            var2[var4] = var0.data[var1[1][0] * 3 + var4] - var0.data[var1[0][0] * 3 + var4];
            var3[var4] = var0.data[var1[2][0] * 3 + var4] - var0.data[var1[0][0] * 3 + var4];
        }

        float var8 = var2[1] * var3[2] - var2[2] * var3[1];
        float var5 = var2[2] * var3[0] - var2[0] * var3[2];
        float var6 = var2[0] * var3[1] - var2[1] * var3[0];
        float var7 = (float)Math.sqrt((double)(var8 * var8 + var5 * var5 + var6 * var6));
        return var7 < 1.0E-9F ? new float[]{0.0F, 0.0F, 1.0F} : new float[]{var8 / var7, var5 / var7, var6 / var7};
    }

    @Nullable
    private static NativeImage readImage(ResourceManager var0, float var1, String var2, boolean mossy) throws IOException {
        BufferedImage var3 = mossy ? decode(var0, "jsg", var2 + "_mossy") : null;
        if (var3 == null) {
            var3 = decode(var0, "jsg", var2);
            if (var3 == null) {
                return null;
            }

            BufferedImage var4 = mossy ? decode(var0, "jsg_core", "textures/biome_overlay/mossy") : null;
            if (var4 != null) {
                var3 = overlay(var3, var4);
            }
        }

        int var14 = var3.getWidth();
        int var5 = var3.getHeight();
        int[] var6 = var3.getRGB(0, 0, var14, var5, null, 0, var14);

        while (var14 > MAX_TEXTURE || var5 > MAX_TEXTURE) {
            int var7 = Math.max(1, var14 / 2);
            int var8 = Math.max(1, var5 / 2);
            var6 = halve(var6, var14, var5, var7, var8);
            var14 = var7;
            var5 = var8;
        }

        NativeImage var15 = new NativeImage(var14, var5, false);

        for (int var16 = 0; var16 < var5; var16++) {
            for (int var9 = 0; var9 < var14; var9++) {
                int var10 = var6[var16 * var14 + var9];
                if (var10 >>> 24 == 0) {
                    var10 = 0;
                }

                int var11 = Math.min(255, Math.round((float)(var10 >> 16 & 0xFF) * var1));
                int var12 = Math.min(255, Math.round((float)(var10 >> 8 & 0xFF) * var1));
                int var13 = Math.min(255, Math.round((float)(var10 & 0xFF) * var1));
                var15.setPixelRGBA(var9, var16, var10 & 0xFF000000 | var13 << 16 | var12 << 8 | var11);
            }
        }

        return var15;
    }

    @Nullable
    private static BufferedImage decode(ResourceManager var0, String var1, String var2) throws IOException {
        for (String var6 : new String[]{".png", ".jpg", ".webp"}) {
            Optional var7 = var0.getResource(new ResourceLocation(var1, var2 + var6));
            if (var7.isPresent()) {
                byte[] var8;
                try (InputStream var9 = ((Resource)var7.get()).open()) {
                    var8 = var9.readAllBytes();
                }

                BufferedImage var14 = ".webp".equals(var6) ? decodeWebp(var8) : ImageIO.read(new ByteArrayInputStream(var8));
                if (var14 != null) {
                    return var14;
                }
            }
        }

        return null;
    }

    @Nullable
    private static BufferedImage decodeWebp(byte[] var0) {
        try {
            Class var1 = Class.forName("dev.matrixlab.webp4j.WebPCodec");
            return !(Boolean)var1.getMethod("isAvailable").invoke(null) ? null : (BufferedImage)var1.getMethod("decodeImage", byte[].class).invoke(null, var0);
        } catch (LinkageError | ReflectiveOperationException var2) {
            LOG.warn("Stargate Nox: could not decode a WebP texture from JSG", var2);
            return null;
        }
    }

    private static BufferedImage overlay(BufferedImage var0, BufferedImage var1) {
        int var2 = var0.getWidth();
        int var3 = var0.getHeight();
        int var4 = var1.getWidth();
        int var5 = var1.getHeight();
        int[] var6 = var0.getRGB(0, 0, var2, var3, null, 0, var2);
        int[] var7 = var1.getRGB(0, 0, var4, var5, null, 0, var4);

        for (int var8 = 0; var8 < var3; var8++) {
            for (int var9 = 0; var9 < var2; var9++) {
                int var10 = var8 * var2 + var9;
                var6[var10] = var6[var10] >>> 24 == 0 ? 0 : over(var6[var10], var7[var8 % var5 * var4 + var9 % var4]);
            }
        }

        BufferedImage var11 = new BufferedImage(var2, var3, 2);
        var11.setRGB(0, 0, var2, var3, var6, 0, var2);
        return var11;
    }

    private static int over(int var0, int var1) {
        float var2 = (float)(var1 >>> 24) / 255.0F;
        float var3 = (float)(var0 >>> 24) / 255.0F;
        float var4 = var2 + var3 * (1.0F - var2);
        if (var4 == 0.0F) {
            return 0;
        } else {
            int var5 = (int)(((float)(var1 >> 16 & 0xFF) * var2 + (float)(var0 >> 16 & 0xFF) * var3 * (1.0F - var2)) / var4);
            int var6 = (int)(((float)(var1 >> 8 & 0xFF) * var2 + (float)(var0 >> 8 & 0xFF) * var3 * (1.0F - var2)) / var4);
            int var7 = (int)(((float)(var1 & 0xFF) * var2 + (float)(var0 & 0xFF) * var3 * (1.0F - var2)) / var4);
            return (int)(var4 * 255.0F) << 24 | var5 << 16 | var6 << 8 | var7;
        }
    }

    private static int[] halve(int[] var0, int var1, int var2, int var3, int var4) {
        int[] var5 = new int[var3 * var4];

        for (int var6 = 0; var6 < var4; var6++) {
            for (int var7 = 0; var7 < var3; var7++) {
                int var8 = 0;
                int var9 = 0;
                int var10 = 0;
                int var11 = 0;

                for (int var12 = 0; var12 < 2; var12++) {
                    for (int var13 = 0; var13 < 2; var13++) {
                        int var14 = var0[Math.min(var2 - 1, var6 * 2 + var12) * var1 + Math.min(var1 - 1, var7 * 2 + var13)];
                        var8 += var14 >>> 24;
                        var9 += var14 >> 16 & 0xFF;
                        var10 += var14 >> 8 & 0xFF;
                        var11 += var14 & 0xFF;
                    }
                }

                var5[var6 * var3 + var7] = var8 / 4 << 24 | var9 / 4 << 16 | var10 / 4 << 8 | var11 / 4;
            }
        }

        return var5;
    }

    private static final class Floats {
        float[] data = new float[1024];
        int size;

        void add(float... var1) {
            if (this.size + var1.length > this.data.length) {
                this.data = Arrays.copyOf(this.data, Math.max(this.data.length * 2, this.size + var1.length));
            }

            System.arraycopy(var1, 0, this.data, this.size, var1.length);
            this.size += var1.length;
        }

        float[] trim() {
            return Arrays.copyOf(this.data, this.size);
        }
    }

    /** Pegasus ring glyphs, by the slot JSG puts them in (slot 3 is the point of origin). */
    private static final String[] PEGASUS_SLOTS = {
        "sibbron", "robandus", "bydo", null, "zeo", "aldeni", "recktic", "elenami", "dawnre", "gilltin", "sandovi", "roehi",
        "abrin", "poco_re", "olavii", "hamlinto", "hacemill", "salma", "danami", "zamilloz", "ecrumig", "alura", "lenchan", "avoniv",
        "ramnon", "illume", "aaxel", "arami", "ca_po", "acjesis", "amiwill", "setas", "tahnan", "baselai", "laylox", "once_el"
    };
    private static final int GLYPH_CELL = 256;

    private record Image(ResourceLocation id, NativeImage image) {
    }

    private record Loaded(Map<GateType, Model> models, List<Image> images) {
    }

    /** Reads the models of one gate family; returns null when JSG lacks them. */
    private static final class Reader {
        final ResourceManager rm;
        final List<Image> images = new ArrayList<>();
        final Map<String, Mesh> meshes = new HashMap<>();

        Reader(ResourceManager rm) {
            this.rm = rm;
        }

        @Nullable
        Mesh obj(String path) throws IOException {
            if (meshes.containsKey(path)) {
                return meshes.get(path);
            }
            Mesh m = readObj(rm, path);
            meshes.put(path, m);
            return m;
        }

        @Nullable
        ResourceLocation tex(String name, String path, float gain, boolean mossy) throws IOException {
            NativeImage img = readImage(rm, gain, path, mossy);
            if (img == null) {
                return null;
            }
            ResourceLocation id = StargateNox.id("jsg_runtime/" + name);
            images.add(new Image(id, img));
            return id;
        }

        @Nullable
        ResourceLocation pegasusGlyphs(String name, boolean on) throws IOException {
            String state = on ? "on" : "off";
            NativeImage atlas = new NativeImage(GLYPH_CELL * 6, GLYPH_CELL * 6, true);
            atlas.fillRect(0, 0, atlas.getWidth(), atlas.getHeight(), 0);
            int found = 0;
            for (int slot = 0; slot < PEGASUS_SLOTS.length; slot++) {
                BufferedImage img = PEGASUS_SLOTS[slot] == null
                    ? decode(rm, "jsg", "textures/point_of_origins/jsg/stargate/pegasus/default/" + (on ? "stargate" : "stargate_off"))
                    : decode(rm, "jsg", "textures/tesr/pegasus/symbols/" + state + "/" + PEGASUS_SLOTS[slot]);
                if (img == null) {
                    continue;
                }
                found++;
                int[] px = scaled(img, GLYPH_CELL);
                int ox = (slot % 6) * GLYPH_CELL;
                int oy = (slot / 6) * GLYPH_CELL;
                for (int y = 0; y < GLYPH_CELL; y++) {
                    for (int x = 0; x < GLYPH_CELL; x++) {
                        int c = px[y * GLYPH_CELL + x];
                        if (c >>> 24 == 0) {
                            c = 0;
                        }

                        atlas.setPixelRGBA(ox + x, oy + y, c & 0xFF00FF00 | (c & 0xFF) << 16 | (c >> 16 & 0xFF));
                    }
                }
            }
            if (found < 30) {
                atlas.close();
                return null;
            }
            ResourceLocation id = StargateNox.id("jsg_runtime/" + name);
            images.add(new Image(id, atlas));
            return id;
        }

        void dropImages() {
            for (Image i : images) {
                i.image().close();
            }
            images.clear();
        }
    }

    private static int[] scaled(BufferedImage img, int size) {
        int w = img.getWidth();
        int h = img.getHeight();
        int[] px = img.getRGB(0, 0, w, h, null, 0, w);
        while (w > size || h > size) {
            int nw = Math.max(size, w / 2);
            int nh = Math.max(size, h / 2);
            px = halve(px, w, h, nw, nh);
            w = nw;
            h = nh;
        }
        if (w == size && h == size) {
            return px;
        }
        int[] out = new int[size * size];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                out[y * size + x] = px[(y * h / size) * w + x * w / size];
            }
        }
        return out;
    }

    @Nullable
    private static Model milkyWay(Reader r, boolean mossy) throws IOException {
        String m = "models/tesr/milkyway/";
        Mesh gate = r.obj(m + "gate.obj");
        Mesh ring = r.obj(m + "ring.obj");
        Mesh frame = r.obj(m + "chevron_frame.obj");
        Mesh back = r.obj(m + "chevron_back.obj");
        Mesh moving = r.obj(m + "chevron_moving.obj");
        Mesh lamp = r.obj(m + "chevron_light.obj");
        if (gate == null || ring == null || frame == null || back == null || moving == null || lamp == null) {
            return null;
        }
        Mesh origin = r.obj("models/point_of_origins/stargate/milkyway/default/stargate.obj");
        if (origin == null) {
            origin = r.obj("models/point_of_origins/jsg/stargate/milkyway/default/stargate.obj");
        }
        String t = "textures/tesr/milkyway/";
        String p = mossy ? "nox_" : "mw_";
        ResourceLocation stone = r.tex(p + "gatering", t + "gatering", RING_GAIN, mossy);
        ResourceLocation chevron = r.tex(p + "chevron", t + "chevron", RING_GAIN, mossy);
        ResourceLocation on = r.tex(p + "chevron_light", t + "chevron_light", 1.0F, mossy);
        ResourceLocation off = r.tex(p + "chevron_light_off", t + "chevron_light_off", 1.0F, mossy);
        if (stone == null || chevron == null || on == null || off == null) {
            return null;
        }
        return new Model(Kind.CLASSIC, JSG_SCALE, gate, ring, origin, frame, back, moving, null, lamp, List.of(),
            stone, stone, stone, chevron, on, off, null, null);
    }

    @Nullable
    private static Model movie(Reader r) throws IOException {
        String m = "models/tesr/movie/";
        Mesh gate = r.obj(m + "gate.obj");
        Mesh ring = r.obj(m + "ring.obj");
        Mesh frame = r.obj(m + "chevron_frame.obj");
        Mesh back = r.obj(m + "chevron_back.obj");
        Mesh moving = r.obj(m + "chevron_moving.obj");
        Mesh top = r.obj(m + "chevron_moving_top.obj");
        Mesh lamp = r.obj(m + "chevron_light.obj");
        if (gate == null || ring == null || frame == null || back == null || moving == null || lamp == null) {
            return null;
        }
        String t = "textures/tesr/movie/";
        ResourceLocation body = r.tex("movie_gate", t + "gate", 1.15F, false);
        ResourceLocation band = r.tex("movie_ring", t + "ring", 1.15F, false);
        ResourceLocation chevron = r.tex("movie_chevron", t + "chevron", 1.15F, false);
        if (body == null || band == null || chevron == null) {
            return null;
        }
        return new Model(Kind.MOVIE, 3.5F / 5.04F, gate, ring, null, frame, back, moving, top, lamp, List.of(),
            body, band, chevron, chevron, chevron, chevron, null, null);
    }

    @Nullable
    private static Model pegasus(Reader r) throws IOException {
        Mesh gate = r.obj("models/tesr/pegasus/gate.obj");
        Mesh ring = r.obj("models/tesr/pegasus/ring_atlantis.obj");
        Mesh frame = r.obj("models/tesr/pegasus/chevron_frame.obj");
        Mesh back = r.obj("models/tesr/pegasus/chevron_back.obj");
        Mesh moving = r.obj("models/tesr/milkyway/chevron_moving.obj");
        Mesh lamp = r.obj("models/tesr/milkyway/chevron_light.obj");
        if (gate == null || ring == null || frame == null || back == null || moving == null || lamp == null) {
            return null;
        }
        String t = "textures/tesr/pegasus/";
        ResourceLocation stone = r.tex("pegasus_gatering", t + "gatering", RING_GAIN, false);
        ResourceLocation chevron = r.tex("pegasus_chevron", t + "chevron", RING_GAIN, false);
        ResourceLocation on = r.tex("pegasus_chevron_light", t + "chevron_light", 1.0F, false);
        ResourceLocation off = r.tex("pegasus_chevron_light_off", t + "chevron_light_off", 1.0F, false);
        ResourceLocation glyphsOn = r.pegasusGlyphs("pegasus_glyphs_on", true);
        ResourceLocation glyphsOff = r.pegasusGlyphs("pegasus_glyphs_off", false);
        if (stone == null || chevron == null || on == null || off == null) {
            return null;
        }
        return new Model(Kind.PEGASUS, JSG_SCALE, gate, ring, null, frame, back, moving, null, lamp, List.of(),
            stone, stone, stone, chevron, on, off, glyphsOn, glyphsOff);
    }

    @Nullable
    private static Model universe(Reader r) throws IOException {
        String m = "models/tesr/universe/";
        Mesh gate = r.obj(m + "universe_gate.obj");
        Mesh chevron = r.obj(m + "universe_chevron.obj");
        if (gate == null || chevron == null) {
            return null;
        }
        List<Mesh> symbols = new ArrayList<>();
        for (int i = 1; i <= 40; i++) {
            Mesh s = r.obj(m + String.format(Locale.ROOT, "%02d.obj", i));
            if (s != null) {
                symbols.add(s);
            }
        }
        String t = "textures/tesr/universe/";
        ResourceLocation body = r.tex("universe_gate", t + "universe_gate", 1.2F, false);
        ResourceLocation chev = r.tex("universe_chevron", t + "universe_chevron", 1.2F, false);
        ResourceLocation on = r.tex("universe_chevron_light", t + "universe_chevron_light", 1.0F, false);
        ResourceLocation off = r.tex("universe_chevron_light_off", t + "universe_chevron_light_off", 1.0F, false);
        if (body == null || chev == null || on == null || off == null) {
            return null;
        }
        return new Model(Kind.UNIVERSE, 3.5F / 4.35F, gate, null, null, null, null, chevron, null, null, symbols,
            body, body, body, chev, on, off, null, null);
    }

    /** JSG's Tollan gate: a slim ring without symbols, with nine slim chevrons and their light plates. */
    @Nullable
    private static Model tollan(Reader r) throws IOException {
        String m = "models/tesr/tollan/";
        Mesh gate = r.obj(m + "gate.obj");
        Mesh chevron = r.obj(m + "chevron.obj");
        Mesh lamp = r.obj(m + "chevron_light.obj");
        if (gate == null || chevron == null || lamp == null) {
            return null;
        }
        // JSG draws the unlit plates from the gate's texture and the lit ones from chevron_on
        String t = "textures/tesr/tollan/";
        ResourceLocation body = r.tex("tollan_gate", t + "gate", 1.1F, false);
        ResourceLocation on = r.tex("tollan_chevron_on", t + "chevron_on", 1.0F, false);
        if (body == null || on == null) {
            return null;
        }
        return new Model(Kind.TOLLAN, JSG_SCALE, gate, null, null, null, null, chevron, null, lamp, List.of(),
            body, body, body, body, on, body, null, null);
    }

    private static final class Loader extends SimplePreparableReloadListener<Loaded> {
        @Nullable
        @Override
        protected Loaded prepare(ResourceManager rm, ProfilerFiller profiler) {
            Map<GateType, Model> models = new EnumMap<>(GateType.class);
            List<Image> images = new ArrayList<>();
            boolean any = false;
            if (Boolean.getBoolean("sgn.ownRings")) {
                LOG.info("Stargate Nox: sgn.ownRings is set, so the gates use their own rings");
                return null;
            }

            for (GateType type : GateType.values()) {
                Reader r = new Reader(rm);
                r.meshes.putAll(shared);
                try {
                    Model model = switch (type) {
                        case NOX -> milkyWay(r, true);
                        case MILKY_WAY -> milkyWay(r, false);
                        case MOVIE -> movie(r);
                        case PEGASUS -> pegasus(r);
                        case UNIVERSE -> universe(r);
                        case TOLLAN -> tollan(r);
                        default -> null;
                    };
                    if (model != null) {
                        models.put(type, model);
                        images.addAll(r.images);
                        any = true;
                    } else {
                        r.dropImages();
                    }
                    shared.putAll(r.meshes);
                } catch (Exception | OutOfMemoryError ex) {
                    r.dropImages();
                    LOG.warn("Stargate Nox: could not read JSG's {} gate, so it uses its own ring", type.displayName(), ex);
                }
            }
            shared.clear();
            if (!any) {
                LOG.info("Stargate Nox: JSG is not installed, so the gates use their own rings");
                return null;
            }
            LOG.info("Stargate Nox: gates drawn with JSG's models: {}", models.keySet());
            return new Loaded(models, images);
        }

        private final Map<String, Mesh> shared = new HashMap<>();

        @Override
        protected void apply(@Nullable Loaded loaded, ResourceManager rm, ProfilerFiller profiler) {
            if (loaded == null) {
                JsgParts.models = Map.of();
                return;
            }
            TextureManager tm = Minecraft.getInstance().getTextureManager();
            for (Image i : loaded.images()) {
                tm.register(i.id(), new DynamicTexture(i.image()));
            }
            JsgParts.models = loaded.models();
        }
    }

    public static final class Mesh {
        final float[] pos;
        final float[] uv;
        final float[] nrm;
        final boolean[] lightFace;

        Mesh(float[] var1, float[] var2, float[] var3, boolean[] var4) {
            this.pos = var1;
            this.uv = var2;
            this.nrm = var3;
            this.lightFace = var4;
        }

        int triangles() {
            return this.lightFace.length;
        }
    }

    public enum Kind {
        CLASSIC,
        MOVIE,
        PEGASUS,
        UNIVERSE,
        TOLLAN
    }

    /** One gate family from JSG, with the textures this mod registered for it. */
    public record Model(
        Kind kind,
        float scale,
        Mesh gate,
        @Nullable Mesh ring,
        @Nullable Mesh origin,
        @Nullable Mesh chevronFrame,
        @Nullable Mesh chevronBack,
        Mesh chevronMoving,
        @Nullable Mesh chevronMovingTop,
        @Nullable Mesh chevronLight,
        List<Mesh> symbols,
        ResourceLocation gateTex,
        ResourceLocation ringTex,
        ResourceLocation frameTex,
        ResourceLocation chevronTex,
        ResourceLocation lightOnTex,
        ResourceLocation lightOffTex,
        @Nullable ResourceLocation glyphsOnTex,
        @Nullable ResourceLocation glyphsOffTex
    ) {
    }
}
