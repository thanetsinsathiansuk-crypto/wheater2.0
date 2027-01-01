package com.apocalypse.storm.client;

import com.apocalypse.storm.EventEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.phys.Vec3;

public class EventRenderer extends BaseRenderer<EventEntity> {
    public EventRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EventEntity e, float yaw, float pt, PoseStack stack, MultiBufferSource buffers, int light) {
        double t = e.tickCount + pt;
        double grow = Math.max(0, Math.min(1, Math.min(t / 40, (EventEntity.LIFE - t) / 40)));
        Mesh m = new Mesh(buffers.getBuffer(RenderType.entityTranslucent(WHITE)), stack, false);
        if (e.isQuake()) {
            for (int i = 0; i < 36; i++) {
                double a = i * 2.39996;
                double d = 5 + (i * 7) % 36;
                double up = grow * (3 + i % 6) * Math.abs(Math.sin(t * 0.12 + i));
                Vec3 base = new Vec3(Math.cos(a) * d, -1, Math.sin(a) * d);
                m.tube(base, base.add(Math.sin(i), up, Math.cos(i)), 2.2, 0.4, 5, 0x5A524A, 1F);
            }
        } else {
            m.ball(Vec3.ZERO, 7 * grow, 12, 0x050008, 1F);
            for (int i = 0; i < 40; i++) {
                double phase = (i * 0.137 + t * 0.012) % 1.0;
                double a = i * 2.4 + phase * 9;
                double d = (1 - phase) * 35 + 7;
                m.ball(new Vec3(Math.cos(a) * d, Math.sin(i) * d * 0.2, Math.sin(a) * d), 0.8, 3, 0x6A5A70, (float) grow);
            }
        }
        Mesh g = new Mesh(buffers.getBuffer(RenderType.lightning()), stack, true);
        if (e.isQuake()) {
            for (int k = 0; k < 9; k++) {
                Vec3 p = new Vec3(0, 0.3, 0);
                for (int s = 1; s <= 7; s++) {
                    double a = k * 0.698 + Math.sin(k * 5 + s * 3) * 0.25;
                    Vec3 q = new Vec3(Math.cos(a) * s * 6, 0.3, Math.sin(a) * s * 6);
                    g.tube(p, q, 0.9 * grow, 0.6 * grow, 4, 0xFF5A10, 0.7F);
                    p = q;
                }
            }
        } else {
            Vec3 axis = new Vec3(0.25, 1, 0.1);
            for (int i = 0; i < 4; i++) {
                g.torus(Vec3.ZERO, axis, (10 + i * 4) * grow, 1.4 - i * 0.25, 36, 5,
                        Mesh.mix(0xFFD080, 0x7020FF, i / 3.0), 0.7F - i * 0.12F);
            }
            g.ball(Vec3.ZERO, 9 * grow, 10, 0x7A30FF, 0.2F);
        }
    }
}
