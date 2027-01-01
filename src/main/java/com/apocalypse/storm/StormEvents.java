package com.apocalypse.storm;

import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraft.util.Mth;
import net.minecraft.server.MinecraftServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = ApocalypseStorm.MODID)
public class StormEvents {
    private static final int TORNADOES = 2;

    public static double windAngle(long time) {
        return time * 0.001;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) Destruction.heal(event.getServer().getTickCount(), false);
    }

    @SubscribeEvent
    public static void onStop(ServerStoppingEvent event) {
        Destruction.heal(0, true);
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof Player && event.getLevel() instanceof ServerLevel level) {
            StormData.get(level).add(event.getPos());
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        StormData settings = StormData.get(level.getServer().overworld());
        if (!settings.enabled) return;
        long time = level.getGameTime();
        if (level.dimension() == Level.OVERWORLD && time % 100 == 0) level.setWeatherParameters(1000000, 0, false, false);

        List<ServerPlayer> players = level.players();
        if (players.isEmpty()) return;
        RandomSource random = level.random;
        ServerPlayer player = players.get(random.nextInt(players.size()));
        double rate = settings.frequency == 0 ? 2.0 : settings.frequency == 2 ? 0.6 : 1.0;

        if (time % (long) (35 * rate) == 0) {
            Vec3 at = ground(level, around(player, random, 20, 90));
            if (at != null) {
                LightningEntity bolt = new LightningEntity(ApocalypseStorm.LIGHTNING.get(), level);
                bolt.setPos(at.x, at.y, at.z);
                level.addFreshEntity(bolt);
            }
        }
        if (time % (long) (100 * rate) == 0) {
            int roll = random.nextInt(10);
            int kind = roll < 6 ? FallingEntity.WATER : roll < 8 ? FallingEntity.ICE : FallingEntity.ACID;
            spawnFalling(level, player, false, kind, 15F);
        }
        if (time % (long) (200 * rate) == 50) spawnFalling(level, player, true, 0, 15F);
        // meteor shower: 30 seconds every 5 minutes, smaller rocks
        long cycle = time % 6000;
        if (cycle >= 3000 && cycle < 3600 && time % 40 == 0) spawnFalling(level, player, true, 0, 6F);
        if (time % 4800 == 2000) rareEvent(level, player, random.nextBoolean());
        if (time % 40 == 0) manageTornadoes(level, players, player, random);
        if (time % 2 == 0) wind(level, players, time);
    }

    private static Vec3 around(Player player, RandomSource random, double min, double max) {
        double a = random.nextDouble() * Math.PI * 2;
        double d = min + random.nextDouble() * (max - min);
        return new Vec3(player.getX() + Math.cos(a) * d, player.getY(), player.getZ() + Math.sin(a) * d);
    }

    private static Vec3 ground(ServerLevel level, Vec3 p) {
        Integer y = Destruction.ground(level, Mth.floor(p.x), Mth.floor(p.z), Mth.floor(p.y));
        return y == null ? null : new Vec3(p.x, y, p.z);
    }

    private static void spawnFalling(ServerLevel level, ServerPlayer player, boolean meteor, int kind, float size) {
        RandomSource random = level.random;
        List<? extends FallingEntity> others = level.getEntities(
                meteor ? ApocalypseStorm.METEOR.get() : ApocalypseStorm.RAIN_DROP.get(), e -> true);
        for (int attempt = 0; attempt < 12; attempt++) {
            Vec3 end = ground(level, around(player, random, 8, 65));
            if (end == null) continue;
            Vec3 centre = end.add(0, size, 0);
            // keep landing spots at least 40 blocks apart
            if (size >= 15F && others.stream().anyMatch(o -> o.target().distanceToSqr(centre) < 40 * 40)) continue;
            boolean roofed = level.dimensionType().hasCeiling();
            double a = random.nextDouble() * Math.PI * 2;
            double offset = roofed ? 30 : 60;
            Vec3 start = end.add(Math.cos(a) * offset, roofed ? 60 : 140, Math.sin(a) * offset);
            FallingEntity body = new FallingEntity(
                    meteor ? ApocalypseStorm.METEOR.get() : ApocalypseStorm.RAIN_DROP.get(), level);
            body.configure(kind, size);
            body.launch(start, centre);
            level.addFreshEntity(body);
            return;
        }
    }

    private static void rareEvent(ServerLevel level, ServerPlayer player, boolean quake) {
        Vec3 at = ground(level, around(player, level.random, 35, 60));
        if (at == null) return;
        EventEntity e = new EventEntity(ApocalypseStorm.EVENT.get(), level);
        e.setQuake(quake);
        e.setPos(at.x, at.y + (quake ? 0 : 20), at.z);
        level.addFreshEntity(e);
        player.displayClientMessage(Component.literal(quake ? "Earthquake!" : "Black hole!"), true);
    }

    private static void manageTornadoes(ServerLevel level, List<ServerPlayer> players, ServerPlayer player, RandomSource random) {
        List<? extends TornadoEntity> all = level.getEntities(ApocalypseStorm.TORNADO.get(), e -> true);
        int alive = 0;
        for (TornadoEntity t : all) {
            boolean near = players.stream().anyMatch(p -> p.distanceToSqr(t.getX(), p.getY(), t.getZ()) < 180 * 180);
            if (near && alive < TORNADOES) alive++; else t.discard();
        }
        if (alive < TORNADOES) {
            Vec3 at = ground(level, around(player, random, 70, 110));
            if (at != null && all.stream().noneMatch(t -> t.distanceToSqr(at.x, t.getY(), at.z) < 90 * 90)) {
                TornadoEntity t = new TornadoEntity(ApocalypseStorm.TORNADO.get(), level);
                t.setKind(random.nextInt(4));
                t.setPos(at.x, at.y, at.z);
                level.addFreshEntity(t);
            }
        }
    }

    public static void attack(ServerPlayer player) {
        for (TornadoEntity t : player.serverLevel().getEntities(ApocalypseStorm.TORNADO.get(), e -> true)) {
            t.attackedBy(player);
        }
    }

    public static void setting(ServerPlayer player, int type, int value) {
        if (!player.server.isSingleplayer() && !player.hasPermissions(2)) return;
        StormData d = StormData.get(player.server.overworld());
        if (type == Network.FREQUENCY) d.frequency = Mth.clamp(value, 0, 2);
        if (type == Network.POWER) d.power = Mth.clamp(value, 0, 2);
        if (type == Network.ENABLED) {
            d.enabled = value == 1;
            if (!d.enabled) clear(player.server);
        }
        d.setDirty();
        player.displayClientMessage(Component.literal("Apocalypse Storm updated"), true);
    }

    private static void clear(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            List<Entity> remove = new ArrayList<>();
            for (Entity e : level.getAllEntities()) {
                if (e instanceof StormEntity) remove.add(e);
            }
            remove.forEach(Entity::discard);
        }
    }

    private static void wind(ServerLevel level, List<ServerPlayer> players, long time) {
        double a = windAngle(time);
        Vec3 push = new Vec3(Math.cos(a) * 0.08, 0, Math.sin(a) * 0.08);
        for (ServerPlayer p : players) {
            for (Entity e : level.getEntities(p, p.getBoundingBox().inflate(48))) {
                if (e instanceof LivingEntity && !(e instanceof Player) && level.canSeeSky(e.blockPosition())) {
                    e.setDeltaMovement(e.getDeltaMovement().add(push));
                    e.hurtMarked = true;
                }
            }
        }
    }
}
