package com.apocalypse.storm;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

public class ImpactEntity extends StormEntity {
    public static final int FIRE = 3;
    public static final double RADIUS = 30.0;
    public static final int SPREAD = 40;
    public static final int LIFE = 80;

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(ImpactEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(ImpactEntity.class, EntityDataSerializers.FLOAT);
    private final Set<Integer> alreadyHit = new HashSet<>();

    public ImpactEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, 0);
        entityData.define(SCALE, 1F);
    }

    public void configure(int kind, float scale) {
        entityData.set(KIND, kind);
        entityData.set(SCALE, scale);
    }

    public int kind() { return entityData.get(KIND); }

    public float scale() { return entityData.get(SCALE); }

    public boolean isFire() { return kind() == FIRE; }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;

        if (tickCount == 1) {
            server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.WEATHER, 10.0F, 0.5F);
            if (isFire()) {
                Destruction.crater(server, BlockPos.containing(position()), (int) (16 * scale()), (int) (9 * scale()), true);
            } else {
                server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_SPLASH, SoundSource.WEATHER, 10.0F, 0.5F);
                if (kind() == FallingEntity.ACID) Destruction.crater(server, BlockPos.containing(position()), 7, 3, false);
            }
        }

        double front = RADIUS * scale() * Math.min(1.0, tickCount / (double) SPREAD);
        if (tickCount <= SPREAD) {
            AABB box = new AABB(getX() - front, getY() - 12, getZ() - front, getX() + front, getY() + 12, getZ() + front);
            for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, box)) {
                double dx = e.getX() - getX();
                double dz = e.getZ() - getZ();
                if (Math.sqrt(dx * dx + dz * dz) > front || alreadyHit.contains(e.getId())) continue;
                if (!isFire() && !exposed(e)) continue;
                alreadyHit.add(e.getId());
                if (!e.hurt(server.damageSources().generic(), StormData.damage(server, isFire() ? 20F : 10F))) continue;
                Vec3 push = new Vec3(dx, 0, dz).normalize();
                // water throws the target about 30 blocks
                double force = isFire() ? 1.2 : 3.0;
                e.setDeltaMovement(push.x * force, isFire() ? 0.5 : 0.8, push.z * force);
                e.hurtMarked = true;
                if (kind() == FallingEntity.ICE) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3, false, false, false));
                } else if (kind() == FallingEntity.ACID) {
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1, false, false, false));
                }
            }
        }
        if (tickCount >= LIFE) discard();
    }

    private boolean exposed(LivingEntity e) {
        Vec3 origin = position().add(0, 2.0, 0);
        Vec3 middle = e.position().add(0, e.getBbHeight() * 0.5, 0);
        return clear(origin, middle, e) || clear(origin, e.getEyePosition(), e);
    }

    private boolean clear(Vec3 from, Vec3 to, LivingEntity e) {
        return level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e))
                .getType() == HitResult.Type.MISS;
    }
}
