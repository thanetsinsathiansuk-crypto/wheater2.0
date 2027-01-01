package com.apocalypse.storm.client;

import com.apocalypse.storm.LightningEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

public class LightningRenderer extends BaseRenderer<LightningEntity> {
    public LightningRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(LightningEntity e, float yaw, float pt, PoseStack stack, MultiBufferSource buffers, int light) {
        float age = e.tickCount + pt;
        Mesh m = new Mesh(buffers.getBuffer(RenderType.lightning()), stack, true);
        embers(m, e.getId(), age);
        if (age > LightningEntity.BOLT) return;
        float fade = Math.max(0F, 1F - age / LightningEntity.BOLT);
        float flicker = fade * (((int) age % 3 == 1) ? 0.55F : 1F);

        // inner layers first, outer glow last
        double[] widths = {1.0, 2.2, 3.8};
        int[] colors = {0xF6E8FF, 0xB070FF, 0x6A12D8};
        float[] alphas = {0.95F, 0.35F, 0.14F};
        for (int layer = 0; layer < 3; layer++) {
            Random rnd = new Random(e.getId() * 341873L + ((int) age / 6));
            Vec3 prev = Vec3.ZERO;
            for (int i = 1; i <= 20; i++) {
                Vec3 next = new Vec3((rnd.nextDouble() - 0.5) * 18, i * 10, (rnd.nextDouble() - 0.5) * 18);
                double r = (1.4 + i * 0.07) * widths[layer];
                m.tube(prev, next, r, r, 6, colors[layer], alphas[layer] * flicker);
                if (i % 2 == 0) branch(m, rnd, next, widths[layer] * 0.6, colors[layer], alphas[layer] * flicker);
                prev = next;
            }
            // roots crawling over the ground
            for (int k = 0; k < 8; k++) {
                Vec3 p = new Vec3(0, 0.5, 0);
                double a = Math.PI * 2 * k / 8 + rnd.nextDouble() * 0.5;
                for (int s = 1; s <= 5; s++) {
                    Vec3 q = new Vec3(Math.cos(a) * s * 5 + (rnd.nextDouble() - 0.5) * 4, 0.5 + rnd.nextDouble() * 3,
                            Math.sin(a) * s * 5 + (rnd.nextDouble() - 0.5) * 4);
                    m.tube(p, q, 0.5 * widths[layer], 0.4 * widths[layer], 4, colors[layer], alphas[layer] * flicker);
                    p = q;
                }
            }
        }
        m.ball(new Vec3(0, 1, 0), 3 + age * 0.3, 8, 0xFFFFFF, 0.5F * fade);
        m.ball(new Vec3(0, 1, 0), 7 + age * 0.6, 10, 0x8A3CFF, 0.2F * fade);
        m.torus(new Vec3(0, 1, 0), new Vec3(0, 1, 0), 4 + age * 0.9, 1.2, 48, 6, 0xC090FF, 0.6F * fade);
    }

    /** Glowing cracks and 3D flames left on the ground. */
    private static void embers(Mesh m, int seed, float age) {
        float fade = Math.max(0F, Math.min(1F, (LightningEntity.LIFE - age) / 60F));
        Random rnd = new Random(seed * 7919L);
        for (int k = 0; k < 7; k++) {
            Vec3 p = new Vec3(0, 0.15, 0);
            double a = Math.PI * 2 * k / 7 + rnd.nextDouble();
            for (int s = 1; s <= 4; s++) {
                Vec3 q = new Vec3(Math.cos(a) * s * 5 + rnd.nextDouble() * 4 - 2, 0.15, Math.sin(a) * s * 5 + rnd.nextDouble() * 4 - 2);
                m.tube(p, q, 0.3, 0.2, 3, 0xB040FF, 0.7F * fade);
                p = q;
            }
            double flame = 2 + Math.sin(age * 0.5 + k * 2) * 0.8;
            Vec3 base = p.scale(0.6);
            m.tube(base, base.add(0, flame, 0), 1.1, 0.05, 5, 0xFF6A10, 0.5F * fade);
            m.tube(base, base.add(0, flame * 0.6, 0), 0.5, 0.05, 4, 0xFFE060, 0.7F * fade);
        }
    }

    private static void branch(Mesh m, Random rnd, Vec3 from, double width, int color, float alpha) {
        double a = rnd.nextDouble() * Math.PI * 2;
        Vec3 p = from;
        for (int i = 0; i < 4; i++) {
            Vec3 q = p.add(Math.cos(a) * 6 + (rnd.nextDouble() - 0.5) * 4, -3 - rnd.nextDouble() * 6,
                    Math.sin(a) * 6 + (rnd.nextDouble() - 0.5) * 4);
            m.tube(p, q, width * (1.3 - i * 0.28), width * (1.0 - i * 0.24), 4, color, alpha);
            p = q;
        }
    }
}
