package net.Indyuce.mmoitems.inventory.provided;

import io.lumine.mythic.lib.api.player.EquipmentSlot;
import net.Indyuce.mmoitems.api.player.PlayerData;
import net.Indyuce.mmoitems.inventory.InventorySupplier;
import net.Indyuce.mmoitems.inventory.InventoryWatcher;
import net.Indyuce.mmoitems.inventory.ItemUpdate;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Consumer;

public class OrnamentInventorySupplier implements InventorySupplier {

    @NotNull
    @Override
    public InventoryWatcher supply(@NotNull PlayerData playerData) {
        return new Watcher(playerData);
    }

    private static class Watcher implements InventoryWatcher {
        private final PlayerData playerData;

        public Watcher(PlayerData playerData) {
            this.playerData = playerData;
        }

        @Override
        public void watchAll(@NotNull Consumer<ItemUpdate> callback) {

        }

        @Nullable
        @Override
        public ItemUpdate watchSingle(@NotNull EquipmentSlot slot, int index, @NotNull Optional<ItemStack> newItem) {
            throw new IllegalArgumentException("TODO");
        }
    }
}

/*

@Deprecated
public class OrnamentPlayerInventory implements PlayerInventory, Listener {

    @Override
    public List<EquippedItem> getInventory(Player player) {
        final List<EquippedItem> list = new ArrayList<>();

        // Find ornaments
        final ItemStack[] matrix = player.getInventory().getContents();
        for (int i = 0; i < matrix.length; i++) {
            final ItemStack curr = matrix[i];
            if (curr == null || curr.getType() == Material.AIR)
                continue;

            final NBTItem nbtItem = MythicLib.plugin.getVersion().getWrapper().getNBTItem(curr);
            final @Nullable Type itemType = Type.get(nbtItem.getType());
            if (itemType != null && itemType.getSupertype().equals(Type.ORNAMENT))
                list.add(new SlotEquippedItem(player, i, nbtItem, EquipmentSlot.OTHER));
        }

        return list;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void updateOnItemPickup(EntityPickupItemEvent event) {
        if (event.getEntityType() == EntityType.PLAYER) {
            final NBTItem nbt = NBTItem.get(event.getItem().getItemStack());
            if (nbt.hasType() && Type.get(nbt.getType()).getSupertype().equals(Type.ORNAMENT))
                PlayerData.get((Player) event.getEntity()).getInventory().scheduleUpdate();
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void updateOnItemDrop(PlayerDropItemEvent event) {
        final NBTItem nbt = NBTItem.get(event.getItemDrop().getItemStack());
        if (nbt.hasType() && Type.get(nbt.getType()).getSupertype().equals(Type.ORNAMENT))
            PlayerData.get(event.getPlayer()).updateInventory();
    }
}


 */
