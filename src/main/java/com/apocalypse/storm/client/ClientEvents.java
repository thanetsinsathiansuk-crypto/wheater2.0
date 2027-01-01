package com.apocalypse.storm.client;

import com.apocalypse.storm.ApocalypseStorm;
import com.apocalypse.storm.StormEvents;
import net.minecraftforge.client.event.InputEvent;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.entity.Entity;
import net.minecraft.client.renderer.FogRenderer;
import com.apocalypse.storm.TornadoEntity;
import com.apocalypse.storm.Network;
import com.apocalypse.storm.EventEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ApocalypseStorm.MODID, value = Dist.CLIENT)
public class ClientEvents {
    private static boolean stormy(Level level) {
        return level != null && level.dimension() != Level.NETHER;
    }

    @SubscribeEvent
    public static void fogColor(ViewportEvent.ComputeFogColor event) {
        if (stormy(Minecraft.getInstance().level)) {
            event.setRed(0.09F);
            event.setGreen(0.10F);
            event.setBlue(0.13F);
        }
    }

    /** Push fog far away so the 1000 block tornado stays visible. */
    @SubscribeEvent
    public static void fogDistance(ViewportEvent.RenderFog event) {
        if (stormy(Minecraft.getInstance().level) && event.getType() == FogType.NONE
                && event.getMode() == FogRenderer.FogMode.FOG_TERRAIN) {
            event.setNearPlaneDistance(200F);
            event.setFarPlaneDistance(1600F);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void attack(InputEvent.InteractionKeyMappingTriggered event) {
        if (event.isAttack()) Network.send(Network.ATTACK, 0);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null || player == null || mc.isPaused()) return;
        while (ClientSetup.MENU.consumeClick()) mc.setScreen(new SettingsScreen());
        if (!stormy(level)) return;

        level.setRainLevel(1.0F);
        level.setThunderLevel(1.0F);

        if (player.isSpectator() || player.getAbilities().flying) return;
        boolean outside = level.canSeeSky(player.blockPosition());
        if (outside) {
            double a = StormEvents.windAngle(level.getGameTime());
            player.setDeltaMovement(player.getDeltaMovement().add(Math.cos(a) * 0.03, 0, Math.sin(a) * 0.03));
        }
        // escapable pull around tornadoes and black holes
        for (Entity e : level.entitiesForRendering()) {
            Vec3 to = e.position().subtract(player.position());
            if (e instanceof TornadoEntity t && !t.isDown()) {
                double flat = Math.sqrt(to.x * to.x + to.z * to.z);
                if (flat > 32 && flat < 65) {
                    player.setDeltaMovement(player.getDeltaMovement().add(to.x / flat * 0.035, 0, to.z / flat * 0.035));
                }
            } else if (e instanceof EventEntity ev && to.length() < 45) {
                if (!ev.isQuake()) {
                    player.setDeltaMovement(player.getDeltaMovement().add(to.normalize().scale(0.07)));
                } else if (player.onGround() && level.getGameTime() % 10 == 0) {
                    player.setDeltaMovement(player.getDeltaMovement().add(0, 0.3, 0));
                }
            }
        }
        if (level.getGameTime() % 50 == 0) {
            level.playLocalSound(player.getX(), player.getY() + 3, player.getZ(), SoundEvents.ELYTRA_FLYING,
                    SoundSource.WEATHER, outside ? 0.8F : 0.15F, 0.7F, false);
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (!stormy(level)) return;

        Vec3 cam = event.getCamera().getPosition();
        double t = level.getGameTime() + event.getPartialTick();
        double angle = StormEvents.windAngle(level.getGameTime());
        Vec3 wind = new Vec3(Math.cos(angle), 0, Math.sin(angle));

        PoseStack stack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        RenderType solid = RenderType.entityTranslucent(BaseRenderer.WHITE);

        stack.pushPose();
        Mesh m = new Mesh(buffers.getBuffer(solid), stack, false);
        clouds(m, cam, t);
        stack.popPose();
        buffers.endBatch(solid);

        stack.pushPose();
        Mesh g = new Mesh(buffers.getBuffer(RenderType.lightning()), stack, true);
        windStreaks(g, cam, wind, t, level);
        stack.popPose();
        buffers.endBatch(RenderType.lightning());
    }

    /** Cloud layer plus a rotating storm eye. */
    private static void clouds(Mesh m, Vec3 cam, double t) {
        double cell = 64;
        double drift = t * 0.35;
        long baseX = (long) Math.floor((cam.x - drift) / cell);
        long baseZ = (long) Math.floor(cam.z / cell);
        double height = Math.max(240, cam.y + 60) - cam.y;
        for (long i = baseX - 3; i <= baseX + 3; i++) {
            for (long j = baseZ - 3; j <= baseZ + 3; j++) {
                long h = (i * 73428767L) ^ (j * 912931L);
                int k = (int) Math.floorMod(h, 1000L);
                Vec3 c = new Vec3(i * cell + drift - cam.x + (k % 17), height + (k % 19), j * cell - cam.z + (k % 23));
                m.sphere(c, 44, 12, 42, 5, 9, Mesh.shade(0x2C2F37, 0.75 + (k % 10) * 0.05), 0.92F, 0.18, null, 0);
            }
        }
        for (int arm = 0; arm < 4; arm++) {
            for (int s = 1; s <= 12; s++) {
                double a = arm * Math.PI / 2 + s * 0.38 - t * 0.012;
                double d = s * 13;
                Vec3 c = new Vec3(Math.cos(a) * d, height - 28 + s, Math.sin(a) * d);
                m.sphere(c, 6 + s, 5, 6 + s, 4, 8, Mesh.shade(0x484C58, 1.2 - s * 0.05), 0.75F, 0.2, null, 0);
            }
        }
    }

    /** Twisting 3D wind ribbons around the player. */
    private static void windStreaks(Mesh g, Vec3 cam, Vec3 wind, double t, ClientLevel level) {
        Vec3 side = new Vec3(-wind.z, 0, wind.x);
        if (!level.canSeeSky(net.minecraft.core.BlockPos.containing(cam))) return;
        for (int i = 0; i < 28; i++) {
            double along = ((i * 17.3 + t * 3.5) % 100) - 50;
            double across = Math.sin(i * 12.9898) * 35;
            double y = Math.sin(i * 4.1414) * 12 + 5;
            Vec3 head = wind.scale(along).add(side.scale(across)).add(0, y, 0);
            Vec3 prev = head;
            for (int s = 1; s <= 8; s++) {
                Vec3 p = head.add(wind.scale(-s * 1.4)).add(side.scale(Math.sin(s * 0.7 + t * 0.2 + i) * 0.8))
                        .add(0, Math.cos(s * 0.6 + t * 0.2 + i) * 0.5, 0);
                g.tube(prev, p, 0.09 * (1 - s / 9.0), 0.09 * (1 - (s + 1) / 10.0), 4, 0xC8D4E6, 0.22F);
                prev = p;
            }
        }
    }
}
