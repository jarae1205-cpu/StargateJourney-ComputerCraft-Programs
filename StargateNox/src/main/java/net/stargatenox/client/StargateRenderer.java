package net.stargatenox.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.stargatenox.GateGeometry;
import net.stargatenox.GateType;
import net.stargatenox.StargateBlockEntity;
import net.stargatenox.StargateNox;

public class StargateRenderer implements BlockEntityRenderer<StargateBlockEntity> {
    static final ResourceLocation STONE = StargateNox.id("textures/block/gate_stone.png");
    static final ResourceLocation GLYPH_TEX = StargateNox.id("textures/entity/gate_glyphs.png");
    static final ResourceLocation WHITE = StargateNox.id("textures/entity/white.png");
    private static final int SEG = 117;
    private static final float Z_GLYPH = 0.24F;
    private static final float Z_LIP = 0.27F;
    private static final int FULL = 15728880;
    private static final int[] NEUTRAL = new int[]{255, 255, 255};
    static final ResourceLocation NOX_BODY = StargateNox.id("textures/block/gate_nox.png");
    static final ResourceLocation NOX_BAND = StargateNox.id("textures/entity/gate_nox_outer.png");
    static final ResourceLocation PLAIN_BAND = StargateNox.id("textures/entity/gate_band.png");
    private static final StargateRenderer.JsgLook JSG_NOX = new StargateRenderer.JsgLook(
        NOX_BODY,
        NOX_BAND,
        NEUTRAL,
        NEUTRAL,
        new int[]{168, 178, 156},
        new int[]{62, 74, 56},
        new int[]{196, 210, 186},
        new int[]{228, 255, 216},
        new int[]{64, 76, 60},
        new int[]{70, 150, 80},
        true, 39, 0
    );
    /** Grey slate, orange chevrons: the gate from the show. */
    private static final StargateRenderer.JsgLook LOOK_MILKY_WAY = new StargateRenderer.JsgLook(
        STONE, PLAIN_BAND,
        new int[]{170, 172, 178}, new int[]{150, 152, 160}, new int[]{132, 134, 142},
        new int[]{128, 120, 112}, new int[]{176, 178, 186},
        new int[]{255, 132, 36}, new int[]{122, 74, 52}, new int[]{255, 110, 20},
        true, 39, 0
    );
    /** Darker, warmer stone with amber chevrons: the gate from the film. */
    private static final StargateRenderer.JsgLook LOOK_MOVIE = new StargateRenderer.JsgLook(
        STONE, PLAIN_BAND,
        new int[]{150, 132, 110}, new int[]{128, 112, 94}, new int[]{112, 98, 82},
        new int[]{136, 116, 88}, new int[]{150, 130, 104},
        new int[]{255, 178, 70}, new int[]{96, 76, 56}, new int[]{255, 150, 40},
        true, 39, 0
    );
    /** Pale blue-grey ring, blue lights, glyphs that light up in place. */
    private static final StargateRenderer.JsgLook LOOK_PEGASUS = new StargateRenderer.JsgLook(
        STONE, PLAIN_BAND,
        new int[]{150, 168, 192}, new int[]{140, 160, 186}, new int[]{122, 140, 166},
        new int[]{124, 142, 170}, new int[]{86, 112, 150},
        new int[]{130, 210, 255}, new int[]{62, 82, 112}, new int[]{70, 170, 255},
        true, 36, 0
    );
    /** Black segmented ring with pale blue-white lights. */
    private static final StargateRenderer.JsgLook LOOK_ORI = new StargateRenderer.JsgLook(
        STONE, PLAIN_BAND,
        new int[]{58, 56, 64}, new int[]{50, 48, 56}, new int[]{60, 58, 66},
        new int[]{70, 68, 78}, new int[]{96, 104, 130},
        new int[]{214, 232, 255}, new int[]{64, 68, 84}, new int[]{150, 200, 255},
        false, 39, 36
    );
    /** Dark grey ring that turns as a whole, with nine white triangle lights. */
    private static final StargateRenderer.JsgLook LOOK_UNIVERSE = new StargateRenderer.JsgLook(
        STONE, PLAIN_BAND,
        new int[]{84, 86, 90}, new int[]{74, 76, 80}, new int[]{70, 72, 76},
        new int[]{92, 94, 98}, new int[]{150, 152, 156},
        new int[]{255, 255, 255}, new int[]{96, 98, 104}, new int[]{226, 236, 255},
        false, 36, 9
    );
    /**
     * The cartoon gate from Stargate Infinity: pale blue-grey, flat colours, black glyphs, dark
     * chevrons that light lime-yellow. Ink outlines are drawn over it by drawInk.
     */
    private static final StargateRenderer.JsgLook LOOK_INFINITY = new StargateRenderer.JsgLook(
        WHITE, WHITE,
        new int[]{222, 230, 242}, new int[]{198, 208, 226}, new int[]{214, 222, 238},
        new int[]{52, 58, 70}, new int[]{236, 240, 246},
        new int[]{214, 242, 60}, new int[]{40, 44, 54}, new int[]{247, 255, 176},
        false, 39, 0
    );
    static final ResourceLocation GLYPH_INK = StargateNox.id("textures/entity/gate_glyphs_ink.png");
    private static final int[] INK = new int[]{20, 22, 30};
    /** The Tollan gate drawn by this mod: slim pale silver ring, pale blue lights. */
    private static final int[] TOLLAN_METAL = new int[]{208, 214, 224};
    private static final int[] TOLLAN_FACE = new int[]{178, 186, 198};
    private static final int[] TOLLAN_CHEVRON = new int[]{196, 202, 212};
    private static final int[] TOLLAN_ON = new int[]{143, 214, 255};
    private static final int[] TOLLAN_OFF = new int[]{92, 104, 120};
    private static final int[] TOLLAN_GLOW = new int[]{200, 240, 255};
    /** The Tollan ring's radii, from JSG's Tollan gate (4.19, 4.29, 4.71, 4.97, 5.05) at this mod's size. */
    private static final double TR_IN = 2.876;
    private static final double TR_LIP = 2.944;
    private static final double TR_FACE = 3.232;
    private static final double TR_RIM = 3.41;
    private static final double TR_OUT = 3.466;
    private static final double TOLLAN_DEPTH = 0.15;
    private static final float R_TEETH = 3.34F;
    private static final int TEETH = 78;
    private static final ResourceLocation VINE = new ResourceLocation("minecraft", "textures/block/vine.png");
    private static final int[] VINE_TINT = new int[]{84, 150, 58};
    private static final double[][] VINE_PATCHES = new double[][]{{98.0, 124.0}, {18.0, 44.0}, {214.0, 244.0}, {294.0, 322.0}, {176.0, 204.0}};
    private static final double[][] VINE_STRANDS = new double[][]{
        {70.0, 0.9, 0.42},
        {104.0, 1.0, 0.38},
        {121.0, 0.8, 0.4},
        {14.0, 1.8, 0.45},
        {168.0, 1.5, 0.42},
        {155.0, 1.1, 0.36},
        {31.0, 1.2, 0.4},
        {-14.0, 1.3, 0.4},
        {194.0, 1.4, 0.44}
    };
    private static final float JSG_SCALE = 0.6862745F;
    private static final double JSG_FRONT = 0.23882353591918945;
    private static final double JSG_BAND_IN = 3.1705883216857913;
    private static final double JSG_CHEVRON_TRAVEL = 0.16;
    private static final double[][] STREAKS = makeStreaks(330);
    private static final StargateRenderer.Pal NOX_SILVER = new StargateRenderer.Pal(new int[]{206, 218, 238}, new int[]{112, 132, 170});
    private static final StargateRenderer.Pal CLASSIC_BLUE = new StargateRenderer.Pal(new int[]{150, 196, 255}, new int[]{40, 86, 196});
    private static final StargateRenderer.Pal PEGASUS_BLUE = new StargateRenderer.Pal(new int[]{170, 224, 255}, new int[]{36, 120, 210});
    private static final StargateRenderer.Pal ORI_WHITE = new StargateRenderer.Pal(new int[]{236, 240, 255}, new int[]{140, 156, 214});
    private static final StargateRenderer.Pal UNIVERSE_BLUE = new StargateRenderer.Pal(new int[]{176, 200, 240}, new int[]{60, 82, 150});
    private static final StargateRenderer.Pal TOLLAN_BLUE = new StargateRenderer.Pal(new int[]{196, 228, 255}, new int[]{52, 120, 214});
    /** Stargate Infinity's whirlpool: white in the middle, pale blue at the rim, with ink spirals. */
    private static final StargateRenderer.Pal INFINITY_WHITE = new StargateRenderer.Pal(new int[]{246, 249, 253}, new int[]{170, 202, 236});
    private static final int[] INFINITY_SPIRAL = new int[]{34, 46, 84};
    static final ResourceLocation IRIS_TEX = StargateNox.id("textures/entity/iris.png");
    private static final int BLADES = 20;

    public StargateRenderer(Context ctx) {
    }

    public boolean shouldRenderOffScreen(StargateBlockEntity be) {
        return true;
    }

    public int getViewDistance() {
        return 160;
    }

    public void render(StargateBlockEntity be, float partialTick, PoseStack ps, MultiBufferSource buf, int packedLight, int overlay) {
        Level level = be.getLevel();
        if (level != null) {
            GateType type = be.type();
            float s = type.scale;
            double now = (double)((float)level.getGameTime() + partialTick);
            double e = now - (double)be.stateStart;
            int light = LevelRenderer.getLightColor(level, be.getBlockPos().above((int)(3.0F * s)));
            ps.pushPose();
            ps.translate(0.5, 3.5 * (double)s, 0.5);
            ps.mulPose(Axis.YP.rotationDegrees(-be.facing().toYRot()));
            ps.scale(s, s, s);

            double ringAngle = switch (be.state) {
                case DIALING -> GateGeometry.ringAngle(be.seq, be.startGlyph, e);
                case OPENING, OPEN, CLOSING -> be.outgoing ? GateGeometry.ringAngle(be.seq, be.startGlyph, 252.0) : (double)be.restGlyph * 0.16110731556870733;
                default -> (double)be.restGlyph * 0.16110731556870733;
            };
            StargateRenderer.ChevronState cs = chevronState(be, e);
            boolean[] slots = type.lightRunsRound() ? runningLights(be, e) : null;
            double turn = 0.0;
            if (type.wholeGateTurns()) {
                turn = wholeGateTurn(be, e);
                ringAngle = 0.0;
            } else if (type.lightRunsRound() || type.stillRing()) {
                ringAngle = 0.0;
            }

            // the Tollan gate has no symbols: the chevron being encoded warms up instead
            double[] warm = type.stillRing() ? warming(be, e) : null;

            JsgParts.Model jsg = JsgParts.get(type);
            ps.pushPose();
            if (turn != 0.0) {
                ps.mulPose(Axis.ZP.rotation((float)turn));
            }

            if (jsg != null) {
                drawJsgModelGate(ps, buf, light, ringAngle, cs, jsg, slots, litSymbols(be, e, jsg.symbols().size()), warm);
            } else if (type == GateType.TOLLAN) {
                drawTollanGate(ps.last(), buf, light, cs, warm);
            } else {
                drawJsgGate(ps.last(), buf, light, ringAngle, cs, look(type), slots);
                if (type == GateType.INFINITY) {
                    drawInk(ps.last(), buf.getBuffer(RenderType.entityCutoutNoCull(WHITE)), light, ringAngle);
                }
            }

            if (type == GateType.NOX) {
                if (jsg != null) {
                    drawNoxVines(ps.last(), buf, light, 0.25082353591918943, 3.1705883216857913, true);
                } else {
                    drawNoxVines(ps.last(), buf, light, 0.325000011920929, 2.7800000286102295, false);
                }
            }

            ps.popPose();
            double iris = be.irisAmount(now);
            float hs = type.horizonScale();
            if (hs != 1.0F) {
                ps.scale(hs, hs, 1.0F);
            }

            drawHorizon(be, e, now / 20.0, iris, ps.last(), buf);
            drawIris(be, iris, now / 20.0, ps.last(), buf, light);
            ps.popPose();
        }
    }

    private static double theta(int k) {
        return (Math.PI / 2) - Math.toRadians((double)GateGeometry.CHEVRON_DEG[k]);
    }

    private static StargateRenderer.ChevronState chevronState(StargateBlockEntity be, double e) {
        int locked = 0;
        double engage = 0.0;
        boolean topGlow = false;
        switch (be.state) {
            case DIALING:
            case INCOMING:
                locked = GateGeometry.lockedAt(e);
                if (be.state == StargateBlockEntity.State.DIALING) {
                    int k = (int)Math.floor(e / 36.0);
                    double ph = e - (double)(k * 36);
                    if (k < 7 && ph >= 26.0) {
                        engage = Math.sin(Math.PI * Math.min(1.0, (ph - 26.0) / 10.0));
                        topGlow = ph >= 29.0;
                    }
                }
                break;
            case OPENING:
            case OPEN:
                locked = 7;
                break;
            case CLOSING:
                locked = e < 16.799999999999997 ? 7 : 0;
        }

        boolean[] on = new boolean[GateGeometry.CHEVRON_DEG.length];

        for (int k = 0; k < on.length; k++) {
            on[k] = k < locked || k == 6 && topGlow;
        }

        return new StargateRenderer.ChevronState(on, engage);
    }

    private static int lockedCount(StargateBlockEntity be, double e) {
        return switch (be.state) {
            case DIALING, INCOMING -> GateGeometry.lockedAt(e);
            case OPENING, OPEN -> 7;
            case CLOSING -> e < 16.799999999999997 ? 7 : 0;
            default -> 0;
        };
    }

    private static void vert(
        VertexConsumer vc, Pose p, double x, double y, double z, float u, float v, int r, int g, int b, int a, int light, float nx, float ny, float nz
    ) {
        vc.vertex(p.pose(), (float)x, (float)y, (float)z)
            .color(r, g, b, a)
            .uv(u, v)
            .overlayCoords(OverlayTexture.NO_OVERLAY)
            .uv2(light)
            .normal(p.normal(), nx, ny, nz)
            .endVertex();
    }

    private static int[] sh(int[] tint, int shade) {
        return new int[]{tint[0] * shade / 255, tint[1] * shade / 255, tint[2] * shade / 255};
    }

    private static void flat(
        VertexConsumer vc,
        Pose p,
        double rOut,
        double rIn,
        double a0,
        double a1,
        double z,
        float u0,
        float u1,
        float vOut,
        float vIn,
        int[] c,
        int light,
        float nz
    ) {
        double c0 = Math.cos(a0);
        double s0 = Math.sin(a0);
        double c1 = Math.cos(a1);
        double s1 = Math.sin(a1);
        vert(vc, p, rOut * c0, rOut * s0, z, u0, vOut, c[0], c[1], c[2], 255, light, 0.0F, 0.0F, nz);
        vert(vc, p, rOut * c1, rOut * s1, z, u1, vOut, c[0], c[1], c[2], 255, light, 0.0F, 0.0F, nz);
        vert(vc, p, rIn * c1, rIn * s1, z, u1, vIn, c[0], c[1], c[2], 255, light, 0.0F, 0.0F, nz);
        vert(vc, p, rIn * c0, rIn * s0, z, u0, vIn, c[0], c[1], c[2], 255, light, 0.0F, 0.0F, nz);
    }

    private static void wall(
        VertexConsumer vc, Pose p, double r, double a0, double a1, double z0, double z1, float u0, float u1, float v0, float v1, int[] c, int light, int dir
    ) {
        double c0 = Math.cos(a0);
        double s0 = Math.sin(a0);
        double c1 = Math.cos(a1);
        double s1 = Math.sin(a1);
        vert(vc, p, r * c0, r * s0, z1, u0, v0, c[0], c[1], c[2], 255, light, (float)c0 * (float)dir, (float)s0 * (float)dir, 0.0F);
        vert(vc, p, r * c1, r * s1, z1, u1, v0, c[0], c[1], c[2], 255, light, (float)c1 * (float)dir, (float)s1 * (float)dir, 0.0F);
        vert(vc, p, r * c1, r * s1, z0, u1, v1, c[0], c[1], c[2], 255, light, (float)c1 * (float)dir, (float)s1 * (float)dir, 0.0F);
        vert(vc, p, r * c0, r * s0, z0, u0, v1, c[0], c[1], c[2], 255, light, (float)c0 * (float)dir, (float)s0 * (float)dir, 0.0F);
    }

    private static void cap(VertexConsumer vc, Pose p, double a, double rIn, double rOut, double z0, double z1, int[] c, int light, int dir) {
        double ca = Math.cos(a);
        double sa = Math.sin(a);
        float nx = (float)(-sa * (double)dir);
        float ny = (float)(ca * (double)dir);
        vert(vc, p, rIn * ca, rIn * sa, z0, 0.0F, 0.0F, c[0], c[1], c[2], 255, light, nx, ny, 0.0F);
        vert(vc, p, rOut * ca, rOut * sa, z0, 0.25F, 0.0F, c[0], c[1], c[2], 255, light, nx, ny, 0.0F);
        vert(vc, p, rOut * ca, rOut * sa, z1, 0.25F, 0.25F, c[0], c[1], c[2], 255, light, nx, ny, 0.0F);
        vert(vc, p, rIn * ca, rIn * sa, z1, 0.0F, 0.25F, c[0], c[1], c[2], 255, light, nx, ny, 0.0F);
    }

    private static double[] pt(double theta, double rho, double tau) {
        return new double[]{rho * Math.cos(theta) + tau * Math.sin(theta), rho * Math.sin(theta) - tau * Math.cos(theta)};
    }

    private static void drawOuterBand(Pose p, VertexConsumer vc, int light, int[] tint) {
        for (int s = 0; s < 117; s++) {
            double a0 = (Math.PI * 2) * (double)s / 117.0;
            double a1 = (Math.PI * 2) * (double)(s + 1) / 117.0;
            float tu0 = 1.0F - (float)(s % 3) / 3.0F;
            float tu1 = 1.0F - (float)(s % 3 + 1) / 3.0F;
            flat(vc, p, 3.5, 3.05F, a0, a1, 0.3F, tu0, tu1, 0.0F, 1.0F, tint, light, 1.0F);
        }
    }

    private static void drawOuterBandBack(Pose p, VertexConsumer vc, int light, int[] tint, float rOut) {
        float z = -0.303F;

        for (int s = 0; s < 117; s++) {
            double a0 = (Math.PI * 2) * (double)s / 117.0;
            double a1 = (Math.PI * 2) * (double)(s + 1) / 117.0;
            float tu0 = (float)(s % 3) / 3.0F;
            float tu1 = (float)(s % 3 + 1) / 3.0F;
            flat(vc, p, (double)rOut, 3.05F, a0, a1, (double)z, tu0, tu1, 0.0F, 1.0F, sh(tint, 215), light, -1.0F);
        }
    }

    private static void drawRingBody(Pose p, VertexConsumer vc, int light, int[] tint) {
        drawRingBody(p, vc, light, tint, 3.5F);
    }

    private static void drawRingBody(Pose p, VertexConsumer vc, int light, int[] tint, float rOut) {
        float hd = 0.3F;

        for (int s = 0; s < 117; s++) {
            double a0 = (Math.PI * 2) * (double)s / 117.0;
            double a1 = (Math.PI * 2) * (double)(s + 1) / 117.0;
            float su0 = (float)(s % 8) / 8.0F;
            float su1 = su0 + 0.125F;
            flat(vc, p, (double)rOut, 2.62F, a0, a1, (double)(-hd), su0, su1, 0.0F, 1.0F, sh(tint, 170), light, -1.0F);
            wall(vc, p, (double)rOut, a0, a1, (double)(-hd), (double)hd, su0, su1, 0.0F, 0.6F, sh(tint, 205), light, 1);
            wall(vc, p, 2.62F, a0, a1, (double)(-hd), 0.27F, su0, su1, 0.0F, 0.6F, sh(tint, 175), light, -1);
            flat(vc, p, 2.72F, 2.62F, a0, a1, 0.27F, su0, su1, 0.0F, 0.12F, sh(tint, 230), light, 1.0F);
            wall(vc, p, 3.05F, a0, a1, 0.24F, (double)hd, su0, su1, 0.0F, 0.08F, sh(tint, 140), light, -1);
            wall(vc, p, 2.72F, a0, a1, 0.24F, 0.27F, su0, su1, 0.0F, 0.05F, sh(tint, 150), light, 1);
        }
    }

    private static void drawGlyphTrack(Pose p, VertexConsumer vc, double ringAngle, int light, int[] tint, int count, @Nullable boolean[] only) {
        double w = (Math.PI * 2) / (double)count;
        float cell = 0.125F;
        double z = only == null ? 0.24F : 0.2415F;

        for (int i = 0; i < count; i++) {
            if (only != null && !only[i % only.length]) {
                continue;
            }

            double centre = (Math.PI / 2) - (double)i * w + ringAngle;
            float u0 = (float)(i % 8) * cell;
            float v0 = (float)(i / 8) * cell;

            for (int j = 0; j < 3; j++) {
                double aL = centre + w / 2.0 - (double)j * w / 3.0;
                double aR = aL - w / 3.0;
                float uL = u0 + (float)j * cell / 3.0F;
                float uR = uL + cell / 3.0F;
                flat(vc, p, 3.05F, 2.72F, aL, aR, z, uL, uR, v0, v0 + cell, tint, light, 1.0F);
            }
        }
    }

    private static void drawGlyphTrackBack(Pose p, VertexConsumer vc, double ringAngle, int light, int[] tint, int count) {
        double w = (Math.PI * 2) / (double)count;
        float cell = 0.125F;
        float z = -0.30400002F;
        int[] c = sh(tint, 225);

        for (int i = 0; i < count; i++) {
            double centre = (Math.PI / 2) - (double)i * w + ringAngle;
            float u0 = (float)(i % 8) * cell;
            float v0 = (float)(i / 8) * cell;

            for (int j = 0; j < 3; j++) {
                double aL = centre + w / 2.0 - (double)j * w / 3.0;
                double aR = aL - w / 3.0;
                float uL = u0 + cell - (float)j * cell / 3.0F;
                float uR = uL - cell / 3.0F;
                flat(vc, p, 3.05F, 2.72F, aL, aR, (double)z, uL, uR, v0, v0 + cell, c, light, -1.0F);
            }
        }
    }

    private static StargateRenderer.JsgLook look(GateType type) {
        return switch (type) {
            case MILKY_WAY -> LOOK_MILKY_WAY;
            case MOVIE -> LOOK_MOVIE;
            case PEGASUS -> LOOK_PEGASUS;
            case ORI -> LOOK_ORI;
            case UNIVERSE -> LOOK_UNIVERSE;
            case INFINITY -> LOOK_INFINITY;
            default -> JSG_NOX;
        };
    }

    private static void drawJsgGate(
        Pose p, MultiBufferSource buf, int light, double ringAngle, StargateRenderer.ChevronState cs, StargateRenderer.JsgLook look, @Nullable boolean[] slots
    ) {
        VertexConsumer band = buf.getBuffer(RenderType.entityCutoutNoCull(look.band()));

        for (int s = 0; s < 117; s++) {
            double a0 = (Math.PI * 2) * (double)s / 117.0;
            double a1 = (Math.PI * 2) * (double)(s + 1) / 117.0;
            float tu0 = 1.0F - (float)(s % 3) / 3.0F;
            float tu1 = 1.0F - (float)(s % 3 + 1) / 3.0F;
            flat(band, p, 3.34F, 3.05F, a0, a1, 0.3F, tu0, tu1, 0.0F, 1.0F, look.bandTint(), light, 1.0F);
        }

        drawOuterBandBack(p, band, light, look.bandTint(), 3.34F);
        VertexConsumer body = buf.getBuffer(RenderType.entityCutoutNoCull(look.body()));
        drawRingBody(p, body, light, look.bodyTint(), 3.34F);
        if (look.teeth()) {
            drawTeeth(p, body, light, look.teethTint());
        } else {
            drawRim(p, body, light, look.teethTint());
        }

        for (int k = 0; k < GateGeometry.CHEVRON_DEG.length; k++) {
            drawBuiltInHousing(p, body, theta(k), light, look.housing());
        }

        ResourceLocation glyphTex = look == LOOK_INFINITY ? GLYPH_INK : GLYPH_TEX;
        VertexConsumer glyphs = buf.getBuffer(RenderType.entityCutoutNoCull(glyphTex));
        drawGlyphTrack(p, glyphs, ringAngle, light, look.glyphTint(), look.glyphs(), null);
        drawGlyphTrackBack(p, glyphs, ringAngle, light, look.glyphTint(), look.glyphs());
        if (slots != null) {
            drawGlyphTrack(p, buf.getBuffer(RenderType.entityCutoutNoCull(GLYPH_TEX)), ringAngle, 15728880, look.on(), look.glyphs(), slots);
            drawGlyphTrack(p, buf.getBuffer(RenderType.eyes(GLYPH_TEX)), ringAngle, 15728880, look.glow(), look.glyphs(), slots);
        }

        if (look.seams() > 0) {
            drawSeams(p, buf.getBuffer(RenderType.entityCutoutNoCull(WHITE)), light, look.seams(), sh(look.bodyTint(), 90));
        }

        VertexConsumer lamp = buf.getBuffer(RenderType.entityCutoutNoCull(WHITE));

        for (int k = 0; k < GateGeometry.CHEVRON_DEG.length; k++) {
            drawChevronLights(p, lamp, theta(k), cs.drop(k), 1.0, cs.on[k] ? look.on() : look.off(), cs.on[k] ? 15728880 : light, 0.004);
        }

        if (cs.any()) {
            VertexConsumer glow = buf.getBuffer(RenderType.eyes(WHITE));

            for (int k = 0; k < GateGeometry.CHEVRON_DEG.length; k++) {
                if (cs.on[k]) {
                    drawChevronLights(p, glow, theta(k), cs.drop(k), 1.45, look.glow(), 15728880, 0.03);
                }
            }
        }
    }

    /** A smooth outer lip, for the gates without the Milky Way's teeth. */
    private static void drawRim(Pose p, VertexConsumer vc, int light, int[] tint) {
        double zt = 0.2650000119209289;

        for (int s = 0; s < 117; s++) {
            double a0 = (Math.PI * 2) * (double)s / 117.0;
            double a1 = (Math.PI * 2) * (double)(s + 1) / 117.0;
            float su0 = (float)(s % 8) / 8.0F;
            float su1 = su0 + 0.125F;
            flat(vc, p, 3.5, 3.34F, a0, a1, zt + 0.02, su0, su1, 0.0F, 0.1F, tint, light, 1.0F);
            flat(vc, p, 3.5, 3.34F, a0, a1, -zt - 0.02, su0, su1, 0.0F, 0.1F, sh(tint, 170), light, -1.0F);
            wall(vc, p, 3.5, a0, a1, -zt - 0.02, zt + 0.02, su0, su1, 0.0F, 0.3F, sh(tint, 215), light, 1);
        }
    }

    /** Dark radial joints between the ring's panels. */
    private static void drawSeams(Pose p, VertexConsumer vc, int light, int count, int[] c) {
        double half = 0.012;
        double[][] bands = new double[][]{{3.5, 3.34, 0.29}, {3.34, 3.05, 0.3055}, {3.05, 2.72, 0.2455}};

        for (int i = 0; i < count; i++) {
            double a = (Math.PI / 2) - (Math.PI * 2) * ((double)i + 0.5) / (double)count;

            for (double[] b : bands) {
                for (int side = -1; side <= 1; side += 2) {
                    double z = (double)side * (side > 0 ? b[2] : 0.3095);
                    double[][] q = new double[][]{pt(a, b[0], -half), pt(a, b[0], half), pt(a, b[1], half), pt(a, b[1], -half)};

                    for (int n = 0; n < 4; n++) {
                        int idx = side > 0 ? n : 3 - n;
                        vert(vc, p, q[idx][0], q[idx][1], z, 0.5F, 0.5F, c[0], c[1], c[2], 255, light, 0.0F, 0.0F, (float)side);
                    }
                }
            }
        }
    }

    /**
     * The Pegasus gate's ring does not turn: a light runs round the glyphs to each chevron instead.
     * Slot j sits under the clockwise angle 10 * j from the top.
     */
    private static boolean[] runningLights(StargateBlockEntity be, double e) {
        boolean[] lit = new boolean[36];
        int locked = lockedCount(be, e);

        for (int k = 0; k < locked && k < 7; k++) {
            lit[slotOf(k)] = true;
        }

        if (be.state == StargateBlockEntity.State.DIALING && e >= 0.0) {
            int k = (int)Math.floor(e / 36.0);
            double ph = e - (double)(k * 36);
            if (k < 7 && ph < 31.0) {
                int from = k == 0 ? 0 : slotOf(k - 1);
                int to = slotOf(k);
                int dist = Math.floorMod(to - from, 36) + 36;
                int pos = from + (int)Math.round((double)dist * Math.min(1.0, ph / 26.0));
                lit[Math.floorMod(pos, 36)] = true;
            }
        }

        return lit;
    }

    private static int slotOf(int k) {
        return Math.floorMod(Math.round(GateGeometry.CHEVRON_DEG[k] / 10.0F), 36);
    }

    /** The Universe gate turns as a whole while it dials, then turns back as it shuts. */
    private static double wholeGateTurn(StargateBlockEntity be, double e) {
        if (!be.outgoing || be.seq.length < 7) {
            return 0.0;
        }

        double start = (double)be.startGlyph * 0.16110731556870733;
        return switch (be.state) {
            case DIALING -> GateGeometry.ringAngle(be.seq, be.startGlyph, e) - start;
            case OPENING, OPEN -> GateGeometry.ringAngle(be.seq, be.startGlyph, 252.0) - start;
            case CLOSING -> {
                double t = Math.min(1.0, e / 24.0);
                yield (GateGeometry.ringAngle(be.seq, be.startGlyph, 252.0) - start) * (1.0 - t * t * (3.0 - 2.0 * t));
            }
            default -> 0.0;
        };
    }

    /** Which of the Universe gate's symbols are lit: one for each chevron locked so far. */
    @Nullable
    private static boolean[] litSymbols(StargateBlockEntity be, double e, int count) {
        if (count == 0) {
            return null;
        }

        boolean[] lit = new boolean[count];
        int locked = Math.min(lockedCount(be, e), Math.min(7, be.seq.length));

        for (int k = 0; k < locked; k++) {
            lit[Math.floorMod(be.seq[k], count)] = true;
        }

        return lit;
    }

    private static void drawTeeth(Pose p, VertexConsumer vc, int light, int[] tint) {
        double pitch = 0.08055365778435367;
        double half = pitch * 0.29;
        double zt = 0.2650000119209289;

        for (int i = 0; i < 78; i++) {
            double c = (Math.PI / 2) - ((double)i + 0.5) * pitch;
            double a0 = c - half;
            double a1 = c + half;
            flat(vc, p, 3.5, 3.3199999141693115, a0, a1, zt, 0.1F, 0.2F, 0.0F, 0.1F, tint, light, 1.0F);
            flat(vc, p, 3.5, 3.3199999141693115, a0, a1, -zt, 0.1F, 0.2F, 0.0F, 0.1F, sh(tint, 170), light, -1.0F);
            wall(vc, p, 3.5, a0, a1, -zt, zt, 0.3F, 0.4F, 0.0F, 0.3F, sh(tint, 215), light, 1);
            cap(vc, p, a0, 3.3199999141693115, 3.5, -zt, zt, sh(tint, 150), light, -1);
            cap(vc, p, a1, 3.3199999141693115, 3.5, -zt, zt, sh(tint, 150), light, 1);
        }
    }

    private static void drawBuiltInHousing(Pose p, VertexConsumer vc, double th, int light, int[] front) {
        double ro = 3.56;
        double ri = 2.99;
        double zf = 0.35000001192092894;
        double zb = -0.35000001192092894;
        double[][] q = new double[][]{pt(th, ro, -0.4), pt(th, ro, 0.4), pt(th, ri, 0.25), pt(th, ri, -0.25)};
        int[] back = sh(front, 205);
        int[] side = sh(front, 225);

        for (int i = 0; i < 4; i++) {
            vert(
                vc,
                p,
                q[i][0],
                q[i][1],
                zf,
                i != 0 && i != 3 ? 0.85F : 0.55F,
                i < 2 ? 0.55F : 0.85F,
                front[0],
                front[1],
                front[2],
                255,
                light,
                0.0F,
                0.0F,
                1.0F
            );
        }

        for (int i = 3; i >= 0; i--) {
            vert(vc, p, q[i][0], q[i][1], zb, i != 0 && i != 3 ? 0.85F : 0.55F, i < 2 ? 0.55F : 0.85F, back[0], back[1], back[2], 255, light, 0.0F, 0.0F, -1.0F);
        }

        for (int i = 0; i < 4; i++) {
            double[] a = q[i];
            double[] b = q[(i + 1) % 4];
            double nx = b[1] - a[1];
            double ny = -(b[0] - a[0]);
            double len = Math.hypot(nx, ny);
            float fx = (float)(nx / len);
            float fy = (float)(ny / len);
            vert(vc, p, a[0], a[1], zf, 0.0F, 0.0F, side[0], side[1], side[2], 255, light, fx, fy, 0.0F);
            vert(vc, p, b[0], b[1], zf, 0.3F, 0.0F, side[0], side[1], side[2], 255, light, fx, fy, 0.0F);
            vert(vc, p, b[0], b[1], zb, 0.3F, 0.2F, side[0], side[1], side[2], 255, light, fx, fy, 0.0F);
            vert(vc, p, a[0], a[1], zb, 0.0F, 0.2F, side[0], side[1], side[2], 255, light, fx, fy, 0.0F);
        }
    }

    private static void drawChevronLights(Pose p, VertexConsumer vc, double th, double drop, double grow, int[] c, int light, double lift) {
        double g = grow - 1.0;
        double vo = 3.52 - drop + 0.03 * g;
        double vi = 3.17 - drop - 0.05 * g;
        double wo = 0.17 * grow;
        double wi = 0.035 * grow;
        double rise = drop * 0.4;
        double so = 3.3 + rise + 0.03 * g;
        double si = 3.05 + rise - 0.03 * g;
        double sIn = 0.22 - 0.02 * g;
        double sOut = 0.33 + 0.03 * g;
        double[][][] quads = new double[][][]{
            {pt(th, vo, -wo), pt(th, vo, wo), pt(th, vi, wi), pt(th, vi, -wi)},
            {pt(th, so, sIn), pt(th, so, sOut), pt(th, si, sOut - 0.03), pt(th, si, sIn - 0.01)},
            {pt(th, so, -sOut), pt(th, so, -sIn), pt(th, si, -sIn + 0.01), pt(th, si, -sOut + 0.03)}
        };
        double zf = 0.35000001192092894 + lift;
        double zb = -0.35000001192092894 - lift;

        for (double[][] q : quads) {
            for (int i = 0; i < 4; i++) {
                vert(vc, p, q[i][0], q[i][1], zf, 0.5F, 0.5F, c[0], c[1], c[2], 255, light, 0.0F, 1.0F, 0.0F);
            }

            for (int i = 3; i >= 0; i--) {
                vert(vc, p, q[i][0], q[i][1], zb, 0.5F, 0.5F, c[0], c[1], c[2], 255, light, 0.0F, 1.0F, 0.0F);
            }
        }
    }

    private static void drawNoxVines(Pose p, MultiBufferSource buf, int light, double depth, double rIn, boolean onStone) {
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(VINE));
        int[] back = sh(VINE_TINT, 200);

        for (int side = -1; side <= 1; side += 2) {
            double z = (double)side * depth;
            int[] c = side > 0 ? VINE_TINT : back;

            for (double[] patch : VINE_PATCHES) {
                double a0 = Math.toRadians(patch[0]);
                double a1 = Math.toRadians(patch[1]);
                int n = Math.max(1, (int)Math.round((patch[1] - patch[0]) / 7.0));

                for (int i = 0; i < n; i++) {
                    double s0 = a0 + (a1 - a0) * (double)i / (double)n;
                    double s1 = a0 + (a1 - a0) * (double)(i + 1) / (double)n;
                    flat(vc, p, 3.54, rIn, s0, s1, z, 0.0F, 1.0F, 0.0F, 1.0F, c, light, (float)side);
                }
            }

            for (double[] s : VINE_STRANDS) {
                double a = Math.toRadians(s[0]);
                double hw = s[2] / 2.0;
                double rr = onStone ? 3.24 : 3.5;
                double x = rr * Math.cos(a);
                double top = rr * Math.sin(a) + 0.08;
                double len = s[1];
                if (Math.abs(x) < 2.819999885559082) {
                    len = Math.min(len, top - Math.sqrt(6.8643994F - x * x) - 0.15);
                }

                if (onStone) {
                    double edge = Math.abs(x) + hw;
                    double rim = 3.46;
                    len = edge >= rim ? 0.0 : Math.min(len * 0.75, top + Math.sqrt(rim * rim - edge * edge));
                }

                if (!(len < 0.2)) {
                    double[][] q = new double[][]{{x - hw, top}, {x + hw, top}, {x + hw, top - len}, {x - hw, top - len}};
                    float[][] uv = new float[][]{{0.0F, 0.0F}, {1.0F, 0.0F}, {1.0F, (float)len}, {0.0F, (float)len}};

                    for (int k = 0; k < 4; k++) {
                        int idx = side > 0 ? k : 3 - k;
                        vert(
                            vc, p, q[idx][0], q[idx][1], z + (double)side * 0.01, uv[idx][0], uv[idx][1], c[0], c[1], c[2], 255, light, 0.0F, 0.0F, (float)side
                        );
                    }
                }
            }
        }
    }

    private static void drawJsgModelGate(
        PoseStack ps,
        MultiBufferSource buf,
        int light,
        double ringAngle,
        StargateRenderer.ChevronState cs,
        JsgParts.Model m,
        @Nullable boolean[] slots,
        @Nullable boolean[] symbols,
        @Nullable double[] warm
    ) {
        ps.pushPose();
        ps.scale(m.scale(), m.scale(), m.scale());
        mesh(buf.getBuffer(RenderType.entityCutoutNoCull(m.gateTex())), ps.last(), m.gate(), light, 0, 255);
        if (m.kind() == JsgParts.Kind.UNIVERSE) {
            drawUniverseParts(ps, buf, light, cs, m, symbols);
            ps.popPose();
            return;
        }

        if (m.kind() == JsgParts.Kind.TOLLAN) {
            drawTollanParts(ps, buf, light, cs, m, warm);
            ps.popPose();
            return;
        }

        if (m.ring() != null) {
            ps.pushPose();
            ps.mulPose(Axis.ZP.rotation((float)ringAngle));
            VertexConsumer ring = buf.getBuffer(RenderType.entityCutoutNoCull(m.ringTex()));
            mesh(ring, ps.last(), m.ring(), light, 0, 255);
            if (m.origin() != null) {
                mesh(ring, ps.last(), m.origin(), light, 0, 255);
            }

            ps.popPose();
        }

        float[] offset = new float[GateGeometry.CHEVRON_DEG.length];

        for (int k = 0; k < offset.length; k++) {
            offset[k] = (float)cs.drop(k);
        }

        VertexConsumer frame = buf.getBuffer(RenderType.entityCutoutNoCull(m.frameTex()));

        for (int k = 0; k < GateGeometry.CHEVRON_DEG.length; k++) {
            ps.pushPose();
            ps.mulPose(Axis.ZP.rotationDegrees((float)(-GateGeometry.CHEVRON_DEG[k])));
            if (m.chevronFrame() != null) {
                mesh(frame, ps.last(), m.chevronFrame(), light, 0, 255);
            }

            if (m.chevronBack() != null) {
                mesh(frame, ps.last(), m.chevronBack(), light, 0, 255);
            }

            ps.popPose();
        }

        if (m.kind() == JsgParts.Kind.MOVIE) {
            drawMovieChevrons(ps, buf, light, cs, m, offset);
        } else {
            VertexConsumer chev = buf.getBuffer(RenderType.entityCutoutNoCull(m.chevronTex()));

            for (int k = 0; k < GateGeometry.CHEVRON_DEG.length; k++) {
                ps.pushPose();
                ps.mulPose(Axis.ZP.rotationDegrees((float)(-GateGeometry.CHEVRON_DEG[k])));
                ps.translate(0.0F, -offset[k], 0.0F);
                mesh(chev, ps.last(), m.chevronMoving(), light, -1, 255);
                ps.popPose();
            }

            for (int pass = 0; pass < 2; pass++) {
                boolean lit = pass == 1;
                if (lit && !cs.any()) {
                    break;
                }

                VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(lit ? m.lightOnTex() : m.lightOffTex()));
                drawJsgLights(ps, vc, m, cs, offset, lit, lit ? 15728880 : light);
            }

            if (cs.any()) {
                drawJsgLights(ps, buf.getBuffer(RenderType.eyes(m.lightOnTex())), m, cs, offset, true, 15728880);
            }
        }

        if (m.kind() == JsgParts.Kind.PEGASUS && m.glyphsOffTex() != null && m.glyphsOnTex() != null) {
            int[] white = new int[]{255, 255, 255};
            drawPegasusGlyphs(ps.last(), buf.getBuffer(RenderType.entityCutoutNoCull(m.glyphsOffTex())), slots, false, light, white, 0.2225, true);
            // JSG's ring face is at z 0.21 to 0.22 here, so the glyphs sit just in front of it
            if (slots != null) {
                // a lit slot glows blue behind its glyph, as on the Atlantis gate
                int[] blue = new int[]{46, 150, 255};
                drawPegasusGlyphs(ps.last(), buf.getBuffer(RenderType.entityCutoutNoCull(WHITE)), slots, true, 15728880, blue, 0.222, false);
                drawPegasusGlyphs(ps.last(), buf.getBuffer(RenderType.eyes(WHITE)), slots, true, 15728880, blue, 0.2223, false);
                drawPegasusGlyphs(ps.last(), buf.getBuffer(RenderType.entityCutoutNoCull(m.glyphsOnTex())), slots, true, 15728880, white, 0.2228, true);
                drawPegasusGlyphs(ps.last(), buf.getBuffer(RenderType.eyes(m.glyphsOnTex())), slots, true, 15728880, white, 0.2231, true);
            }
        }

        ps.popPose();
    }

    /** The film's gate has no lamps in its chevrons; a locked one glows amber instead. */
    private static void drawMovieChevrons(PoseStack ps, MultiBufferSource buf, int light, StargateRenderer.ChevronState cs, JsgParts.Model m, float[] offset) {
        VertexConsumer chev = buf.getBuffer(RenderType.entityCutoutNoCull(m.chevronTex()));

        for (int k = 0; k < GateGeometry.CHEVRON_DEG.length; k++) {
            boolean top = k == 6 && m.chevronMovingTop() != null;
            ps.pushPose();
            ps.mulPose(Axis.ZP.rotationDegrees((float)(-GateGeometry.CHEVRON_DEG[k])));
            ps.pushPose();
            ps.translate(0.0F, top ? 0.0F : offset[k], 0.0F);
            if (m.chevronLight() != null) {
                mesh(chev, ps.last(), m.chevronLight(), cs.on[k] ? 15728880 : light, 0, 255);
            }

            ps.popPose();
            ps.translate(0.0F, top ? 0.0F : -offset[k], 0.0F);
            mesh(chev, ps.last(), top ? m.chevronMovingTop() : m.chevronMoving(), light, 0, 255);
            ps.popPose();
        }

        if (cs.any() && m.chevronLight() != null) {
            VertexConsumer glow = buf.getBuffer(RenderType.eyes(m.chevronTex()));

            for (int k = 0; k < GateGeometry.CHEVRON_DEG.length; k++) {
                if (cs.on[k]) {
                    ps.pushPose();
                    ps.mulPose(Axis.ZP.rotationDegrees((float)(-GateGeometry.CHEVRON_DEG[k])));
                    ps.translate(0.0F, k == 6 && m.chevronMovingTop() != null ? 0.0F : offset[k], 0.0F);
                    meshTinted(glow, ps.last(), m.chevronLight(), 15728880, 255, 156, 48);
                    ps.popPose();
                }
            }
        }
    }

    /** JSG's Pegasus glyphs: 36 squares round the ring, slot s at the clockwise angle 10 * (s + 1). */
    private static void drawPegasusGlyphs(
        Pose p, VertexConsumer vc, @Nullable boolean[] slots, boolean lit, int light, int[] tint, double z, boolean glyph
    ) {
        double r = 4.2457504;
        double half = glyph ? 0.27 : 0.2;
        float cell = 1.0F / 6.0F;

        for (int s = 0; s < 36; s++) {
            boolean on = slots != null && slots[(s + 1) % 36];
            if (on != lit) {
                continue;
            }

            double a = Math.toRadians(90.0 - 10.0 * (double)(s + 1));
            double ux = Math.cos(a);
            double uy = Math.sin(a);
            double rx = uy;
            double ry = -ux;
            double cx = r * ux;
            double cy = r * uy;
            float u0 = glyph ? (float)(s % 6) * cell : 0.0F;
            float v0 = glyph ? (float)(s / 6) * cell : 0.0F;
            float du = glyph ? cell : 1.0F;
            double[][] q = new double[][]{
                {cx - rx * half + ux * half, cy - ry * half + uy * half},
                {cx - rx * half - ux * half, cy - ry * half - uy * half},
                {cx + rx * half - ux * half, cy + ry * half - uy * half},
                {cx + rx * half + ux * half, cy + ry * half + uy * half}
            };
            float[][] uv = new float[][]{{u0, v0}, {u0, v0 + du}, {u0 + du, v0 + du}, {u0 + du, v0}};

            for (int n = 0; n < 4; n++) {
                vert(vc, p, q[n][0], q[n][1], z, uv[n][0], uv[n][1], tint[0], tint[1], tint[2], 255, light, 0.0F, 0.0F, 1.0F);
            }
        }
    }

    /**
     * Which chevron the Tollan gate is encoding, and how far: {k, 0 to 1}, or null. Its light
     * warms up over the time the other gates spend turning to the symbol, and it locks at full.
     */
    @Nullable
    private static double[] warming(StargateBlockEntity be, double e) {
        if (be.state != StargateBlockEntity.State.DIALING || e < 0.0) {
            return null;
        }

        int k = (int)Math.floor(e / 36.0);
        double ph = e - (double)(k * 36);
        if (k >= 7 || ph >= 31.0) {
            return null;
        }

        return new double[]{k, ph / 31.0};
    }

    /** JSG's Tollan gate: a slim ring with nine slim chevrons, each with a small light plate. */
    private static void drawTollanParts(PoseStack ps, MultiBufferSource buf, int light, StargateRenderer.ChevronState cs, JsgParts.Model m, @Nullable double[] warm) {
        VertexConsumer frame = buf.getBuffer(RenderType.entityCutoutNoCull(m.frameTex()));

        for (int k = 0; k < GateGeometry.CHEVRON_DEG.length; k++) {
            ps.pushPose();
            ps.mulPose(Axis.ZP.rotationDegrees((float)(-GateGeometry.CHEVRON_DEG[k])));
            mesh(frame, ps.last(), m.chevronMoving(), light, 0, 255);
            ps.popPose();
        }

        if (m.chevronLight() == null) {
            return;
        }

        for (int pass = 0; pass < 2; pass++) {
            boolean lit = pass == 1;
            VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(lit ? m.lightOnTex() : m.lightOffTex()));

            for (int k = 0; k < GateGeometry.CHEVRON_DEG.length; k++) {
                if (cs.on[k] == lit) {
                    ps.pushPose();
                    ps.mulPose(Axis.ZP.rotationDegrees((float)(-GateGeometry.CHEVRON_DEG[k])));
                    ps.translate(0.0F, 0.0F, 0.002F);
                    mesh(vc, ps.last(), m.chevronLight(), lit ? 15728880 : light, 0, 255);
                    ps.popPose();
                }
            }
        }

        boolean warming = warm != null && warm[1] > 0.02;
        if (cs.any() || warming) {
            VertexConsumer glow = buf.getBuffer(RenderType.eyes(m.lightOnTex()));

            for (int k = 0; k < GateGeometry.CHEVRON_DEG.length; k++) {
                int g = cs.on[k] ? 255 : (warming && k == (int)warm[0] ? (int)Math.round(255.0 * warm[1]) : 0);
                if (g > 0) {
                    ps.pushPose();
                    ps.mulPose(Axis.ZP.rotationDegrees((float)(-GateGeometry.CHEVRON_DEG[k])));
                    ps.translate(0.0F, 0.0F, 0.004F);
                    meshTinted(glow, ps.last(), m.chevronLight(), 15728880, g, g, g);
                    ps.popPose();
                }
            }
        }
    }

    /** The Tollan gate without JSG: the same slim ring, drawn in pale silver. */
    private static void drawTollanGate(Pose p, MultiBufferSource buf, int light, StargateRenderer.ChevronState cs, @Nullable double[] warm) {
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        double hd = TOLLAN_DEPTH;
        // the face steps in and out: a raised inner lip, a recessed band, a raised outer band and a bevelled rim
        double[][] face = {{TR_IN, TR_LIP, hd}, {TR_LIP, TR_FACE, hd - 0.035}, {TR_FACE, TR_RIM, hd}, {TR_RIM, TR_OUT, hd - 0.025}};
        int n = 117;

        for (int s = 0; s < n; s++) {
            double a0 = (Math.PI * 2) * (double)s / (double)n;
            double a1 = (Math.PI * 2) * (double)(s + 1) / (double)n;

            for (int i = 0; i < face.length; i++) {
                double[] f = face[i];
                int[] c = i == 1 ? TOLLAN_FACE : TOLLAN_METAL;
                flat(vc, p, f[1], f[0], a0, a1, f[2], 0.5F, 0.5F, 0.5F, 0.5F, c, light, 1.0F);
                flat(vc, p, f[1], f[0], a0, a1, -f[2], 0.5F, 0.5F, 0.5F, 0.5F, sh(c, 190), light, -1.0F);
                if (i > 0) {
                    // the step between this band and the one inside it, front and back
                    double zIn = face[i - 1][2];
                    double lo = Math.min(zIn, f[2]);
                    double hi = Math.max(zIn, f[2]);
                    int dir = zIn > f[2] ? 1 : -1;
                    wall(vc, p, f[0], a0, a1, lo, hi, 0.5F, 0.5F, 0.5F, 0.5F, sh(TOLLAN_METAL, 150), light, dir);
                    wall(vc, p, f[0], a0, a1, -hi, -lo, 0.5F, 0.5F, 0.5F, 0.5F, sh(TOLLAN_METAL, 130), light, dir);
                }
            }

            wall(vc, p, TR_OUT, a0, a1, -(hd - 0.025), hd - 0.025, 0.5F, 0.5F, 0.5F, 0.5F, sh(TOLLAN_METAL, 205), light, 1);
            wall(vc, p, TR_IN, a0, a1, -hd, hd, 0.5F, 0.5F, 0.5F, 0.5F, sh(TOLLAN_METAL, 170), light, -1);
        }

        for (int k = 0; k < GateGeometry.CHEVRON_DEG.length; k++) {
            double th = theta(k);
            // a slim bar across the ring, standing a little proud of it
            prism(vc, p, new double[][]{pt(th, TR_OUT + 0.04, -0.118), pt(th, TR_OUT + 0.04, 0.118), pt(th, 2.90, 0.105), pt(th, 2.90, -0.105)},
                hd + 0.05, -hd - 0.05, TOLLAN_CHEVRON, light);
            boolean warmHere = warm != null && k == (int)warm[0];
            int[] c = cs.on[k] ? TOLLAN_ON : (warmHere ? lerp(TOLLAN_OFF, TOLLAN_ON, warm[1]) : TOLLAN_OFF);
            int l = cs.on[k] || warmHere && warm[1] > 0.5 ? 15728880 : light;
            double[][] plate = {pt(th, 3.232, -0.069), pt(th, 3.232, 0.069), pt(th, 2.944, 0.069), pt(th, 2.944, -0.069)};
            quad(vc, p, plate, hd + 0.052, c, l, 1);
            quad(vc, p, plate, -hd - 0.052, c, l, -1);
        }

        boolean warming = warm != null && warm[1] > 0.02;
        if (cs.any() || warming) {
            VertexConsumer glow = buf.getBuffer(RenderType.eyes(WHITE));

            for (int k = 0; k < GateGeometry.CHEVRON_DEG.length; k++) {
                double g = cs.on[k] ? 1.0 : (warming && k == (int)warm[0] ? warm[1] : 0.0);
                if (g > 0.0) {
                    double th = theta(k);
                    int[] gc = new int[]{(int)(TOLLAN_GLOW[0] * g), (int)(TOLLAN_GLOW[1] * g), (int)(TOLLAN_GLOW[2] * g)};
                    double[][] halo = {pt(th, 3.30, -0.12), pt(th, 3.30, 0.12), pt(th, 2.88, 0.12), pt(th, 2.88, -0.12)};
                    quad(glow, p, halo, hd + 0.07, gc, 15728880, 1);
                    quad(glow, p, halo, -hd - 0.07, gc, 15728880, -1);
                }
            }
        }
    }

    /** A flat four-cornered face at depth z, facing the front (dir 1) or the back (dir -1). */
    private static void quad(VertexConsumer vc, Pose p, double[][] q, double z, int[] c, int light, int dir) {
        for (int n = 0; n < 4; n++) {
            int i = dir > 0 ? n : 3 - n;
            vert(vc, p, q[i][0], q[i][1], z, 0.5F, 0.5F, c[0], c[1], c[2], 255, light, 0.0F, 0.0F, (float)dir);
        }
    }

    /** A block with the four corners q (clockwise from the front), from z zf back to zb. */
    private static void prism(VertexConsumer vc, Pose p, double[][] q, double zf, double zb, int[] c, int light) {
        quad(vc, p, q, zf, c, light, 1);
        quad(vc, p, q, zb, sh(c, 190), light, -1);
        int[] side = sh(c, 220);

        for (int i = 0; i < 4; i++) {
            double[] a = q[i];
            double[] b = q[(i + 1) % 4];
            double nx = b[1] - a[1];
            double ny = -(b[0] - a[0]);
            double len = Math.hypot(nx, ny);
            float fx = (float)(nx / len);
            float fy = (float)(ny / len);
            vert(vc, p, a[0], a[1], zf, 0.5F, 0.5F, side[0], side[1], side[2], 255, light, fx, fy, 0.0F);
            vert(vc, p, b[0], b[1], zf, 0.5F, 0.5F, side[0], side[1], side[2], 255, light, fx, fy, 0.0F);
            vert(vc, p, b[0], b[1], zb, 0.5F, 0.5F, side[0], side[1], side[2], 255, light, fx, fy, 0.0F);
            vert(vc, p, a[0], a[1], zb, 0.5F, 0.5F, side[0], side[1], side[2], 255, light, fx, fy, 0.0F);
        }
    }

    private static int[] lerp(int[] a, int[] b, double t) {
        return new int[]{mix(a[0], b[0], t), mix(a[1], b[1], t), mix(a[2], b[2], t)};
    }

    /**
     * Stargate Infinity's ink: black outlines along the ring's edges, front and back, between the
     * glyphs of the turning track, and round each chevron.
     */
    private static void drawInk(Pose p, VertexConsumer vc, int light, double ringAngle) {
        double w = 0.028;
        // {radius, front z, back z}: the edges of the outer band, the glyph track and the inner lip
        double[][] circles = {{3.34, 0.3035, -0.3075}, {3.05, 0.3035, -0.3075}, {2.72, 0.2735, -0.3075}, {2.62 + w / 2.0, 0.2735, -0.3035}};
        int n = 117;

        for (double[] c : circles) {
            for (int s = 0; s < n; s++) {
                double a0 = (Math.PI * 2) * (double)s / (double)n;
                double a1 = (Math.PI * 2) * (double)(s + 1) / (double)n;
                flat(vc, p, c[0] + w / 2.0, c[0] - w / 2.0, a0, a1, c[1], 0.5F, 0.5F, 0.5F, 0.5F, INK, light, 1.0F);
                flat(vc, p, c[0] + w / 2.0, c[0] - w / 2.0, a0, a1, c[2], 0.5F, 0.5F, 0.5F, 0.5F, INK, light, -1.0F);
            }
        }

        // the outer edge, on the smooth rim
        for (int s = 0; s < n; s++) {
            double a0 = (Math.PI * 2) * (double)s / (double)n;
            double a1 = (Math.PI * 2) * (double)(s + 1) / (double)n;
            flat(vc, p, 3.5, 3.5 - w, a0, a1, 0.2885, 0.5F, 0.5F, 0.5F, 0.5F, INK, light, 1.0F);
            flat(vc, p, 3.5, 3.5 - w, a0, a1, -0.2885, 0.5F, 0.5F, 0.5F, 0.5F, INK, light, -1.0F);
        }

        // lines between the glyphs, which turn with the track
        double cell = (Math.PI * 2) / 39.0;
        double half = 0.012;

        for (int i = 0; i < 39; i++) {
            double a = (Math.PI / 2) - ((double)i + 0.5) * cell + ringAngle;
            double[][] q = {pt(a, 3.05, -half), pt(a, 3.05, half), pt(a, 2.72, half), pt(a, 2.72, -half)};
            quad(vc, p, q, 0.2425, INK, light, 1);
            quad(vc, p, q, -0.3065, INK, light, -1);
        }

        // round each chevron's housing
        for (int k = 0; k < GateGeometry.CHEVRON_DEG.length; k++) {
            double th = theta(k);
            double[][] q = {pt(th, 3.56, -0.4), pt(th, 3.56, 0.4), pt(th, 2.99, 0.25), pt(th, 2.99, -0.25)};

            for (int i = 0; i < 4; i++) {
                double[] a = q[i];
                double[] b = q[(i + 1) % 4];
                double dx = b[0] - a[0];
                double dy = b[1] - a[1];
                double len = Math.hypot(dx, dy);
                // the line runs along the edge, on its inside
                double ix = -dy / len * w;
                double iy = dx / len * w;
                double[][] line = {{a[0], a[1]}, {b[0], b[1]}, {b[0] + ix, b[1] + iy}, {a[0] + ix, a[1] + iy}};
                quad(vc, p, line, 0.3525, INK, light, 1);
                quad(vc, p, line, -0.3525, INK, light, -1);
            }
        }
    }

    /** Stargate Infinity's whirlpool: ink lines spiralling in, turning slowly. */
    private static void drawSpirals(Pose p, VertexConsumer vc, double rh, double rFull, double seconds, double kawoosh) {
        int arms = 6;
        int steps = 28;

        for (int arm = 0; arm < arms; arm++) {
            double start = (Math.PI * 2) * (double)arm / (double)arms - seconds * 0.8;

            for (int i = 0; i < steps; i++) {
                double t0 = 0.12 + 0.84 * (double)i / (double)steps;
                double t1 = 0.12 + 0.84 * (double)(i + 1) / (double)steps;
                double a0 = start + 3.4 * t0;
                double a1 = start + 3.4 * t1;
                double r0 = t0 * rh;
                double r1 = t1 * rh;
                // thin near the middle, thicker towards the rim
                double w0 = 0.012 + 0.03 * t0;
                double w1 = 0.012 + 0.03 * t1;
                double[][] q = {
                    {r0 * Math.cos(a0), r0 * Math.sin(a0)},
                    {r1 * Math.cos(a1), r1 * Math.sin(a1)},
                    {(r1 - w1) * Math.cos(a1), (r1 - w1) * Math.sin(a1)},
                    {(r0 - w0) * Math.cos(a0), (r0 - w0) * Math.sin(a0)}
                };

                for (int side = -1; side <= 1; side += 2) {
                    for (int n = 0; n < 4; n++) {
                        int idx = side > 0 ? n : 3 - n;
                        double[] c = q[idx];
                        double zz = surfaceZ(Math.hypot(c[0], c[1]) / rFull, Math.atan2(c[1], c[0]), seconds, kawoosh) + 0.018 * (double)side;
                        vert(vc, p, c[0], c[1], zz, 0.5F, 0.5F, INFINITY_SPIRAL[0], INFINITY_SPIRAL[1], INFINITY_SPIRAL[2], 255, 15728880, 0.0F, 0.0F, (float)side);
                    }
                }
            }
        }
    }

    /** The Universe gate: nine chevrons with lamps, and its symbols, which light as the chevrons lock. */
    private static void drawUniverseParts(PoseStack ps, MultiBufferSource buf, int light, StargateRenderer.ChevronState cs, JsgParts.Model m, @Nullable boolean[] symbols) {
        VertexConsumer chev = buf.getBuffer(RenderType.entityCutoutNoCull(m.chevronTex()));

        for (int k = 0; k < GateGeometry.CHEVRON_DEG.length; k++) {
            ps.pushPose();
            ps.mulPose(Axis.ZP.rotationDegrees((float)(-GateGeometry.CHEVRON_DEG[k])));
            mesh(chev, ps.last(), m.chevronMoving(), light, 0, 255);
            ps.popPose();
        }

        for (int pass = 0; pass < 2; pass++) {
            boolean lit = pass == 1;
            VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(lit ? m.lightOnTex() : m.lightOffTex()));

            for (int k = 0; k < GateGeometry.CHEVRON_DEG.length; k++) {
                if (cs.on[k] == lit) {
                    ps.pushPose();
                    ps.mulPose(Axis.ZP.rotationDegrees((float)(-GateGeometry.CHEVRON_DEG[k])));
                    ps.translate(0.0F, 0.0F, 0.002F);
                    mesh(vc, ps.last(), m.chevronMoving(), lit ? 15728880 : light, 0, 255);
                    ps.popPose();
                }
            }
        }

        if (cs.any()) {
            VertexConsumer glow = buf.getBuffer(RenderType.eyes(m.lightOnTex()));

            for (int k = 0; k < GateGeometry.CHEVRON_DEG.length; k++) {
                if (cs.on[k]) {
                    ps.pushPose();
                    ps.mulPose(Axis.ZP.rotationDegrees((float)(-GateGeometry.CHEVRON_DEG[k])));
                    ps.translate(0.0F, 0.0F, 0.004F);
                    mesh(glow, ps.last(), m.chevronMoving(), 15728880, 0, 255);
                    ps.popPose();
                }
            }
        }

        VertexConsumer sym = buf.getBuffer(RenderType.entityCutoutNoCull(m.lightOnTex()));

        for (int i = 0; i < m.symbols().size(); i++) {
            boolean on = symbols != null && symbols[i];
            mesh(sym, ps.last(), m.symbols().get(i), on ? 15728880 : light, 0, on ? 255 : 70);
        }

        if (symbols != null) {
            VertexConsumer glow = buf.getBuffer(RenderType.eyes(m.lightOnTex()));

            for (int i = 0; i < m.symbols().size(); i++) {
                if (symbols[i]) {
                    mesh(glow, ps.last(), m.symbols().get(i), 15728880, 0, 255);
                }
            }
        }
    }

    private static void drawJsgLights(
        PoseStack ps, VertexConsumer vc, JsgParts.Model m, StargateRenderer.ChevronState cs, float[] offset, boolean lit, int light
    ) {
        for (int k = 0; k < GateGeometry.CHEVRON_DEG.length; k++) {
            if (cs.on[k] == lit) {
                ps.pushPose();
                ps.mulPose(Axis.ZP.rotationDegrees((float)(-GateGeometry.CHEVRON_DEG[k])));
                ps.pushPose();
                ps.translate(0.0F, offset[k], 0.0F);
                if (m.chevronLight() != null) {
                    mesh(vc, ps.last(), m.chevronLight(), light, 0, 255);
                }

                ps.popPose();
                ps.translate(0.0F, -offset[k], 0.0F);
                mesh(vc, ps.last(), m.chevronMoving(), light, 1, 255);
                ps.popPose();
            }
        }
    }

    private static void mesh(VertexConsumer vc, Pose p, JsgParts.Mesh m, int light, int which, int grey) {
        meshTinted(vc, p, m, light, which, grey, grey, grey);
    }

    private static void meshTinted(VertexConsumer vc, Pose p, JsgParts.Mesh m, int light, int r, int g, int b) {
        meshTinted(vc, p, m, light, 0, r, g, b);
    }

    private static void meshTinted(VertexConsumer vc, Pose p, JsgParts.Mesh m, int light, int which, int r, int g, int b) {
        float[] pos = m.pos;
        float[] uv = m.uv;
        float[] n = m.nrm;

        for (int t = 0; t < m.triangles(); t++) {
            if (which == 0 || m.lightFace[t] == which > 0) {
                for (int k = 0; k < 4; k++) {
                    int i = t * 3 + Math.min(k, 2);
                    vc.vertex(p.pose(), pos[i * 3], pos[i * 3 + 1], pos[i * 3 + 2])
                        .color(r, g, b, 255)
                        .uv(uv[i * 2], uv[i * 2 + 1])
                        .overlayCoords(OverlayTexture.NO_OVERLAY)
                        .uv2(light)
                        .normal(p.normal(), n[i * 3], n[i * 3 + 1], n[i * 3 + 2])
                        .endVertex();
                }
            }
        }
    }

    private static void drawHorizon(StargateBlockEntity be, double e, double seconds, double iris, Pose p, MultiBufferSource buf) {
        double scale = 1.0;
        double white = 0.0;
        double kawoosh = 0.0;
        switch (be.state) {
            case OPENING:
                if (e < 8.0) {
                    white = 1.0;
                    scale = 0.3 + 0.7 * (e / 8.0);
                } else if (e < 36.0) {
                    double k = (e - 8.0) / 28.0;
                    kawoosh = 5.2 * Math.pow(Math.sin(Math.PI * k), 0.75);
                    white = 1.0 - 0.7 * k;
                } else {
                    white = 0.3 * (1.0 - (e - 36.0) / 6.0);
                }
            case OPEN:
                break;
            case CLOSING:
                double t = Math.min(1.0, e / 24.0);
                scale = 1.0 - t * t * (3.0 - 2.0 * t);
                break;
            default:
                return;
        }

        if (!(scale < 0.02)) {
            white = Math.max(0.0, Math.min(1.0, white));
            if (iris > 0.05) {
                kawoosh = 0.0;
            }

            int K = 12;
            int M = 72;
            double rFull = 2.639999885559082;
            double rh = rFull * scale;
            double[] ringR = new double[13];

            for (int k = 0; k <= 12; k++) {
                ringR[k] = rh * Math.pow((double)k / 12.0, 0.85);
            }

            double[][] z = new double[13][73];

            for (int k = 0; k <= 12; k++) {
                double rn = ringR[k] / rFull;

                for (int m = 0; m <= 72; m++) {
                    z[k][m] = surfaceZ(rn, (Math.PI * 2) * (double)m / 72.0, seconds, kawoosh);
                }
            }

            StargateRenderer.Pal pal = palette(be.type());
            VertexConsumer base = buf.getBuffer(RenderType.entityTranslucent(WHITE));

            for (int k = 0; k < 12; k++) {
                double r0 = ringR[k];
                double r1 = ringR[k + 1];
                int[] c0 = horizonColour(r0 / rFull, white, pal);
                int[] c1 = horizonColour(r1 / rFull, white, pal);

                for (int m = 0; m < 72; m++) {
                    double t0 = (Math.PI * 2) * (double)m / 72.0;
                    double t1 = (Math.PI * 2) * (double)(m + 1) / 72.0;
                    double c0x = Math.cos(t0);
                    double s0x = Math.sin(t0);
                    double c1x = Math.cos(t1);
                    double s1x = Math.sin(t1);
                    vert(base, p, r0 * c0x, r0 * s0x, z[k][m], 0.5F, 0.5F, c0[0], c0[1], c0[2], c0[3], 15728880, 0.0F, 1.0F, 0.0F);
                    vert(base, p, r0 * c1x, r0 * s1x, z[k][m + 1], 0.5F, 0.5F, c0[0], c0[1], c0[2], c0[3], 15728880, 0.0F, 1.0F, 0.0F);
                    vert(base, p, r1 * c1x, r1 * s1x, z[k + 1][m + 1], 0.5F, 0.5F, c1[0], c1[1], c1[2], c1[3], 15728880, 0.0F, 1.0F, 0.0F);
                    vert(base, p, r1 * c0x, r1 * s0x, z[k + 1][m], 0.5F, 0.5F, c1[0], c1[1], c1[2], c1[3], 15728880, 0.0F, 1.0F, 0.0F);
                }
            }

            drawStreaks(p, buf.getBuffer(RenderType.entityCutoutNoCull(WHITE)), rh, rFull, seconds, kawoosh, white, scale);
            if (be.type() == GateType.INFINITY && white < 0.6) {
                drawSpirals(p, buf.getBuffer(RenderType.entityCutoutNoCull(WHITE)), rh, rFull, seconds, kawoosh);
            }
        }
    }

    private static double surfaceZ(double rn, double th, double seconds, double kawoosh) {
        double z = 0.05 * Math.sin(rn * 9.0 - seconds * 4.5) * rn * (1.0 - rn);
        if (kawoosh > 0.0) {
            double prof = Math.pow(Math.max(0.0, 1.0 - rn * rn), 0.55);
            z += kawoosh * prof * (1.0 + 0.16 * Math.sin(th * 5.0 + seconds * 25.0 + rn * 4.0) + 0.09 * Math.sin(th * 11.0 - seconds * 31.0));
        }

        return z;
    }

    private static double[][] makeStreaks(int n) {
        Random r = new Random(4242L);
        double[][] s = new double[n][];

        for (int i = 0; i < n; i++) {
            s[i] = new double[]{
                Math.sqrt(0.003 + r.nextDouble() * 0.997) * 0.93,
                r.nextDouble() * Math.PI * 2.0,
                (r.nextDouble() - 0.5) * 1.7,
                0.09 + r.nextDouble() * 0.15,
                0.026 + r.nextDouble() * 0.012,
                0.86 + r.nextDouble() * 0.14
            };
        }

        return s;
    }

    private static void drawStreaks(Pose p, VertexConsumer vc, double rh, double rFull, double seconds, double kawoosh, double white, double scale) {
        for (double[] s : STREAKS) {
            double rn = s[0];
            double th = s[1] + seconds * 0.7 / (0.35 + rn);
            double dirA = th + (Math.PI / 2) + s[2];
            double cx = rn * rh * Math.cos(th);
            double cy = rn * rh * Math.sin(th);
            double hl = s[3] * 0.5 * scale;
            double hw = s[4] * 0.5 * scale;
            double dx = Math.cos(dirA);
            double dy = Math.sin(dirA);
            double[][] q = new double[][]{
                {cx - dx * hl - dy * hw, cy - dy * hl + dx * hw},
                {cx + dx * hl - dy * hw, cy + dy * hl + dx * hw},
                {cx + dx * hl + dy * hw, cy + dy * hl - dx * hw},
                {cx - dx * hl + dy * hw, cy - dy * hl - dx * hw}
            };
            double b = s[5];
            int cr = mix(240.0 * b, 250.0, white);
            int cg = mix(244.0 * b, 252.0, white);
            int cb = mix(255.0 * b, 255.0, white);

            for (int side = -1; side <= 1; side += 2) {
                for (double[] c : q) {
                    double zz = surfaceZ(Math.hypot(c[0], c[1]) / rFull, Math.atan2(c[1], c[0]), seconds, kawoosh) + 0.016 * (double)side;
                    vert(vc, p, c[0], c[1], zz, 0.5F, 0.5F, cr, cg, cb, 255, 15728880, 0.0F, 1.0F, 0.0F);
                }
            }
        }
    }

    private static StargateRenderer.Pal palette(GateType type) {
        return switch (type) {
            case MILKY_WAY, MOVIE -> CLASSIC_BLUE;
            case PEGASUS -> PEGASUS_BLUE;
            case ORI -> ORI_WHITE;
            case UNIVERSE -> UNIVERSE_BLUE;
            case TOLLAN -> TOLLAN_BLUE;
            case INFINITY -> INFINITY_WHITE;
            default -> NOX_SILVER;
        };
    }

    private static int[] horizonColour(double rn, double white, StargateRenderer.Pal pal) {
        int[] c = pal.centre();
        int[] d = pal.edge();
        double r = (double)c[0] + (double)(d[0] - c[0]) * rn;
        double g = (double)c[1] + (double)(d[1] - c[1]) * rn;
        double b = (double)c[2] + (double)(d[2] - c[2]) * rn;
        return new int[]{mix(r, 226.0, white), mix(g, 238.0, white), mix(b, 255.0, white), mix(250.0, 252.0, white)};
    }

    private static void drawIris(StargateBlockEntity be, double amount, double seconds, Pose p, MultiBufferSource buf, int light) {
        if (!(amount <= 0.002)) {
            double open = 1.0 - amount * amount * (3.0 - 2.0 * amount);
            double rr = 2.679999885559082;
            double hole = 2.62F * open * 1.02;
            if (!(hole >= rr - 0.01)) {
                double rot = open * 1.2;
                double step = Math.PI / 10;
                int J = 8;
                int[] bright = new int[]{218, 222, 228};
                int[] dark = new int[]{120, 124, 134};
                int[] seam = new int[]{34, 36, 42};
                VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(IRIS_TEX));

                for (int side = -1; side <= 1; side += 2) {
                    double z = (double)side * 0.09;
                    int shade = side > 0 ? 255 : 205;
                    int[] cb = sh(bright, shade);
                    int[] cd = sh(dark, shade);

                    for (int i = 0; i < 20; i++) {
                        for (int j = 0; j < 8; j++) {
                            double r0 = hole + (rr - hole) * (double)j / 8.0;
                            double r1 = hole + (rr - hole) * (double)(j + 1) / 8.0;
                            double a0 = bladeAngle(i, r0, rot, rr);
                            double a1 = bladeAngle(i, r1, rot, rr);
                            float u0 = (float)(r0 / rr);
                            float u1 = (float)(r1 / rr);
                            double[][] q = new double[][]{
                                {r0 * Math.cos(a0), r0 * Math.sin(a0)},
                                {r0 * Math.cos(a0 + step), r0 * Math.sin(a0 + step)},
                                {r1 * Math.cos(a1 + step), r1 * Math.sin(a1 + step)},
                                {r1 * Math.cos(a1), r1 * Math.sin(a1)}
                            };
                            int[][] col = new int[][]{cb, cd, cd, cb};
                            float[][] uv = new float[][]{{u0, 0.0F}, {u0, 1.0F}, {u1, 1.0F}, {u1, 0.0F}};

                            for (int n = 0; n < 4; n++) {
                                int idx = side > 0 ? n : 3 - n;
                                vert(
                                    vc,
                                    p,
                                    q[idx][0],
                                    q[idx][1],
                                    z,
                                    uv[idx][0],
                                    uv[idx][1],
                                    col[idx][0],
                                    col[idx][1],
                                    col[idx][2],
                                    255,
                                    light,
                                    0.0F,
                                    0.0F,
                                    (float)side
                                );
                            }
                        }
                    }
                }

                VertexConsumer line = buf.getBuffer(RenderType.entityCutoutNoCull(WHITE));

                for (int side = -1; side <= 1; side += 2) {
                    double z = (double)side * 0.0915;

                    for (int i = 0; i < 20; i++) {
                        for (int j = 0; j < 8; j++) {
                            double r0 = hole + (rr - hole) * (double)j / 8.0;
                            double r1 = hole + (rr - hole) * (double)(j + 1) / 8.0;
                            double a0 = bladeAngle(i, r0, rot, rr);
                            double a1 = bladeAngle(i, r1, rot, rr);
                            double w0 = Math.min(step * 0.3, 0.035 / Math.max(r0, 0.05));
                            double w1 = Math.min(step * 0.3, 0.035 / Math.max(r1, 0.05));
                            double[][] q = new double[][]{
                                {r0 * Math.cos(a0), r0 * Math.sin(a0)},
                                {r0 * Math.cos(a0 + w0), r0 * Math.sin(a0 + w0)},
                                {r1 * Math.cos(a1 + w1), r1 * Math.sin(a1 + w1)},
                                {r1 * Math.cos(a1), r1 * Math.sin(a1)}
                            };

                            for (int n = 0; n < 4; n++) {
                                int idx = side > 0 ? n : 3 - n;
                                vert(line, p, q[idx][0], q[idx][1], z, 0.5F, 0.5F, seam[0], seam[1], seam[2], 255, light, 0.0F, 0.0F, (float)side);
                            }
                        }
                    }
                }
            }
        }
    }

    private static double bladeAngle(int i, double r, double rot, double rr) {
        return (double)i * Math.PI * 2.0 / 20.0 + rot + 1.15 * (1.0 - r / rr);
    }

    private static int mix(double a, double b, double t) {
        return (int)Math.round(a + (b - a) * t);
    }

    private static record ChevronState(boolean[] on, double engage) {
        double drop(int k) {
            return k == 6 ? 0.16 * this.engage : 0.0;
        }

        boolean any() {
            for (boolean b : this.on) {
                if (b) {
                    return true;
                }
            }

            return false;
        }
    }

    private static record JsgLook(
        ResourceLocation body,
        ResourceLocation band,
        int[] bandTint,
        int[] bodyTint,
        int[] teethTint,
        int[] housing,
        int[] glyphTint,
        int[] on,
        int[] off,
        int[] glow, boolean teeth, int glyphs, int seams) {
    }

    private static record Look(
        ResourceLocation body, ResourceLocation band, int[] bodyTint, int[] bandTint, int[] glyphTint, int[] housing, int[] lampOn, int[] lampOff, int[] glow
    ) {
    }

    private static record Pal(int[] centre, int[] edge) {
    }
}
