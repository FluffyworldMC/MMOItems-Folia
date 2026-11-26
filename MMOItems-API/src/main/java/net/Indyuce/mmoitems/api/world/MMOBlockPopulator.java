package net.Indyuce.mmoitems.api.world;

import net.Indyuce.mmoitems.api.block.CustomBlock;
import net.Indyuce.mmoitems.api.block.WorldGenTemplate;
import net.Indyuce.mmoitems.manager.WorldGenManager;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Random;

/**
 * Places custom blocks while a chunk is being generated.
 * Only the {@link LimitedRegion} is touched, which is the API Folia allows
 * during world generation.
 */
public class MMOBlockPopulator extends BlockPopulator {

    private static final BlockFace[] faces = {BlockFace.NORTH, BlockFace.SOUTH, BlockFace.WEST, BlockFace.EAST, BlockFace.DOWN, BlockFace.UP};

    private final WorldGenManager manager;

    public MMOBlockPopulator(World world, WorldGenManager manager) {
        this.manager = manager;
    }

    @Override
    public void populate(@NotNull WorldInfo worldInfo, @NotNull Random random, int chunkX, int chunkZ, @NotNull LimitedRegion limitedRegion) {
        final Map<CustomBlock, WorldGenTemplate> assigned = manager.assigned();
        for (Map.Entry<CustomBlock, WorldGenTemplate> entry : assigned.entrySet()) {
            final WorldGenTemplate template = entry.getValue();
            if (!template.canGenerateInWorld(worldInfo.getName())) continue;
            if (template.getMinDepth() < worldInfo.getMinHeight()) continue;
            if (template.getMaxDepth() > worldInfo.getMaxHeight()) continue;
            if (random.nextDouble() > template.getChunkChance()) continue;

            final CustomBlock block = entry.getKey();
            final Material type = block.getState().getType();
            final BlockData data = block.getState().getBlockData();

            for (int i = 0; i < template.getVeinCount(); i++) {
                int x = chunkX * 16 + random.nextInt(16);
                int y = random.nextInt(template.getMaxDepth() - template.getMinDepth() + 1) + template.getMinDepth();
                int z = chunkZ * 16 + random.nextInt(16);
                if (!limitedRegion.isInRegion(x, y, z)) continue;
                if (!template.canGenerate(limitedRegion, x, y, z, worldInfo.getSeed(), x >> 4, z >> 4)) continue;

                int cx = x;
                int cy = y;
                int cz = z;
                for (int j = 0; j < template.getVeinSize(); j++) {
                    if (!limitedRegion.isInRegion(cx, cy, cz)) break;
                    if (template.canReplace(limitedRegion.getType(cx, cy, cz))) {
                        limitedRegion.setType(cx, cy, cz, type);
                        limitedRegion.setBlockData(cx, cy, cz, data);
                    }
                    BlockFace nextFace = faces[random.nextInt(faces.length)];
                    cx += nextFace.getModX();
                    cy += nextFace.getModY();
                    cz += nextFace.getModZ();
                }
            }
        }
    }
}
