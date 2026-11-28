package net.Indyuce.mmoitems.paper;

import net.Indyuce.mmoitems.MMOItems;
import net.Indyuce.mmoitems.util.Scheduling;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareGrindstoneEvent;
import org.bukkit.inventory.EnchantingInventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;

final class EnchantmentLoreListener implements Listener {
    private final MMOItems plugin;
    private final PaperServerAdapter adapter;

    EnchantmentLoreListener(MMOItems plugin, PaperServerAdapter adapter) {
        this.plugin = plugin;
        this.adapter = adapter;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onAnvil(PrepareAnvilEvent event) {
        ItemStack updated = refresh(event.getResult());
        if (updated != null) event.setResult(updated);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onGrindstone(PrepareGrindstoneEvent event) {
        ItemStack updated = refresh(event.getResult());
        if (updated != null) event.setResult(updated);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEnchant(EnchantItemEvent event) {
        ItemStack source = event.getItem().clone();
        ItemMeta meta = source.getItemMeta();
        if (meta == null || !EnchantmentLore.tracks(meta)) return;

        var player = event.getEnchanter();
        var view = event.getView();
        Scheduling.runEntityLater(plugin, player, () -> {
            if (player.getOpenInventory() != view) return;
            ItemStack current = view.getTopInventory().getItem(0);
            if (current == null || !sameItem(source, current)) return;
            ItemStack updated = refresh(current);
            if (updated != null) view.getTopInventory().setItem(0, updated);
        }, 1);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onEnchantViewClose(InventoryCloseEvent event) {
        if (!(event.getView().getTopInventory() instanceof EnchantingInventory)) return;
        var inventory = event.getView().getTopInventory();
        ItemStack updated = refresh(inventory.getItem(0));
        if (updated != null) inventory.setItem(0, updated);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEnchantSlotClick(InventoryClickEvent event) {
        if (event.getRawSlot() != 0 || !(event.getView().getTopInventory() instanceof EnchantingInventory)) return;
        ItemStack updated = refresh(event.getCurrentItem());
        if (updated != null) event.setCurrentItem(updated);
    }

    private ItemStack refresh(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        ItemMeta meta = item.getItemMeta();
        if (!EnchantmentLore.tracks(meta) || !EnchantmentLore.refresh(meta, adapter)) return null;

        ItemStack updated = item.clone();
        updated.setItemMeta(meta);
        return updated;
    }

    private boolean sameItem(ItemStack source, ItemStack current) {
        if (source.getAmount() != current.getAmount()) return false;
        Material type = current.getType();
        if (source.getType() != type && !(source.getType() == Material.BOOK && type == Material.ENCHANTED_BOOK)) return false;

        var factory = plugin.getServer().getItemFactory();
        ItemMeta before = factory.asMetaFor(source.getItemMeta(), type);
        ItemMeta after = current.getItemMeta();
        if (before == null || after == null) return false;
        stripEnchantments(before);
        stripEnchantments(after);
        return factory.equals(before, after);
    }

    private static void stripEnchantments(ItemMeta meta) {
        for (Enchantment enchant : meta.getEnchants().keySet()) meta.removeEnchant(enchant);
        if (meta instanceof EnchantmentStorageMeta) {
            EnchantmentStorageMeta stored = (EnchantmentStorageMeta) meta;
            for (Enchantment enchant : stored.getStoredEnchants().keySet()) stored.removeStoredEnchant(enchant);
        }
        meta.removeItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_STORED_ENCHANTS);
    }
}
