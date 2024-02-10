package net.Indyuce.mmoitems.stat;

import io.lumine.mythic.lib.MythicLib;
import io.lumine.mythic.lib.UtilityMethods;
import io.lumine.mythic.lib.api.item.ItemTag;
import io.lumine.mythic.lib.api.item.SupportedNBTTagValues;
import net.Indyuce.mmoitems.MMOItems;
import net.Indyuce.mmoitems.api.item.build.ItemStackBuilder;
import net.Indyuce.mmoitems.api.item.mmoitem.ReadMMOItem;
import net.Indyuce.mmoitems.gui.edition.EditionInventory;
import net.Indyuce.mmoitems.stat.data.StringData;
import net.Indyuce.mmoitems.stat.type.StringStat;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;

public class ActionLeftClick extends StringStat {
    public ActionLeftClick() {
        super("ON_LEFT_CLICK", Material.COMMAND_BLOCK_MINECART, "Left Click Action", new String[]{"ID of skill ran when left clicking. When used,", "The item will naturally apply item costs like", "mana, stamina, cooldown. This option overrides the", "script provided by the item type."}, new String[]{"weapon"});

        // Staff spirit set as alias
        setAliases(LEGACY_PATH);
    }

    @Override
    public void whenInput(@NotNull EditionInventory inv, @NotNull String message, Object... info) {
        final String format = UtilityMethods.enumName(message);
        MythicLib.plugin.getSkills().getHandlerOrThrow(format);
        inv.getEditedSection().set(getPath(), format);
        inv.registerTemplateEdition();
        inv.getPlayer().sendMessage(MMOItems.plugin.getPrefix() + getName() + " successfully changed to '" + format + "'");
    }

    @Override
    public void whenApplied(@NotNull ItemStackBuilder item, @NotNull StringData data) {
        item.addItemTag(new ItemTag(getNBTPath(), UtilityMethods.enumName(data.toString())));
        // No lore insertion
    }

    private static final String LEGACY_PATH = "STAFF_SPIRIT";

    // TODO refactor with stat categories
    @Override
    @Deprecated
    public void whenLoaded(@NotNull ReadMMOItem mmoitem) {
        ArrayList<ItemTag> relevantTags = new ArrayList<>();
        // New path
        if (mmoitem.getNBT().hasTag(getNBTPath()))
            relevantTags.add(ItemTag.getTagAtPath(getNBTPath(), mmoitem.getNBT(), SupportedNBTTagValues.STRING));
        // Legacy path
        if (mmoitem.getNBT().hasTag(LEGACY_PATH))
            relevantTags.add(ItemTag.getTagAtPath(LEGACY_PATH, mmoitem.getNBT(), SupportedNBTTagValues.STRING));
        StringData bakedData = getLoadedNBT(relevantTags);
        if (bakedData != null) mmoitem.setData(this, bakedData);
    }

    // TODO refactor with stat categories
    @Nullable
    @Override
    @Deprecated
    public StringData getLoadedNBT(@NotNull ArrayList<ItemTag> storedTags) {

        // New path
        ItemTag tg = ItemTag.getTagAtPath(getNBTPath(), storedTags);
        if (tg != null) {
            String value = (String) tg.getValue();
            return new StringData(value);
        }

        // Legacy path
        tg = ItemTag.getTagAtPath(LEGACY_PATH, storedTags);
        if (tg != null) {
            String value = (String) tg.getValue();
            return new StringData(value);
        }

        return null;
    }
}

