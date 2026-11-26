package net.Indyuce.mmoitems.util;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.function.Consumer;

/**
 * Schedules work on Spigot, Paper and Folia.
 * <p>
 * Folia has no global server thread. Entity and block access must happen on
 * the region that owns them, so every delayed task in MMOItems goes through here.
 */
public final class Scheduling {

    private static final boolean FOLIA = detectFolia();

    private Scheduling() {
    }

    public static boolean isFolia() {
        return FOLIA;
    }

    /**
     * @return True when the current thread is allowed to touch world state.
     * On Folia that is any region thread, not only the global region.
     */
    public static boolean isTickThread() {
        // Paper and Folia 1.21 report every region tick thread as the primary thread.
        if (Bukkit.isPrimaryThread()) return true;
        if (!FOLIA) return false;
        try {
            return (boolean) Bukkit.class.getMethod("isGlobalTickThread").invoke(null);
        } catch (ReflectiveOperationException exception) {
            return false;
        }
    }

    public static boolean isChunkOwned(World world, int chunkX, int chunkZ) {
        if (!FOLIA) return true;
        try {
            return (boolean) handles().isOwnedChunk.invoke(null, world, chunkX, chunkZ);
        } catch (ReflectiveOperationException exception) {
            throw unwrap(exception);
        }
    }

    public static void teleport(Entity entity, Location location) {
        if (!FOLIA) {
            entity.teleport(location);
            return;
        }
        try {
            entity.getClass().getMethod("teleportAsync", Location.class).invoke(entity, location);
        } catch (ReflectiveOperationException exception) {
            throw unwrap(exception);
        }
    }

    public static boolean canAccess(@Nullable Location location) {
        if (!FOLIA || location == null || location.getWorld() == null) return true;
        return isChunkOwned(location.getWorld(), location.getBlockX() >> 4, location.getBlockZ() >> 4);
    }

    public static void runGlobal(Plugin plugin, Runnable task) {
        if (!FOLIA) {
            Bukkit.getScheduler().runTask(plugin, task);
            return;
        }
        invoke(handles().globalRun, handles().globalScheduler, plugin, accept(task));
    }

    public static void runGlobalLater(Plugin plugin, Runnable task, long delayTicks) {
        if (!FOLIA) {
            Bukkit.getScheduler().runTaskLater(plugin, task, delayTicks);
            return;
        }
        if (delayTicks <= 0) {
            runGlobal(plugin, task);
            return;
        }
        invoke(handles().globalRunDelayed, handles().globalScheduler, plugin, accept(task), delayTicks);
    }

    public static void runGlobalTimer(Plugin plugin, Runnable task, long delayTicks, long periodTicks) {
        long period = Math.max(1L, periodTicks);
        if (!FOLIA) {
            Bukkit.getScheduler().runTaskTimer(plugin, task, delayTicks, period);
            return;
        }
        long initial = delayTicks <= 0 ? 1L : delayTicks;
        invoke(handles().globalRunAtFixedRate, handles().globalScheduler, plugin, accept(task), initial, period);
    }

    public static void runEntity(Plugin plugin, Entity entity, Runnable task) {
        if (!FOLIA) {
            Bukkit.getScheduler().runTask(plugin, task);
            return;
        }
        invoke(handles().entityRun, entityScheduler(entity), plugin, accept(task), null);
    }

    public static void runEntityLater(Plugin plugin, Entity entity, Runnable task, long delayTicks) {
        if (!FOLIA) {
            Bukkit.getScheduler().runTaskLater(plugin, task, delayTicks);
            return;
        }
        if (delayTicks <= 0) {
            runEntity(plugin, entity, task);
            return;
        }
        invoke(handles().entityRunDelayed, entityScheduler(entity), plugin, accept(task), null, delayTicks);
    }

    public static void runLocation(Plugin plugin, Location location, Runnable task) {
        if (!FOLIA) {
            Bukkit.getScheduler().runTask(plugin, task);
            return;
        }
        invoke(handles().regionRun, handles().regionScheduler, plugin, location, accept(task));
    }

    public static void runLocationLater(Plugin plugin, Location location, Runnable task, long delayTicks) {
        if (!FOLIA) {
            Bukkit.getScheduler().runTaskLater(plugin, task, delayTicks);
            return;
        }
        if (delayTicks <= 0) {
            runLocation(plugin, location, task);
            return;
        }
        invoke(handles().regionRunDelayed, handles().regionScheduler, plugin, location, accept(task), delayTicks);
    }

    public static void cancelTasks(Plugin plugin) {
        if (!FOLIA) {
            Bukkit.getScheduler().cancelTasks(plugin);
            return;
        }
        try {
            handles().globalCancel.invoke(handles().globalScheduler, plugin);
        } catch (ReflectiveOperationException exception) {
            throw unwrap(exception);
        }
    }

    static void runSync(Plugin plugin, SyncRunnable runnable) {
        runSyncLater(plugin, runnable, 0L);
    }

    static void runSyncLater(Plugin plugin, SyncRunnable runnable, long delayTicks) {
        if (!FOLIA) {
            runnable.attachBukkit(Bukkit.getScheduler().runTaskLater(plugin, runnable::run, Math.max(0L, delayTicks)));
            return;
        }
        dispatch(plugin, runnable, () -> {
            if (!runnable.isCancelled()) safeRun(runnable);
        }, delayTicks);
    }

    /**
     * Repeating task that follows an entity, or a location that moves between regions.
     */
    static void runSyncTimer(Plugin plugin, SyncRunnable runnable, long delayTicks, long periodTicks) {
        long period = Math.max(1L, periodTicks);
        if (!FOLIA) {
            BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
                if (runnable.isCancelled()) return;
                runnable.run();
            }, delayTicks, period);
            runnable.attachBukkit(task);
            return;
        }

        Entity entity = runnable.trackedEntity();
        if (entity != null && runnable.trackedLocation() == null) {
            long initial = delayTicks <= 0 ? 1L : delayTicks;
            Object scheduled = invoke(handles().entityRunAtFixedRate, entityScheduler(entity), plugin,
                    (Consumer<Object>) scheduledTask -> {
                        if (runnable.isCancelled()) {
                            cancelNative(scheduledTask);
                            return;
                        }
                        safeRun(runnable);
                        if (runnable.isCancelled()) cancelNative(scheduledTask);
                    },
                    (Runnable) runnable::cancel,
                    initial,
                    period);
            runnable.attachFolia(scheduled);
            return;
        }

        chain(plugin, runnable, delayTicks <= 0 ? 1L : delayTicks, period);
    }

    private static void chain(Plugin plugin, SyncRunnable runnable, long delayTicks, long periodTicks) {
        if (runnable.isCancelled()) return;
        Runnable body = () -> {
            if (runnable.isCancelled()) return;
            safeRun(runnable);
            if (!runnable.isCancelled()) chain(plugin, runnable, periodTicks, periodTicks);
        };
        dispatch(plugin, runnable, body, delayTicks);
    }

    private static void dispatch(Plugin plugin, SyncRunnable runnable, Runnable body, long delayTicks) {
        Entity entity = runnable.trackedEntity();
        if (entity != null) {
            runEntityLater(plugin, entity, body, delayTicks);
            return;
        }
        Location location = runnable.trackedLocation();
        if (location != null && location.getWorld() != null) {
            runLocationLater(plugin, location, body, delayTicks);
            return;
        }
        runGlobalLater(plugin, body, delayTicks);
    }

    static void cancelNative(@Nullable Object scheduledTask) {
        if (scheduledTask == null) return;
        try {
            handles().scheduledCancel.invoke(scheduledTask);
        } catch (ReflectiveOperationException exception) {
            throw unwrap(exception);
        }
    }

    private static void safeRun(SyncRunnable runnable) {
        try {
            runnable.run();
        } catch (IllegalStateException exception) {
            if (!isRegionViolation(exception)) throw exception;
        }
    }

    private static boolean isRegionViolation(IllegalStateException exception) {
        String message = exception.getMessage();
        if (message == null) return false;
        String lower = message.toLowerCase();
        return lower.contains("region") || lower.contains("thread") || lower.contains("owned");
    }

    private static Object entityScheduler(Entity entity) {
        try {
            return handles().entityGetScheduler.invoke(entity);
        } catch (ReflectiveOperationException exception) {
            throw unwrap(exception);
        }
    }

    private static Consumer<Object> accept(Runnable task) {
        return scheduled -> task.run();
    }

    private static Object invoke(Method method, Object target, Object... args) {
        try {
            return method.invoke(target, args);
        } catch (IllegalAccessException exception) {
            throw unwrap(exception);
        } catch (InvocationTargetException exception) {
            throw unwrap(exception);
        }
    }

    private static RuntimeException unwrap(Throwable throwable) {
        Throwable cause = throwable instanceof InvocationTargetException && throwable.getCause() != null
                ? throwable.getCause()
                : throwable;
        if (cause instanceof RuntimeException) return (RuntimeException) cause;
        return new RuntimeException(cause);
    }

    private static FoliaHandles handles() {
        FoliaHandles resolved = FoliaHandles.INSTANCE;
        if (resolved == null) throw new IllegalStateException("Folia scheduler is not available");
        return resolved;
    }

    private static boolean detectFolia() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            return true;
        } catch (ClassNotFoundException exception) {
            return false;
        }
    }

    private static final class FoliaHandles {
        private static final FoliaHandles INSTANCE = FOLIA ? new FoliaHandles() : null;

        private final Object globalScheduler;
        private final Object regionScheduler;
        private final Method globalRun;
        private final Method globalRunDelayed;
        private final Method globalRunAtFixedRate;
        private final Method globalCancel;
        private final Method regionRun;
        private final Method regionRunDelayed;
        private final Method entityGetScheduler;
        private final Method entityRun;
        private final Method entityRunDelayed;
        private final Method entityRunAtFixedRate;
        private final Method scheduledCancel;
        private final Method isOwnedChunk;

        private FoliaHandles() {
            try {
                Object server = Bukkit.getServer();
                globalScheduler = server.getClass().getMethod("getGlobalRegionScheduler").invoke(server);
                regionScheduler = server.getClass().getMethod("getRegionScheduler").invoke(server);

                Class<?> globalClass = globalScheduler.getClass();
                globalRun = globalClass.getMethod("run", Plugin.class, Consumer.class);
                globalRunDelayed = globalClass.getMethod("runDelayed", Plugin.class, Consumer.class, long.class);
                globalRunAtFixedRate = globalClass.getMethod("runAtFixedRate", Plugin.class, Consumer.class, long.class, long.class);
                globalCancel = globalClass.getMethod("cancelTasks", Plugin.class);

                Class<?> regionClass = regionScheduler.getClass();
                regionRun = regionClass.getMethod("run", Plugin.class, Location.class, Consumer.class);
                regionRunDelayed = regionClass.getMethod("runDelayed", Plugin.class, Location.class, Consumer.class, long.class);

                entityGetScheduler = Entity.class.getMethod("getScheduler");
                Class<?> entitySchedulerClass = entityGetScheduler.getReturnType();
                entityRun = entitySchedulerClass.getMethod("run", Plugin.class, Consumer.class, Runnable.class);
                entityRunDelayed = entitySchedulerClass.getMethod("runDelayed", Plugin.class, Consumer.class, Runnable.class, long.class);
                entityRunAtFixedRate = entitySchedulerClass.getMethod("runAtFixedRate", Plugin.class, Consumer.class, Runnable.class, long.class, long.class);

                scheduledCancel = globalRun.getReturnType().getMethod("cancel");
                isOwnedChunk = Bukkit.class.getMethod("isOwnedByCurrentRegion", World.class, int.class, int.class);
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException("Could not bind Folia schedulers", exception);
            }
        }
    }
}
