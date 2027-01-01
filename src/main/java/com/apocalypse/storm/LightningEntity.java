package com.apocalypse.storm;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public class LightningEntity extends StormEntity {
    public static final int LIFE = 200;
    public static final int BOLT = 30;

    public LightningEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (tickCount == 1 && level() instanceof net.minecraft.server.level.ServerLevel server) {
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 12.0F, 0.7F);
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.WEATHER, 6.0F, 0.6F);
            Destruction.scorch(server, blockPosition(), 25);
            AABB box = new AABB(getX() - 10, getY() - 5, getZ() - 10, getX() + 10, getY() + 20, getZ() + 10);
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, box)) {
                e.hurt(level().damageSources().lightningBolt(), StormData.damage(server, 10.0F));
            }
        }
        if (tickCount >= LIFE) discard();
    }
}
