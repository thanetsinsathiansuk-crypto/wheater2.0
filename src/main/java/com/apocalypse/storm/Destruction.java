package com.apocalypse.storm;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/** Only natural terrain is changed, so buildings stay intact. */
public final class Destruction {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int HEAL_TICKS = 1200;

    private record Burn(ServerLevel level, BlockPos pos, BlockState old, long time) { }

    private static final Deque<Burn> BURNS = new ArrayDeque<>();
    private static final Set<BlockPos> BURNT = new HashSet<>();

    private Destruction() { }

    /** Returns the y of the first free block above ground, or null. */
    public static Integer ground(ServerLevel level, int x, int z, int refY) {
        if (!level.hasChunk(x >> 4, z >> 4)) return null;
        if (!level.dimensionType().hasCeiling()) {
            int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            return h > level.getMinBuildHeight() ? h : null;
        }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = refY + 12; y > refY - 40; y--) {
            if (level.getBlockState(p.set(x, y - 1, z)).blocksMotion() && level.getBlockState(p.set(x, y, z)).isAir()) return y;
        }
        return null;
    }

    private static boolean natural(ServerLevel level, BlockPos pos, BlockState s) {
        if (s.isAir() || s.hasBlockEntity() || StormData.get(level).placed.contains(pos.asLong())) return false;
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD)
                || s.is(BlockTags.BASE_STONE_NETHER) || s.is(BlockTags.LEAVES) || s.is(BlockTags.SNOW)
                || s.is(BlockTags.FLOWERS) || s.is(Blocks.GRASS) || s.is(Blocks.TALL_GRASS) || s.is(Blocks.FERN)
                || s.is(Blocks.GRAVEL) || s.is(Blocks.END_STONE) || s.is(Blocks.SOUL_SOIL) || s.is(Blocks.SOUL_SAND)
                || s.is(Blocks.SANDSTONE) || s.is(Blocks.CLAY);
    }

    public static void scorch(ServerLevel level, BlockPos center, int radius) {
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                double edge = radius - level.random.nextInt(5);
                if (x * x + z * z > edge * edge) continue;
                Integer g = ground(level, center.getX() + x, center.getZ() + z, center.getY());
                if (g == null) continue;
                BlockPos pos = new BlockPos(center.getX() + x, g - 1, center.getZ() + z);
                BlockState state = level.getBlockState(pos);
                if (!state.blocksMotion() || !natural(level, pos, state) || !BURNT.add(pos)) continue;
                BURNS.add(new Burn(level, pos, state, level.getServer().getTickCount() + HEAL_TICKS));
                level.setBlock(pos, Blocks.BLACK_CONCRETE.defaultBlockState(), FLAGS);
            }
        }
    }

    /** Restores scorched ground after a minute. all = restore everything now. */
    public static void heal(long now, boolean all) {
        int budget = all ? Integer.MAX_VALUE : 300;
        while (budget-- > 0 && !BURNS.isEmpty() && (all || BURNS.peek().time() <= now)) {
            Burn b = BURNS.poll();
            BURNT.remove(b.pos());
            if ((all || b.level().hasChunk(b.pos().getX() >> 4, b.pos().getZ() >> 4))
                    && b.level().getBlockState(b.pos()).is(Blocks.BLACK_CONCRETE)) {
                b.level().setBlock(b.pos(), b.old(), FLAGS);
            }
        }
    }

    /** ore = leave meteorite rocks and iron ore in the hole. */
    public static void crater(ServerLevel level, BlockPos center, int radius, int depth, boolean ore) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                for (int y = -depth - 1; y <= depth; y++) {
                    double d = (x * x + z * z) / (double) (radius * radius) + (y * y) / (double) (depth * depth);
                    if (d > 1.0) continue;
                    pos.set(center.getX() + x, center.getY() + y, center.getZ() + z);
                    if (level.isOutsideBuildHeight(pos) || !level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) continue;
                    if (natural(level, pos, level.getBlockState(pos))) level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
                }
            }
        }
        if (!ore) return;
        for (int i = 0; i < 70; i++) {
            int x = center.getX() + level.random.nextInt(9) - 4;
            int z = center.getZ() + level.random.nextInt(9) - 4;
            for (int y = center.getY() + 4; y > center.getY() - depth - 6; y--) {
                pos.set(x, y, z);
                if (level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).blocksMotion()) {
                    level.setBlock(pos, (i % 4 == 0 ? Blocks.IRON_ORE : Blocks.BLACKSTONE).defaultBlockState(), FLAGS);
                    break;
                }
            }
        }
    }
}
