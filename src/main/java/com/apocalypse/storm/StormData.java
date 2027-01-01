package com.apocalypse.storm;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.Set;

/** Player placed blocks (per dimension) and menu settings (read from the overworld). */
public class StormData extends SavedData {
    public final Set<Long> placed = new HashSet<>();
    public int frequency = 1;
    public int power = 1;
    public boolean enabled = true;

    public static StormData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(StormData::load, StormData::new, "apocalypsestorm");
    }

    private static StormData load(CompoundTag tag) {
        StormData d = new StormData();
        for (long l : tag.getLongArray("placed")) d.placed.add(l);
        d.frequency = tag.getInt("frequency");
        d.power = tag.getInt("power");
        d.enabled = tag.getBoolean("enabled");
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLongArray("placed", placed.stream().mapToLong(Long::longValue).toArray());
        tag.putInt("frequency", frequency);
        tag.putInt("power", power);
        tag.putBoolean("enabled", enabled);
        return tag;
    }

    public void add(BlockPos pos) {
        if (placed.add(pos.asLong())) setDirty();
    }

    public static float damage(ServerLevel level, float base) {
        return base * (0.5F + 0.5F * get(level.getServer().overworld()).power);
    }
}
