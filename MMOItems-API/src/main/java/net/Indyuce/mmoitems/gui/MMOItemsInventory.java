package net.Indyuce.mmoitems.gui;

import io.lumine.mythic.lib.api.item.NBTItem;
import io.lumine.mythic.lib.api.util.AltChar;
import io.lumine.mythic.lib.gui.Navigator;
import io.lumine.mythic.lib.gui.PluginInventory;
import net.Indyuce.mmoitems.api.item.template.MMOItemTemplate;
import net.Indyuce.mmoitems.gui.edition.EditionInventory;
import net.Indyuce.mmoitems.gui.edition.ItemEdition;
import net.Indyuce.mmoitems.gui.edition.recipe.RecipeListGUI;
import net.Indyuce.mmoitems.gui.edition.recipe.RecipeTypeListGUI;
import net.Indyuce.mmoitems.gui.edition.recipe.gui.RecipeEditorGUI;
import net.Indyuce.mmoitems.util.MMOUtils;
import org.bukkit.ChatColor;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

@Deprecated
public abstract class MMOItemsInventory extends PluginInventory {
    public MMOItemsInventory(Navigator navigator) {
        super(navigator);
    }

    // DEPRECATED code fix when merging with MI7
    @Override
    public void onClick(InventoryClickEvent event) {
        whenClicked(event);

        ItemStack item = event.getCurrentItem();

        // if inventory is edition inventory
        // then the player can click specific items
        if (!(this instanceof EditionInventory) || event.getInventory() != event.getClickedInventory() || !MMOUtils.isMetaItem(item, false)
                || !item.getItemMeta().getDisplayName().startsWith(ChatColor.GREEN + ""))
            return;

        if (item.getItemMeta().getDisplayName().equals(ChatColor.GREEN + AltChar.fourEdgedClub + " Get the Item! " + AltChar.fourEdgedClub)) {

            // simply give the item if left click
            if (event.getAction() == InventoryAction.PICKUP_ALL) {
                for (ItemStack drop : player.getInventory().addItem(event.getInventory().getItem(4)).values())
                    player.getWorld().dropItemNaturally(player.getLocation(), drop);

                // this refreshes the item if it's unstackable
                if (NBTItem.get(event.getInventory().getItem(4)).getBoolean("MMOITEMS_UNSTACKABLE")) {
                    ((EditionInventory) this).updateCachedItem();
                    event.getInventory().setItem(4, ((EditionInventory) this).getCachedItem());
                }
            }

            // reroll stats if right click
            else if (event.getAction() == InventoryAction.PICKUP_HALF) {
                for (ItemStack drop : player.getInventory().addItem(event.getInventory().getItem(4)).values())
                    player.getWorld().dropItemNaturally(player.getLocation(), drop);

                ((EditionInventory) this).updateCachedItem();
                event.getInventory().setItem(4, ((EditionInventory) this).getCachedItem());
            }
        }

        MMOItemTemplate template = ((EditionInventory) this).getEdited();
        if (item.getItemMeta().getDisplayName().equals(ChatColor.GREEN + AltChar.rightArrow + " Back")) {

            // Open the Item Browser yes
            if (this instanceof ItemEdition) {
                new ItemBrowser(getNavigator(), template.getType()).open();
            }

            // Open the RECIPE TYPE BROWSER stat thing
            else if ((this instanceof RecipeListGUI)) {
                new RecipeTypeListGUI(getNavigator(), template).open((EditionInventory) this);
            }

            // Open the RECIPE LIST thing
            else if ((this instanceof RecipeEditorGUI)) {
                new RecipeListGUI(getNavigator(), template, ((RecipeEditorGUI) this).getRecipeRegistry()).open((EditionInventory) this);
            }

            // Just open the ITEM EDITION I guess
            else {
                new ItemEdition(getNavigator(), template).open((EditionInventory) this);
            }
        }
    }

    public abstract void whenClicked(InventoryClickEvent event);
}
