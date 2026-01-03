package net.Indyuce.mmoitems.util;

import net.Indyuce.mmoitems.MMOItems;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.logging.Level;

// TODO move to MythicLib
@Deprecated(forRemoval = true)
public class ConfigVersioner {

    public static Runnable NOP = () -> {
    };

    public static List<Runnable> CONFIG_UPDATES = List.of(
            NOP, NOP, NOP, NOP, NOP, NOP, NOP, NOP,
            MMOItems.plugin.getStats()::fixLegacyCustomStatIds
    );

    public static void applyConfigVersioner(@NotNull Plugin plugin, @NotNull List<Runnable> entries) {

        // Retrieve current config version
        final var currentConfigVersion = plugin.getConfig().getInt("config-version", 0);
        if (currentConfigVersion >= entries.size()) return; // Makes no sense, fail silently.

        // Apply all version updates that haven't been applied yet
        for (int i = currentConfigVersion; i < entries.size(); i++)
            try {
                plugin.getLogger().log(Level.INFO, "Applying config update n" + (i + 1) + "...");
                entries.get(i).run();
            } catch (Throwable throwable) {
                plugin.getLogger().log(Level.WARNING, "Failed to apply config update n" + (i + 1) + ":");
                throwable.printStackTrace();
            }

        plugin.getConfig().set("config-version", entries.size()); // Increment config version
        plugin.saveConfig(); // Save config
    }
}
