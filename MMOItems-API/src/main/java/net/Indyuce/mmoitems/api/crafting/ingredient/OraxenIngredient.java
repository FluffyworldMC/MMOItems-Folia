package net.Indyuce.mmoitems.api.crafting.ingredient;

import io.lumine.mythic.lib.UtilityMethods;
import io.lumine.mythic.lib.api.MMOLineConfig;
import io.th0rgal.oraxen.api.OraxenItems;
import io.th0rgal.oraxen.items.ItemBuilder;
import net.Indyuce.mmoitems.api.crafting.ingredient.inventory.OraxenPlayerIngredient;
import net.Indyuce.mmoitems.api.player.RPGPlayer;
import org.apache.commons.lang3.Validate;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

public class OraxenIngredient extends Ingredient<OraxenPlayerIngredient> {
    private final String id;
    private final String display;

    public OraxenIngredient(MMOLineConfig config) {
        super("oraxen", config);

        config.validate("id");
        id = config.getString("id");

        // Find the display name of the item
        display = config.contains("display") ? config.getString("display") : findName();
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public String getKey() {
        return "oraxen:" + id;
    }

    @Override
    public String formatDisplay(String s) {
        return s.replace("#item#", display).replace("#amount#", String.valueOf(getAmount()));
    }

    @Override
    public boolean matches(OraxenPlayerIngredient playerIngredient) {
        return playerIngredient.getId().equals(id);
    }

    @NotNull
    @Override
    public ItemStack generateItemStack(@NotNull RPGPlayer player, boolean forDisplay) {
        ItemBuilder builder = OraxenItems.getItemById(id);
        Validate.notNull(builder, String.format("No Oraxen item found with ID '%s'", id));
        ItemStack stack = builder.build();
        stack.setAmount(getAmount());
        return stack;
    }

    @Override
    public String toString() {
        return getKey();
    }

    private String findName() {

        // Try generating the item and getting the display name.
        ItemBuilder builder = OraxenItems.getItemById(id);
        if (builder != null) {
            ItemStack asStack = builder.build();

            // Try to retrieve display name
            if (asStack.hasItemMeta()) {
                ItemMeta meta = asStack.getItemMeta();
                if (meta.hasDisplayName())
                    return meta.getDisplayName();
            }

            // Use material to generate name
            return UtilityMethods.caseOnWords(asStack.getType().name().toLowerCase().replace("_", " "));
        }

        return "Unknown Item";
    }
}
