package net.stargatenox.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.Level;
import net.stargatenox.CurvedDhdBlockEntity;

public class CurvedDhdRenderer implements BlockEntityRenderer<CurvedDhdBlockEntity> {
    private static final double BETA = Math.toRadians(36.0);
    private static final double SB = Math.sin(BETA);
    private static final double CB = Math.cos(BETA);
    private static final double R_IN = 0.9;
    private static final double R_OUT = 1.5;
    private static final double T = 0.2;
    private static final double Y_SHIFT = 0.1 * SB;
    private static final double Z_SHIFT = 1.2 * SB / 2.0;
    private static final int STEPS = 28;
    private static final int ROWS = 3;
    private static final int COLS = 5;
    private static final double KEY_STEP = 0.11;
    private static final double KEY_GAP_FROM_TOP = 0.1;
    private static final double MARGIN = 0.09;
    private static final int FULL = 15728880;

    public CurvedDhdRenderer(Context ctx) {
    }

    public void render(CurvedDhdBlockEntity be, float partialTick, PoseStack ps, MultiBufferSource buf, int packedLight, int overlay) {
        Level level = be.getLevel();
        if (level != null) {
            int light = LevelRenderer.getLightColor(level, be.getBlockPos());
            ps.pushPose();
            ps.translate(0.5, 0.0, 0.5);
            ps.mulPose(Axis.YP.rotationDegrees(-be.facing().toYRot()));
            Pose p = ps.last();
            drawBody(p, buf.getBuffer(RenderType.entityCutoutNoCull(StargateRenderer.STONE)), light);
            drawKeys(p, buf.getBuffer(RenderType.entityCutoutNoCull(StargateRenderer.GLYPH_TEX)), light);
            VertexConsumer plain = buf.getBuffer(RenderType.entityCutoutNoCull(StargateRenderer.WHITE));
            drawTicks(p, plain, light);
            drawEmblem(p, plain, new int[]{70, 18, 12}, 15728880, 1.0, 0.004, 0.0, 1.0);

            for (int i = 0; i < 5; i++) {
                drawEmblem(p, plain, new int[]{225, 52, 30}, 15728880, 1.0, 0.007, ((double)i + 0.18) / 5.0, ((double)i + 0.82) / 5.0);
            }

            VertexConsumer glow = buf.getBuffer(RenderType.eyes(StargateRenderer.WHITE));

            for (int i = 0; i < 5; i++) {
                drawEmblem(p, glow, new int[]{140, 28, 10}, 15728880, 1.0, 0.02, ((double)i + 0.1) / 5.0, ((double)i + 0.9) / 5.0);
            }

            ps.popPose();
        }
    }

    private static double[] at(double r, double phi, double d) {
        double yp = r * Math.sin(phi);
        return new double[]{r * Math.cos(phi), yp * CB + d * SB + Y_SHIFT, -yp * SB + d * CB + Z_SHIFT};
    }

    private static float[] dir(double x, double yp, double d) {
        return new float[]{(float)x, (float)(yp * CB + d * SB), (float)(-yp * SB + d * CB)};
    }

    private static void v(VertexConsumer vc, Pose p, double[] q, float u, float vv, int[] c, int light, float[] n) {
        vc.vertex(p.pose(), (float)q[0], (float)q[1], (float)q[2])
            .color(c[0], c[1], c[2], 255)
            .uv(u, vv)
            .overlayCoords(OverlayTexture.NO_OVERLAY)
            .uv2(light)
            .normal(p.normal(), n[0], n[1], n[2])
            .endVertex();
    }

    private static int[] grey(int g) {
        return new int[]{g, g, g};
    }

    private static void drawBody(Pose p, VertexConsumer vc, int light) {
        double h = 0.1;

        for (int i = 0; i < 28; i++) {
            double a0 = Math.PI * (double)i / 28.0;
            double a1 = Math.PI * (double)(i + 1) / 28.0;
            float u0 = (float)i / 28.0F;
            float u1 = (float)(i + 1) / 28.0F;
            float[] front = dir(0.0, 0.0, 1.0);
            float[] back = dir(0.0, 0.0, -1.0);
            v(vc, p, at(1.5, a0, h), u0, 0.0F, grey(235), light, front);
            v(vc, p, at(1.5, a1, h), u1, 0.0F, grey(235), light, front);
            v(vc, p, at(0.9, a1, h), u1, 0.35F, grey(235), light, front);
            v(vc, p, at(0.9, a0, h), u0, 0.35F, grey(235), light, front);
            v(vc, p, at(0.9, a0, -h), u0, 0.35F, grey(170), light, back);
            v(vc, p, at(0.9, a1, -h), u1, 0.35F, grey(170), light, back);
            v(vc, p, at(1.5, a1, -h), u1, 0.0F, grey(170), light, back);
            v(vc, p, at(1.5, a0, -h), u0, 0.0F, grey(170), light, back);
            float[] out0 = dir(Math.cos(a0), Math.sin(a0), 0.0);
            float[] out1 = dir(Math.cos(a1), Math.sin(a1), 0.0);
            v(vc, p, at(1.5, a0, -h), u0, 0.5F, grey(210), light, out0);
            v(vc, p, at(1.5, a1, -h), u1, 0.5F, grey(210), light, out1);
            v(vc, p, at(1.5, a1, h), u1, 0.62F, grey(210), light, out1);
            v(vc, p, at(1.5, a0, h), u0, 0.62F, grey(210), light, out0);
            float[] in0 = dir(-Math.cos(a0), -Math.sin(a0), 0.0);
            float[] in1 = dir(-Math.cos(a1), -Math.sin(a1), 0.0);
            v(vc, p, at(0.9, a0, h), u0, 0.5F, grey(185), light, in0);
            v(vc, p, at(0.9, a1, h), u1, 0.5F, grey(185), light, in1);
            v(vc, p, at(0.9, a1, -h), u1, 0.62F, grey(185), light, in1);
            v(vc, p, at(0.9, a0, -h), u0, 0.62F, grey(185), light, in0);
        }

        for (double a : new double[]{0.0, Math.PI}) {
            float[] n = dir(0.0, -1.0, 0.0);
            v(vc, p, at(0.9, a, -h), 0.0F, 0.0F, grey(150), light, n);
            v(vc, p, at(1.5, a, -h), 0.3F, 0.0F, grey(150), light, n);
            v(vc, p, at(1.5, a, h), 0.3F, 0.1F, grey(150), light, n);
            v(vc, p, at(0.9, a, h), 0.0F, 0.1F, grey(150), light, n);
        }
    }

    private static void drawTicks(Pose p, VertexConsumer vc, int light) {
        double d = 0.10400000000000001;
        float[] n = dir(0.0, 0.0, 1.0);

        for (int i = 0; i < 28; i++) {
            double a0 = Math.PI * (double)i / 28.0;
            double a1 = Math.PI * (double)(i + 1) / 28.0;

            for (double[] rail : new double[][]{{1.478, 1.427}, {0.973, 0.922}}) {
                v(vc, p, at(rail[0], a0, d - 0.002), 0.0F, 0.0F, grey(150), light, n);
                v(vc, p, at(rail[0], a1, d - 0.002), 0.1F, 0.0F, grey(150), light, n);
                v(vc, p, at(rail[1], a1, d - 0.002), 0.1F, 0.1F, grey(150), light, n);
                v(vc, p, at(rail[1], a0, d - 0.002), 0.0F, 0.1F, grey(150), light, n);
            }
        }

        int ticks = 60;

        for (int i = 1; i < ticks; i++) {
            double a = Math.PI * (double)i / (double)ticks;
            double w = 0.005;
            if (!(Math.abs(a - (Math.PI / 2)) < 0.1)) {
                for (double[] rail : new double[][]{{1.472, 1.433}, {0.9670000000000001, 0.928}}) {
                    v(vc, p, at(rail[0], a - w * 1.2 / rail[0], d), 0.0F, 0.0F, grey(55), light, n);
                    v(vc, p, at(rail[0], a + w * 1.2 / rail[0], d), 0.1F, 0.0F, grey(55), light, n);
                    v(vc, p, at(rail[1], a + w * 1.2 / rail[1], d), 0.1F, 0.1F, grey(55), light, n);
                    v(vc, p, at(rail[1], a - w * 1.2 / rail[1], d), 0.0F, 0.1F, grey(55), light, n);
                }
            }
        }
    }

    private static void drawKeys(Pose p, VertexConsumer vc, int light) {
        double d = 0.10400000000000001;
        float cell = 0.125F;
        int[] tint = new int[]{225, 220, 205};
        float[] n = dir(0.0, 0.0, 1.0);
        double band = 0.13999999999999999;
        int glyph = 0;

        for (int side = -1; side <= 1; side += 2) {
            for (int col = 0; col < 5; col++) {
                double c0 = (Math.PI / 2) + (double)side * (0.1 + (double)col * 0.11);
                double c1 = c0 + (double)side * 0.098;
                double aHi = Math.max(c0, c1);
                double aLo = Math.min(c0, c1);

                for (int row = 0; row < 3; row++) {
                    double rO = 1.41 - (double)row * band - 0.006;
                    double rI = rO - band + 0.012;
                    int g = glyph++ % 39;
                    float u0 = (float)(g % 8) * cell + 0.003F;
                    float v0 = (float)(g / 8) * cell + 0.003F;
                    float w = cell - 0.006F;
                    v(vc, p, at(rO, aHi, d), u0, v0, tint, light, n);
                    v(vc, p, at(rO, aLo, d), u0 + w, v0, tint, light, n);
                    v(vc, p, at(rI, aLo, d), u0 + w, v0 + w, tint, light, n);
                    v(vc, p, at(rI, aHi, d), u0, v0 + w, tint, light, n);
                }
            }
        }
    }

    private static void drawEmblem(Pose p, VertexConsumer vc, int[] c, int light, double grow, double lift, double f0, double f1) {
        double d = 0.1 + lift;
        double rOuter = 1.47;
        double rTip = 0.9500000000000001;
        double wOuter = 0.115 * grow;
        double wTip = 0.03 * grow;
        double ro = rOuter + (rTip - rOuter) * f0;
        double ri = rOuter + (rTip - rOuter) * f1;
        double wo = wOuter + (wTip - wOuter) * f0;
        double wi = wOuter + (wTip - wOuter) * f1;
        float[] n = new float[]{0.0F, 1.0F, 0.0F};
        double[][] q = new double[][]{
            at(ro, (Math.PI / 2) + wo / ro, d), at(ro, (Math.PI / 2) - wo / ro, d), at(ri, (Math.PI / 2) - wi / ri, d), at(ri, (Math.PI / 2) + wi / ri, d)
        };

        for (double[] pt : q) {
            v(vc, p, pt, 0.5F, 0.5F, c, light, n);
        }
    }

    public boolean shouldRenderOffScreen(CurvedDhdBlockEntity be) {
        return true;
    }
}
