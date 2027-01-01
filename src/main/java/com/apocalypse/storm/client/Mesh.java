package com.apocalypse.storm.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Procedural 3D geometry. glow = additive lightning layer, otherwise translucent entity layer. */
public class Mesh {
    private static final int FULL_BRIGHT = 0xF000F0;
    private final VertexConsumer vc;
    private final Matrix4f pose;
    private final Matrix3f normal;
    private final boolean glow;

    public Mesh(VertexConsumer vc, PoseStack stack, boolean glow) {
        this.vc = vc;
        this.pose = stack.last().pose();
        this.normal = stack.last().normal();
        this.glow = glow;
    }

    private void vertex(Vec3 p, float r, float g, float b, float a) {
        if (glow) {
            vc.vertex(pose, (float) p.x, (float) p.y, (float) p.z).color(r, g, b, a).endVertex();
        } else {
            vc.vertex(pose, (float) p.x, (float) p.y, (float) p.z).color(r, g, b, a).uv(0.5F, 0.5F)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(FULL_BRIGHT)
                    .normal(normal, 0F, 1F, 0F).endVertex();
        }
    }

    public void quad(Vec3 p1, Vec3 p2, Vec3 p3, Vec3 p4, int rgb, float alpha) {
        float r = ((rgb >> 16) & 255) / 255F;
        float g = ((rgb >> 8) & 255) / 255F;
        float b = (rgb & 255) / 255F;
        float a = Mth.clamp(alpha, 0F, 1F);
        vertex(p1, r, g, b, a);
        vertex(p2, r, g, b, a);
        vertex(p3, r, g, b, a);
        vertex(p4, r, g, b, a);
        if (glow) {
            vertex(p4, r, g, b, a);
            vertex(p3, r, g, b, a);
            vertex(p2, r, g, b, a);
            vertex(p1, r, g, b, a);
        }
    }

    public static int shade(int rgb, double k) {
        int r = (int) Mth.clamp(((rgb >> 16) & 255) * k, 0, 255);
        int g = (int) Mth.clamp(((rgb >> 8) & 255) * k, 0, 255);
        int b = (int) Mth.clamp((rgb & 255) * k, 0, 255);
        return (r << 16) | (g << 8) | b;
    }

    public static int mix(int a, int b, double t) {
        t = Mth.clamp(t, 0, 1);
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    private static Vec3 side(Vec3 axis) {
        Vec3 ref = Math.abs(axis.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        return axis.cross(ref).normalize();
    }

    public void tube(Vec3 a, Vec3 b, double ra, double rb, int sides, int rgb, float alpha) {
        Vec3 axis = b.subtract(a).normalize();
        Vec3 u = side(axis);
        Vec3 v = axis.cross(u);
        for (int i = 0; i < sides; i++) {
            double t0 = Math.PI * 2 * i / sides;
            double t1 = Math.PI * 2 * (i + 1) / sides;
            Vec3 d0 = u.scale(Math.cos(t0)).add(v.scale(Math.sin(t0)));
            Vec3 d1 = u.scale(Math.cos(t1)).add(v.scale(Math.sin(t1)));
            int c = shade(rgb, 0.85 + 0.15 * Math.cos(t0));
            quad(a.add(d0.scale(ra)), a.add(d1.scale(ra)), b.add(d1.scale(rb)), b.add(d0.scale(rb)), c, alpha);
        }
    }

    /** Ellipsoid with optional rocky noise. heat blends colour on the side facing dir. */
    public void sphere(Vec3 c, double rx, double ry, double rz, int stacks, int slices,
                       int rgb, float alpha, double noise, Vec3 heatDir, int heatColor) {
        Vec3[][] p = new Vec3[stacks + 1][slices + 1];
        Vec3[][] n = new Vec3[stacks + 1][slices + 1];
        for (int i = 0; i <= stacks; i++) {
            double phi = Math.PI * i / stacks;
            for (int j = 0; j <= slices; j++) {
                double th = Math.PI * 2 * (j % slices) / slices;
                Vec3 d = new Vec3(Math.sin(phi) * Math.cos(th), Math.cos(phi), Math.sin(phi) * Math.sin(th));
                double bump = (i == 0 || i == stacks) ? 1.0
                        : 1.0 + noise * (Math.sin(i * 2.7 + (j % slices) * 1.9) * 0.6 + Math.sin(i * 5.3 - (j % slices) * 3.1) * 0.4);
                n[i][j] = d;
                p[i][j] = c.add(d.x * rx * bump, d.y * ry * bump, d.z * rz * bump);
            }
        }
        Vec3 sun = new Vec3(0.4, 0.8, 0.3).normalize();
        for (int i = 0; i < stacks; i++) {
            for (int j = 0; j < slices; j++) {
                Vec3 d = n[i][j];
                int col = shade(rgb, 0.7 + 0.35 * d.dot(sun) + noise * Math.sin(i * 7.1 + j * 4.3));
                if (heatDir != null) col = mix(col, heatColor, (d.dot(heatDir) + 0.15) * 1.2);
                quad(p[i][j], p[i + 1][j], p[i + 1][j + 1], p[i][j + 1], col, alpha);
            }
        }
    }

    public void ball(Vec3 c, double r, int detail, int rgb, float alpha) {
        sphere(c, r, r, r, detail, detail * 2, rgb, alpha, 0, null, 0);
    }

    /** Ring around any axis. */
    public void torus(Vec3 c, Vec3 axis, double major, double minor, int segments, int sides, int rgb, float alpha) {
        Vec3 w = axis.normalize();
        Vec3 u = side(w);
        Vec3 v = w.cross(u);
        for (int i = 0; i < segments; i++) {
            double a0 = Math.PI * 2 * i / segments;
            double a1 = Math.PI * 2 * (i + 1) / segments;
            Vec3 d0 = u.scale(Math.cos(a0)).add(v.scale(Math.sin(a0)));
            Vec3 d1 = u.scale(Math.cos(a1)).add(v.scale(Math.sin(a1)));
            for (int j = 0; j < sides; j++) {
                double b0 = Math.PI * 2 * j / sides;
                double b1 = Math.PI * 2 * (j + 1) / sides;
                Vec3 p00 = c.add(d0.scale(major + minor * Math.cos(b0))).add(w.scale(minor * Math.sin(b0)));
                Vec3 p10 = c.add(d1.scale(major + minor * Math.cos(b0))).add(w.scale(minor * Math.sin(b0)));
                Vec3 p11 = c.add(d1.scale(major + minor * Math.cos(b1))).add(w.scale(minor * Math.sin(b1)));
                Vec3 p01 = c.add(d0.scale(major + minor * Math.cos(b1))).add(w.scale(minor * Math.sin(b1)));
                quad(p00, p10, p11, p01, shade(rgb, 0.85 + 0.15 * Math.sin(b0)), alpha);
            }
        }
    }
}
