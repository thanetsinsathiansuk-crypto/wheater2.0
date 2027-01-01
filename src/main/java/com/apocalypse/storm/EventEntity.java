package com.apocalypse.storm;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Rare events: black hole or earthquake. Player movement is applied on the client. */
public class EventEntity extends StormEntity {
    public static final int LIFE = 400;
    private static final EntityDataAccessor<Boolean> QUAKE = SynchedEntityData.defineId(EventEntity.class, EntityDataSerializers.BOOLEAN);

    public EventEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(QUAKE, false);
    }

    public boolean isQuake() { return entityData.get(QUAKE); }

    public void setQuake(boolean q) { entityData.set(QUAKE, q); }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(45))) {
            if (e.isSpectator() || (e instanceof Player p && p.isCreative())) continue;
            Vec3 to = position().subtract(e.position());
            if (isQuake()) {
                if (!(e instanceof Player) && e.onGround() && tickCount % 10 == 0) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 0.4, 0));
                    e.hurtMarked = true;
                }
                if (e.onGround() && tickCount % 40 == 0) e.hurt(server.damageSources().generic(), StormData.damage(server, 2F));
            } else {
                if (!(e instanceof Player)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(to.normalize().scale(0.1)));
                    e.hurtMarked = true;
                }
                if (to.length() < 8 && tickCount % 10 == 0) e.hurt(server.damageSources().generic(), StormData.damage(server, 3F));
            }
        }
        if (tickCount >= LIFE) discard();
    }
}
