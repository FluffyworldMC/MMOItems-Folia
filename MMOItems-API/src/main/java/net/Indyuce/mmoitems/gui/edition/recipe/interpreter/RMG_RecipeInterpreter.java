package net.Indyuce.mmoitems.gui.edition.recipe.interpreter;

import io.lumine.mythic.lib.api.crafting.uimanager.ProvidedUIFilter;
import net.Indyuce.mmoitems.gui.edition.recipe.gui.RecipeEditorGUI;
import net.Indyuce.mmoitems.stat.Crafting;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * When the user inputs an ingredient, after clicking the target slot number,
 * it is the job of the Recipe Interpreter to edit the ConfigurationSection.
 *
 * @author Gunging
 */

// TODO useless class, merge this with classes responsibles for recipe edition UI
// TODO bad implementation, lots of duplicate code, should use abstract class
public interface RMG_RecipeInterpreter {

    /**
     * Edits the configuration section's INPUT list.
     *
     * @param input The user's input, item that will be required
     * @param slot  Slot that the item is going into
     */
    void editInput(@NotNull ProvidedUIFilter input, int slot);

    /**
     * Edits the configuration section's OUTPUT list.
     *
     * @param input The user's input, item that will be required
     * @param slot  Slot that the item is going into
     */
    void editOutput(@NotNull ProvidedUIFilter input, int slot);

    /**
     * Edits the configuration section's INPUT list.
     *
     * @param slot Slot that is getting reset
     */
    void deleteInput(int slot);

    /**
     * Edits the configuration section's OUTPUT list.
     *
     * @param slot Slot that is getting reset
     */
    void deleteOutput(int slot);

    //region Patchup code for config edition
    //TODO refactor

    /**
     * Internal method, don't use
     */
    RecipeEditorGUI editorUi();

    default ConfigurationSection recipeSection() {
        var editorUi = editorUi();

        ConfigurationSection section = RecipeEditorGUI.getSection(editorUi().getEditedSection(), "crafting");
        section = RecipeEditorGUI.getSection(section, editorUi.getRecipeRegistry().getRecipeConfigPath());
        section = RecipeEditorGUI.getSection(section, editorUi.getRecipeName());

        return section;
    }

    //endregion

    /**
     * Fetch the Provided UI Filter in the YML configuration
     * that corresponds to this slot of the input.
     *
     * @param slot Slot
     * @return Identified filter, if found and valid.
     */
    @Nullable
    ProvidedUIFilter getInput(int slot);

    /**
     * Fetch the Provided UI Filter in the YML configuration
     * that corresponds to this slot of the output.
     *
     * @param slot Slot
     * @return Identified filter, if found and valid.
     */
    @Nullable
    ProvidedUIFilter getOutput(int slot);
}
