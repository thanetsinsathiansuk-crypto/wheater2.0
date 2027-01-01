package com.apocalypse.storm;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Giant rain drop or meteor. Flies in a straight slanted line for 20 seconds. */
public class FallingEntity extends StormEntity {
    public static final int FLIGHT = 400;
    public static final double RADIUS = 15.0;

    private static final EntityDataAccessor<Float> DX = SynchedEntityData.defineId(FallingEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DY = SynchedEntityData.defineId(FallingEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DZ = SynchedEntityData.defineId(FallingEntity.class, EntityDataSerializers.FLOAT);

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(FallingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(FallingEntity.class, EntityDataSerializers.FLOAT);
    public static final int WATER = 0, ICE = 1, ACID = 2;

    private Vec3 target = Vec3.ZERO;
    private Vec3 velocity = new Vec3(0, -0.4, 0);

    public FallingEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, WATER);
        entityData.define(SIZE, 15F);
        entityData.define(DX, 0F);
        entityData.define(DY, -1F);
        entityData.define(DZ, 0F);
    }

    public int kind() { return entityData.get(KIND); }

    public float size() { return entityData.get(SIZE); }

    public void configure(int kind, float size) {
        entityData.set(KIND, kind);
        entityData.set(SIZE, size);
    }

    public Vec3 target() { return target; }

    public boolean isMeteor() {
        return getType() == ApocalypseStorm.METEOR.get();
    }

    public Vec3 direction() {
        return new Vec3(entityData.get(DX), entityData.get(DY), entityData.get(DZ)).normalize();
    }

    public void launch(Vec3 start, Vec3 end) {
        target = end;
        setPos(start.x, start.y, start.z);
        velocity = end.subtract(start).scale(1.0 / FLIGHT);
        Vec3 d = velocity.normalize();
        entityData.set(DX, (float) d.x);
        entityData.set(DY, (float) d.y);
        entityData.set(DZ, (float) d.z);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;

        Vec3 bottom = position().add(0, -size(), 0);
        Vec3 next = bottom.add(velocity);
        BlockHitResult hit = level().clip(new ClipContext(bottom, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this));
        setPos(getX() + velocity.x, getY() + velocity.y, getZ() + velocity.z);

        if (tickCount % 80 == 1) {
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.ELYTRA_FLYING, SoundSource.WEATHER, 6.0F, isMeteor() ? 0.6F : 1.4F);
        }
        if (hit.getType() != HitResult.Type.MISS && !level().dimensionType().hasCeiling()) {
            impact(hit.getLocation());
        } else if (tickCount >= FLIGHT) {
            impact(next);
        }
    }

    private void impact(Vec3 at) {
        ImpactEntity fx = new ImpactEntity(ApocalypseStorm.IMPACT.get(), level());
        fx.setPos(at.x, at.y + 0.5, at.z);
        fx.configure(isMeteor() ? ImpactEntity.FIRE : kind(), size() / 15F);
        level().addFreshEntity(fx);
        discard();
    }
}
