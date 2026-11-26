package net.Indyuce.mmoitems.util;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.Nullable;

/**
 * Replacement for {@link org.bukkit.scheduler.BukkitRunnable} that can be
 * cancelled from inside {@link #run()} and, on Folia, follows the entity or
 * location it is working on when that target changes region.
 */
public abstract class SyncRunnable {

    private boolean cancelled;
    private BukkitTask bukkitTask;
    private Object foliaTask;

    public abstract void run();

    public void cancel() {
        cancelled = true;
        if (bukkitTask != null) {
            bukkitTask.cancel();
            bukkitTask = null;
        }
        if (foliaTask != null) {
            Scheduling.cancelNative(foliaTask);
            foliaTask = null;
        }
    }

    public boolean isCancelled() {
        return cancelled;
    }

    /**
     * @return Location this task reads or modifies. When it changes, the next
     * tick is scheduled on the region that owns the new position.
     */
    @Nullable
    public Location trackedLocation() {
        return null;
    }

    /**
     * @return Entity this task follows across regions. Takes priority over
     * {@link #trackedLocation()} for repeating tasks.
     */
    @Nullable
    public Entity trackedEntity() {
        return null;
    }

    public void runTask(Plugin plugin) {
        Scheduling.runSync(plugin, this);
    }

    public void runTaskLater(Plugin plugin, long delay) {
        Scheduling.runSyncLater(plugin, this, delay);
    }

    public void runTaskTimer(Plugin plugin, long delay, long period) {
        Scheduling.runSyncTimer(plugin, this, delay, period);
    }

    void attachBukkit(BukkitTask task) {
        this.bukkitTask = task;
    }

    void attachFolia(Object task) {
        this.foliaTask = task;
    }
}
