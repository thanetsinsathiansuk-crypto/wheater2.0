package com.apocalypse.storm.client;

import com.apocalypse.storm.ImpactEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.phys.Vec3;

public class ImpactRenderer extends BaseRenderer<ImpactEntity> {
    private static final Vec3 UP = new Vec3(0, 1, 0);

    public ImpactRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ImpactEntity e, float yaw, float pt, PoseStack stack, MultiBufferSource buffers, int light) {
        double t = e.tickCount + pt;
        double life = Math.min(1.0, t / ImpactEntity.LIFE);
        double spread = Math.min(1.0, t / ImpactEntity.SPREAD);
        double radius = ImpactEntity.RADIUS * spread;
        float fade = (float) (1 - life);
        stack.pushPose();
        stack.scale(e.scale(), e.scale(), e.scale());
        Mesh m = new Mesh(buffers.getBuffer(RenderType.entityTranslucent(WHITE)), stack, false);
        if (e.isFire()) fire(m, buffers, stack, t, life, radius, fade);
        else water(m, t, spread, radius, fade, e.kind());
        stack.popPose();
    }

    private static void water(Mesh m, double t, double spread, double radius, float fade, int kind) {
        int segments = 40;
        int deep = kind == 1 ? 0x70B8E8 : kind == 2 ? 0x2E8A10 : 0x0F4FB8;
        double height = 7 * (1 - spread * 0.5) * Math.min(1.0, fade * 2);
        // curved wave wall built from profile slices
        double[][] profile = {{-6, 0}, {-3, 0.35}, {-1, 0.8}, {0, 1.0}, {1.2, 0.85}, {1.6, 0.5}, {1.0, 0}};
        for (int i = 0; i < segments; i++) {
            double a0 = Math.PI * 2 * i / segments;
            double a1 = Math.PI * 2 * (i + 1) / segments;
            double h0 = height * (1 + 0.25 * Math.sin(a0 * 9 + t * 0.4));
            double h1 = height * (1 + 0.25 * Math.sin(a1 * 9 + t * 0.4));
            for (int k = 0; k < profile.length - 1; k++) {
                double r0 = Math.max(0, radius + profile[k][0]);
                double r1 = Math.max(0, radius + profile[k + 1][0]);
                int color = Mesh.mix(deep, 0xE8FAFF, profile[k + 1][1] - 0.25);
                m.quad(new Vec3(Math.cos(a0) * r0, profile[k][1] * h0, Math.sin(a0) * r0),
                        new Vec3(Math.cos(a1) * r0, profile[k][1] * h1, Math.sin(a1) * r0),
                        new Vec3(Math.cos(a1) * r1, profile[k + 1][1] * h1, Math.sin(a1) * r1),
                        new Vec3(Math.cos(a0) * r1, profile[k + 1][1] * h0, Math.sin(a0) * r1),
                        color, 0.75F * Math.min(1F, fade * 1.8F));
            }
        }
        // foam on the crest and inner ripples
        for (int i = 0; i < 30; i++) {
            double a = Math.PI * 2 * i / 30;
            m.ball(new Vec3(Math.cos(a) * radius, height + Math.sin(i * 3 + t * 0.5), Math.sin(a) * radius),
                    0.9, 4, 0xF2FCFF, 0.8F * fade);
        }
        for (int i = 1; i <= 3; i++) {
            m.torus(new Vec3(0, 0.4, 0), UP, radius * i / 4.0, 0.5, 36, 4, 0x8FD0FF, 0.7F * fade);
        }
        // splash crown and flying droplets
        if (t < 45) {
            double rise = Math.sin(Math.PI * t / 45);
            m.tube(Vec3.ZERO, new Vec3(0, 28 * rise, 0), 7 * (1 - t / 60), 1.0, 20, 0x8CCBFF, 0.55F);
            for (int i = 0; i < 16; i++) {
                double a = Math.PI * 2 * i / 16;
                Vec3 base = new Vec3(Math.cos(a) * 6, 0, Math.sin(a) * 6);
                Vec3 tip = new Vec3(Math.cos(a) * (9 + t * 0.25), 15 * rise, Math.sin(a) * (9 + t * 0.25));
                m.tube(base, tip, 2.2, 0.2, 8, 0xBFE6FF, 0.65F);
            }
        }
        for (int i = 0; i < 36; i++) {
            double a = i * 2.39996;
            double d = t * (0.2 + (i % 9) * 0.07);
            double y = t * (0.7 + (i % 5) * 0.2) - 0.022 * t * t;
            if (y < 0) continue;
            m.ball(new Vec3(Math.cos(a) * d, y, Math.sin(a) * d), 0.4 + (i % 3) * 0.35, 4, 0xB5E2FF, 0.8F * fade);
        }
    }

    private static void fire(Mesh m, MultiBufferSource buffers, PoseStack stack, double t, double life,
                             double radius, float fade) {
        // mushroom cloud
        double rise = Math.min(1.0, t / 50.0);
        for (int i = 0; i < 10; i++) {
            m.ball(new Vec3(Math.sin(i * 2 + t * 0.05), i * 3.5 * rise, Math.cos(i * 3)), 4 + (i % 3), 7,
                    Mesh.mix(0xFF7A10, 0x2B2523, life * 1.6), 0.8F * fade);
        }
        for (int i = 0; i < 14; i++) {
            double a = i * 2.39996 + t * 0.02;
            double d = (i % 3) * 5.5 * rise + 3;
            m.ball(new Vec3(Math.cos(a) * d, 35 * rise + Math.sin(i * 5) * 3, Math.sin(a) * d), 6.5, 7,
                    Mesh.mix(0xFFA020, 0x35302E, life * 1.5 - (i % 4) * 0.05), 0.75F * fade);
        }
        // flying rocks
        for (int i = 0; i < 30; i++) {
            double a = i * 2.39996;
            double d = t * (0.25 + (i % 8) * 0.08);
            double y = t * (0.9 + (i % 6) * 0.2) - 0.03 * t * t;
            if (y < 0) continue;
            double s = 0.5 + (i % 4) * 0.4;
            m.sphere(new Vec3(Math.cos(a) * d, y, Math.sin(a) * d), s, s, s, 4, 6, 0x4A4440, 1F, 0.3, null, 0);
        }

        Mesh g = new Mesh(buffers.getBuffer(RenderType.lightning()), stack, true);
        if (t < 30) {
            float a = (float) (1 - t / 30.0);
            g.ball(Vec3.ZERO, 5 + t * 0.35, 7, 0xFFF2B0, 0.8F * a);
            g.ball(Vec3.ZERO, 8 + t * 0.6, 8, 0xFF8A10, 0.45F * a);
            g.ball(Vec3.ZERO, 11 + t * 0.7, 8, 0xFF2A00, 0.2F * a);
        }
        g.torus(new Vec3(0, 1, 0), UP, radius, 2.0, 40, 5, 0xFF8A20, 0.8F * fade);
        g.torus(new Vec3(0, 4, 0), UP, radius * 0.75, 1.0, 36, 4, 0xFFD060, 0.6F * fade);
        g.sphere(Vec3.ZERO, radius, radius * 0.5, radius, 8, 20, 0xFF6010, 0.15F * fade, 0.03, null, 0);
    }
}
