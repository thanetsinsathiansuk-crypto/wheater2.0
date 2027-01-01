package com.apocalypse.storm;

import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class TornadoEntity extends StormEntity {
    public static final int NORMAL = 0, FIRE = 1, WATER = 2, ELECTRIC = 3;
    public static final float MAX_HEALTH = 200F;

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(TornadoEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DOWN = SynchedEntityData.defineId(TornadoEntity.class, EntityDataSerializers.BOOLEAN);

    private double heading;
    private float health = MAX_HEALTH;
    private int reviveIn;
    private long lastHit;
    private final Set<UUID> caught = new HashSet<>();

    public TornadoEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.heading = level.random.nextDouble() * Math.PI * 2;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, NORMAL);
        entityData.define(DOWN, false);
    }

    public int kind() { return entityData.get(KIND); }

    public void setKind(int kind) { entityData.set(KIND, kind); }

    public boolean isDown() { return entityData.get(DOWN); }

    public void attackedBy(ServerPlayer p) {
        if (isDown() || level().getGameTime() - lastHit < 5) return;
        double dx = p.getX() - getX();
        double dz = p.getZ() - getZ();
        if (!caught.contains(p.getUUID()) && dx * dx + dz * dz > 55 * 55) return;
        lastHit = level().getGameTime();
        health -= (float) Math.max(1.0, p.getAttributeValue(Attributes.ATTACK_DAMAGE));
        p.displayClientMessage(Component.literal("Tornado HP " + Math.max(0, Mth.ceil(health)) + " / 200"), true);
        level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1F, 0.6F);
        if (health <= 0) defeat();
    }

    private void defeat() {
        entityData.set(DOWN, true);
        reviveIn = 600;
        if (level() instanceof ServerLevel server) {
            for (UUID id : caught) {
                if (server.getEntity(id) instanceof LivingEntity e) release(e);
            }
            for (ServerPlayer p : server.players()) {
                if (caught.contains(p.getUUID())) release(p);
            }
        }
        caught.clear();
    }

    private void release(LivingEntity e) {
        e.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 300, 0, false, false, false));
        e.resetFallDistance();
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;

        if (isDown()) {
            if (--reviveIn <= 0) {
                health = MAX_HEALTH;
                entityData.set(DOWN, false);
            }
            return;
        }

        heading += (random.nextDouble() - 0.5) * 0.08;
        Player near = server.getNearestPlayer(getX(), getY(), getZ(), 400, false);
        // wander randomly, but turn back before leaving the player's view
        if (near != null && near.distanceToSqr(getX(), near.getY(), getZ()) > 120 * 120) {
            heading = Math.atan2(near.getZ() - getZ(), near.getX() - getX()) + (random.nextDouble() - 0.5);
        }
        double nx = getX() + Math.cos(heading) * 0.1;
        double nz = getZ() + Math.sin(heading) * 0.1;
        Integer g = Destruction.ground(server, Mth.floor(nx), Mth.floor(nz), Mth.floor(getY()));
        double ny = g == null ? getY() : getY() + Mth.clamp(g - getY(), -0.5, 0.5);
        setPos(nx, ny, nz);

        if (tickCount % 60 == 1) {
            server.playSound(null, getX(), getY() + 5, getZ(), SoundEvents.ELYTRA_FLYING, SoundSource.WEATHER, 5.0F, 0.5F);
        }

        AABB box = new AABB(getX() - 40, getY() - 10, getZ() - 40, getX() + 40, getY() + 120, getZ() + 40);
        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, box)) {
            if (!e.isAlive() || e.isSpectator() || (e instanceof Player p && p.isCreative())) continue;
            double dx = e.getX() - getX();
            double dz = e.getZ() - getZ();
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist > (caught.contains(e.getUUID()) ? 45 : 32)) continue;
            caught.add(e.getUUID());
            double h = e.getY() - getY();
            double ux = dist < 0.01 ? 1 : dx / dist;
            double uz = dist < 0.01 ? 0 : dz / dist;
            double radial = Mth.clamp((26 - dist) * 0.08, -0.6, 0.4);
            double lift = h < 60 ? 0.4 : Mth.sin(tickCount * 0.08F + e.getId()) * 0.2;
            e.setDeltaMovement(new Vec3(-uz + ux * radial, lift, ux + uz * radial));
            e.hurtMarked = true;
            e.resetFallDistance();
            if (tickCount % 20 == 0) {
                float base = kind() == FIRE || kind() == ELECTRIC ? 1.5F : 1.0F;
                e.hurt(server.damageSources().generic(), StormData.damage(server, base));
                if (kind() == WATER) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2, false, false, false));
                }
            }
        }
    }
}
