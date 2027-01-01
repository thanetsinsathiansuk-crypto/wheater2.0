package com.apocalypse.storm.client;

import com.apocalypse.storm.FallingEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.phys.Vec3;

public class FallingRenderer extends BaseRenderer<FallingEntity> {
    public FallingRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(FallingEntity e, float yaw, float pt, PoseStack stack, MultiBufferSource buffers, int light) {
        double t = e.tickCount + pt;
        Vec3 dir = e.direction();
        Vec3 back = dir.scale(-1);
        Vec3 u = dir.cross(new Vec3(1, 0, 0)).normalize();
        Vec3 v = dir.cross(u).normalize();
        double r = e.size();
        stack.pushPose();
        boolean far = distance(e) > 100;

        if (e.isMeteor()) {
            Mesh m = new Mesh(buffers.getBuffer(RenderType.entityTranslucent(WHITE)), stack, false);
            m.sphere(Vec3.ZERO, r, r, r, far ? 10 : 16, far ? 18 : 28, 0x77777A, 1F, 0.09, dir, 0xFF6A00);
            for (int i = 0; i < 10; i++) {
                double d = r * 1.5 + i * r * 0.4;
                double a = i * 2.1 + t * 0.15;
                Vec3 p = back.scale(d).add(u.scale(Math.cos(a) * 5)).add(v.scale(Math.sin(a) * 5));
                m.ball(p, r / 3 + i * 0.4, 4, 0x2E2A28, 0.5F - i * 0.045F);
            }
        } else {
            Mesh m = new Mesh(buffers.getBuffer(RenderType.entityTranslucent(WHITE)), stack, false);
            double wobble = Math.sin(t * 0.25) * 0.9;
            int[] tint = {0x3F9BFF, 0xD0F4FF, 0x6BE02A};
            int[] core = {0x1656C8, 0x8CCFF0, 0x2E8A10};
            m.sphere(Vec3.ZERO, r * 0.55, r * 0.55, r * 0.55, 8, 14, core[e.kind()], 0.75F, 0.03, null, 0);
            m.sphere(Vec3.ZERO, r + wobble, r - wobble, r + wobble, far ? 10 : 16, far ? 18 : 28, tint[e.kind()], 0.45F, 0.015, dir, 0xD8F4FF);
            m.ball(new Vec3(5, 7, 4), 3, 6, 0xFFFFFF, 0.6F);
            for (int i = 0; i < 20; i++) {
                double d = 14 + (i * 3.7 + t * 1.5) % 45;
                double a = i * 2.4;
                Vec3 p = back.scale(d).add(u.scale(Math.cos(a) * (6 + i % 7))).add(v.scale(Math.sin(a) * (6 + i % 7)));
                m.ball(p, 0.5 + (i % 4) * 0.3, 4, tint[e.kind()], 0.7F);
            }
        }

        // air tearing effect
        Mesh g = new Mesh(buffers.getBuffer(RenderType.lightning()), stack, true);
        int hot = e.isMeteor() ? 0xFF7A10 : e.kind() == FallingEntity.ACID ? 0xC8FF80 : 0xCFEFFF;
        int outer = e.isMeteor() ? 0xFF2A00 : 0x4DA8FF;
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * 2 * i / 10 + t * 0.07;
            Vec3 ring = u.scale(Math.cos(a)).add(v.scale(Math.sin(a)));
            double len = 35 + 12 * Math.sin(t * 0.5 + i * 2.3);
            Vec3 start = ring.scale(r * 1.05);
            Vec3 end = ring.scale(r * 0.5).add(back.scale(len * r / 15 + r));
            g.tube(start, end, e.isMeteor() ? 2.4 : 0.8, 0.05, 5, (i % 2 == 0) ? hot : outer, 0.4F);
        }
        for (int i = 0; i < 4; i++) {
            double phase = (t * 0.04 + i * 0.25) % 1.0;
            g.torus(back.scale(phase * r * 3), dir, r * (1.1 + phase * 0.5), 0.7, 24, 4, hot, (float) (0.5 * (1 - phase)));
        }
        // curved compression cap in front
        g.torus(dir.scale(r * 0.75), dir, r * 0.85, 1.0, 24, 4, hot, 0.5F);
        g.torus(dir.scale(r * 1.08), dir, r * 0.45, 0.8, 20, 4, outer, 0.5F);
        if (e.isMeteor()) {
            g.sphere(dir.scale(2), r * 1.1, r * 1.1, r * 1.1, 8, 16, 0xFF4A00, 0.18F, 0.06, null, 0);
        }
        stack.popPose();
    }
}
