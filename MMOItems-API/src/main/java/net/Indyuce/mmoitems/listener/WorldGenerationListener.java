package net.Indyuce.mmoitems.listener;

import net.Indyuce.mmoitems.api.world.MMOBlockPopulator;
import net.Indyuce.mmoitems.manager.WorldGenManager;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.WorldInitEvent;
import org.bukkit.generator.BlockPopulator;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registers the custom-block populator once per world.
 * WorldInit covers worlds created after enable. ChunkLoad covers worlds that
 * already existed when the listener was registered. Registration is synchronized
 * because Folia can load chunks of different worlds at the same time.
 */
public class WorldGenerationListener implements Listener {

    private final WorldGenManager manager;
    private final Map<String, MMOBlockPopulator> populatorMap = new ConcurrentHashMap<>();

    public WorldGenerationListener(WorldGenManager manager) {
        this.manager = manager;
    }

    @EventHandler
    public void onWorldInit(WorldInitEvent event) {
        register(event.getWorld());
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        if (!event.isNewChunk()) return;
        register(event.getWorld());
    }

    public void registerLoadedWorlds() {
        for (World world : Bukkit.getWorlds()) register(world);
    }

    private void register(World world) {
        if (populatorMap.containsKey(world.getName())) return;

        List<BlockPopulator> populators = world.getPopulators();
        synchronized (populators) {
            if (populatorMap.containsKey(world.getName())) return;
            MMOBlockPopulator populator = manager.populator(world);
            populators.add(populator);
            populatorMap.put(world.getName(), populator);
        }
    }
}
