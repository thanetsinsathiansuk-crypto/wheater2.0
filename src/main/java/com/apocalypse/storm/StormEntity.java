package com.apocalypse.storm;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

/** Base class: never saved, no physics, smooth client movement. */
public abstract class StormEntity extends Entity {
    private double tx, ty, tz;
    private int steps;

    protected StormEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && steps > 0) {
            setPos(getX() + (tx - getX()) / steps, getY() + (ty - getY()) / steps, getZ() + (tz - getZ()) / steps);
            steps--;
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int lerpSteps, boolean teleport) {
        tx = x;
        ty = y;
        tz = z;
        steps = Math.max(1, lerpSteps);
    }

    @Override
    protected void defineSynchedData() { }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) { }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) { }

    @Override
    public boolean shouldBeSaved() { return false; }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) { return distance < 512.0 * 512.0; }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
