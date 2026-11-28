package net.Indyuce.mmoitems.server;

import io.lumine.mythic.lib.util.AdventureUtils;
import net.Indyuce.mmoitems.MMOItems;
import net.Indyuce.mmoitems.api.item.build.LoreBuilder;
import net.Indyuce.mmoitems.stat.type.DoubleStat;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Predicate;

public interface ServerAdapter {

    DoubleStat consumableConsumeSeconds();

    default void enableAbilityPreviews(MMOItems plugin) {}

    default void disableAbilityPreviews() {}

    default void enableEnchantmentLore(MMOItems plugin) {}

    default @Nullable List<String> buildEnchantmentLore(LoreBuilder lore, ItemMeta meta) {
        return null;
    }

    default boolean updateExternalEnchantLore(ItemStack item, String source, List<Component> lines, Predicate<Component> legacyLine) {
        return false;
    }

    default void hideEnchantments(ItemMeta meta) {
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
    }

    default boolean isExplicitlyHidingEnchantments(ItemMeta meta) {
        return meta.hasItemFlag(ItemFlag.HIDE_ENCHANTS);
    }

    enum AbilityPreviewPart {
        BOTH(""), VALUE("value"), DELTA("delta");

        public final String suffix;

        AbilityPreviewPart(String suffix) {
            this.suffix = suffix;
        }
    }

    default String abilityPreview(String modifier, double base, String fallback, AbilityPreviewPart part) {
        return fallback;
    }

    default String applyAbilityPreviewFallbacks(String lore) {
        return lore;
    }

    default String applyLoreFallbacks(String lore) {
        return applyAbilityPreviewFallbacks(lore);
    }

    default void setItemLore(ItemMeta meta, List<String> lore) {
        AdventureUtils.setLore(meta, lore);
    }

    @Deprecated
    public void setDisplayName(ItemStack item, ItemMeta meta, String rawNameFormat);

    public static ServerAdapter paper() {
        try {
            Class<?> paperClass = Class.forName("net.Indyuce.mmoitems.paper.PaperServerAdapter");
            Object instance = paperClass.getDeclaredConstructor().newInstance();
            return (ServerAdapter) instance;
        } catch (Throwable throwable) {
            throw new RuntimeException("Could not enable Paper support", throwable);
        }
    }
}
