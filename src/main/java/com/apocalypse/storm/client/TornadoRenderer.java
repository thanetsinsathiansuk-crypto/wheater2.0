package com.apocalypse.storm.client;

import com.apocalypse.storm.TornadoEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.phys.Vec3;

public class TornadoRenderer extends BaseRenderer<TornadoEntity> {
    private static final double HEIGHT = 1000;

    public TornadoRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static Vec3 point(double k, double angle, double scale, double t) {
        double radius = (18 + 82 * Math.pow(k, 0.8)) * scale * (1 + 0.08 * Math.sin(angle * 5 + k * 60 - t * 0.4));
        double swayX = Math.sin(t * 0.03 + k * 9) * 25 * k;
        double swayZ = Math.cos(t * 0.023 + k * 7) * 25 * k;
        return new Vec3(swayX + Math.cos(angle) * radius, k * HEIGHT, swayZ + Math.sin(angle) * radius);
    }

    @Override
    public void render(TornadoEntity e, float yaw, float pt, PoseStack stack, MultiBufferSource buffers, int light) {
        if (e.isDown()) return;
        double t = e.tickCount + pt + e.getId() * 13;
        int[][] palette = {{0x24262B, 0x60646E, 0xB9C0CC}, {0x7A1500, 0xFF6A10, 0xFFD040},
                {0x08336E, 0x2E86E0, 0xC8ECFF}, {0x251548, 0x6A48B8, 0xE0C8FF}};
        int[] c = palette[e.kind()];
        boolean far = distance(e) > 110;
        int rings = far ? 30 : 46;
        int segments = far ? 14 : 22;
        Mesh m = new Mesh(buffers.getBuffer(RenderType.entityTranslucent(WHITE)), stack, false);

        for (int layer = 0; layer < 2; layer++) {
            double scale = layer == 0 ? 0.65 : 1.0;
            double spin = t * (layer == 0 ? 0.3 : 0.18);
            for (int i = 0; i < rings; i++) {
                // more rings near the ground where the player looks
                double k0 = Math.pow((double) i / rings, 1.6);
                double k1 = Math.pow((double) (i + 1) / rings, 1.6);
                for (int j = 0; j < segments; j++) {
                    double a0 = Math.PI * 2 * j / segments + spin;
                    double a1 = Math.PI * 2 * (j + 1) / segments + spin;
                    double band = 0.8 + 0.35 * Math.sin(j * 1.3 + i * 0.7 + layer);
                    m.quad(point(k0, a0 + i * 0.22, scale, t), point(k0, a1 + i * 0.22, scale, t),
                            point(k1, a1 + (i + 1) * 0.22, scale, t), point(k1, a0 + (i + 1) * 0.22, scale, t),
                            Mesh.shade(c[layer], band), layer == 0 ? 0.92F : 0.45F);
                }
            }
        }
        for (int s = 0; s < 4; s++) {
            Vec3 prev = null;
            for (int i = 0; i <= 50; i++) {
                double k = Math.pow(i / 50.0, 1.6);
                Vec3 p = point(k, s * 1.5708 + i * 0.4 + t * 0.35, 1.12, t);
                if (prev != null) m.tube(prev, p, 1.6, 1.6, 3, c[2], 0.45F);
                prev = p;
            }
        }
        int debris = far ? 20 : 45;
        for (int i = 0; i < debris; i++) {
            double h = (i * 37.7 + t * 0.9) % 180;
            Vec3 p = point(h / HEIGHT, i * 2.4 + t * 0.2, 1.2 + (i % 5) * 0.1, t);
            double r = 1.0 + (i % 4) * 0.6;
            m.sphere(p, r, r, r, 3, 5, e.kind() == TornadoEntity.NORMAL ? 0x4A3524 : c[2], 1F, 0.3, null, 0);
        }
        for (int i = 0; i < 16; i++) {
            double a = i * 0.3927 + t * 0.1;
            double d = 24 + 5 * Math.sin(i * 2 + t * 0.1);
            m.ball(new Vec3(Math.cos(a) * d, 3, Math.sin(a) * d), 8, 4, Mesh.mix(c[1], 0x7A6C5A, 0.6), 0.35F);
        }
        if (e.kind() == TornadoEntity.ELECTRIC && ((int) t / 4) % 3 == 0) {
            Mesh g = new Mesh(buffers.getBuffer(RenderType.lightning()), stack, true);
            for (int b = 0; b < 3; b++) {
                Vec3 prev = point(0, b * 2.1 + t, 1.1, t);
                for (int i = 1; i <= 10; i++) {
                    Vec3 p = point(i * 0.025, b * 2.1 + i * 1.7 + (int) t, 1.1, t);
                    g.tube(prev, p, 1.0, 1.0, 4, 0xB070FF, 0.8F);
                    prev = p;
                }
            }
        }
    }
}
