package name.modid.snow;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SnowMeltHandler implements ServerTickEvents.EndWorldTick {

    private static final int CHECK_INTERVAL = 200;
    private static final int CHUNKS_PER_TICK = 2;

    public static boolean enabled = true;

    // статичний екземпляр — один на весь мод
    public static final SnowMeltHandler INSTANCE = new SnowMeltHandler();

    private int tickCounter = 0;
    private int chunkOffset = 0;

    @Override
    public void onEndTick(ServerLevel world) {
        if (!enabled) return;

        tickCounter++;
        if (tickCounter < CHECK_INTERVAL) return;
        tickCounter = 0;

        processWorld(world);
    }

    // викликається з команди — ігнорує лічильник
    public void forceMelt(ServerLevel world) {
        if (!enabled) {
            return;
        }
        processWorld(world);
    }

    private void processWorld(ServerLevel world) {
        Set<ChunkPos> chunkPosSet = new HashSet<>();
        for (ServerPlayer player : world.players()) {
            ChunkPos center = player.chunkPosition();
            int viewDist = world.getServer().getPlayerList().getViewDistance();
            for (int dx = -viewDist; dx <= viewDist; dx++) {
                for (int dz = -viewDist; dz <= viewDist; dz++) {
                    chunkPosSet.add(new ChunkPos(center.x + dx, center.z + dz));
                }
            }
        }


        List<ChunkPos> chunkList = new ArrayList<>(chunkPosSet);
        if (chunkList.isEmpty()) {
            return;
        }

        for (ChunkPos cp : chunkList) {
            LevelChunk chunk = world.getChunkSource().getChunkNow(cp.x, cp.z);
            if (chunk != null) {
                processChunk(world, chunk);
            }
        }
    }

    private void processChunk(ServerLevel world, LevelChunk chunk) {
        ChunkPos chunkPos = chunk.getPos();
        int minY = world.dimensionType().minY();
        int snowFound = 0;

        for (int x = chunkPos.getMinBlockX(); x <= chunkPos.getMaxBlockX(); x++) {
            for (int z = chunkPos.getMinBlockZ(); z <= chunkPos.getMaxBlockZ(); z++) {

                int topY = world.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                BlockPos surfacePos = new BlockPos(x, topY, z);
                Biome biome = world.getBiome(surfacePos).value();

                // температура > 0.15 = не снігний біом
                if (biome.getBaseTemperature() <= 0.15F) continue;

                for (int y = topY; y >= minY; y--) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = world.getBlockState(pos);

                    if (!state.is(Blocks.SNOW)) continue;
                    snowFound++;

                    if (PlayerSnowTracker.isPlayerPlaced(pos)) continue;

                    int layers = state.getValue(SnowLayerBlock.LAYERS);
                    if (layers > 1) {
                        world.setBlockAndUpdate(pos, state.setValue(SnowLayerBlock.LAYERS, layers - 1));
                    } else {
                        world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                        PlayerSnowTracker.remove(pos);
                    }
                }
            }
        }

        if (snowFound > 0) {
        }
    }
}
