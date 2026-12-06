package princ.impresence.client.features;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import static princ.impresence.client.Constants.footprintable;
import static princ.impresence.client.Constants.minecraft;

public final class Footprint {
    private static final int VERTICES = 17;
    private static final float RADIUS = 6.0F;
    private static final float MAX_DEPTH = 2.0F;

    public final ConcurrentMap<Long, float[]> depths = new ConcurrentHashMap<>();

    public void stamp(BlockAndTintGetter level, BlockPos pos, int x, int z) {
        if (x < 0 || x > 15 || z < 0 || z > 15) return;

        BlockState state = level.getBlockState(pos);
        boolean hasLayers = state.hasProperty(BlockStateProperties.LAYERS);

        for (int offsetX = -1; offsetX <= 1; offsetX++) {
            for (int offsetZ = -1; offsetZ <= 1; offsetZ++) {
                BlockPos neighbour = pos.offset(offsetX, 0, offsetZ);
                BlockState neighbourState = level.getBlockState(neighbour);
                if (!footprintable(neighbourState)) continue;

                boolean neighbourHasLayers = neighbourState.hasProperty(BlockStateProperties.LAYERS);
                float height;
                if (hasLayers && neighbourHasLayers) {
                    int layers = state.getValue(BlockStateProperties.LAYERS);
                    int neighbourLayers = neighbourState.getValue(BlockStateProperties.LAYERS);
                    if (layers != neighbourLayers) continue;
                    height = neighbourLayers * 2.0F;
                } else if (!hasLayers && !neighbourHasLayers) {
                    height = 16.0F;
                } else continue;

                float centerX = x + 0.5F - offsetX * 16.0F;
                float centerZ = z + 0.5F - offsetZ * 16.0F;
                this.record(neighbour, centerX, centerZ, height);
            }
        }
    }

    public void record(BlockPos pos, float centerX, float centerZ, float height) {
        float[] prev = this.depths.get(pos.asLong());
        float[] next = prev == null ? new float[VERTICES * VERTICES] : prev.clone();

        int minX = Math.max(0, (int) Math.floor(centerX - RADIUS));
        int maxX = Math.min(16, (int) Math.ceil(centerX + RADIUS));
        int minZ = Math.max(0, (int) Math.floor(centerZ - RADIUS));
        int maxZ = Math.min(16, (int) Math.ceil(centerZ + RADIUS));

        boolean record = false;

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                float dx = x - centerX;
                float dz = z - centerZ;
                float distance = (float) Math.sqrt(dx * dx + dz * dz);

                if (distance >= RADIUS) continue;

                float falloff = 1.0F - distance / RADIUS;
                float linearFalloff = falloff * falloff * (3.0F - 2.0F * falloff);
                float depth = Math.clamp(height - 1.0F, 0.0F, MAX_DEPTH * linearFalloff);

                int index = x + z * VERTICES;
                if (depth > next[index]) {
                    next[index] = depth;
                    record = true;
                }
            }
        }

        if (record) this.depths.put(pos.asLong(), next);
    }

    public float[] depths(BlockPos pos) {
        return this.depths.get(pos.asLong());
    }

    public void clear(BlockPos pos) {
        this.depths.remove(pos.asLong());
        minecraft().levelExtractor.setBlocksDirty(pos.getX(), pos.getY(), pos.getZ(), pos.getX(), pos.getY(), pos.getZ());
    }
}