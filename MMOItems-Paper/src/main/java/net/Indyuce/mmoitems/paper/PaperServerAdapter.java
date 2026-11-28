package net.Indyuce.mmoitems.paper;

import io.lumine.mythic.lib.MythicLib;
import net.Indyuce.mmoitems.MMOItems;
import net.Indyuce.mmoitems.api.item.build.LoreBuilder;
import net.Indyuce.mmoitems.server.ServerAdapter;
import net.Indyuce.mmoitems.stat.type.DoubleStat;
import net.Indyuce.mmoitems.util.MMOUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Pattern;

public class PaperServerAdapter implements ServerAdapter {
    static final String PREVIEW_KEY = "mmoitems.ability_preview.";
    static final String PREVIEW_BITS = "bits";
    private static final Pattern PREVIEW_MARKER = Pattern.compile("\\{mi-preview:(damage|cooldown)(?::(value|delta))?:([^:{}]+):([^{}]*)}");
    private volatile Runnable stopAbilityPreviews;

    @Override
    public void enableEnchantmentLore(MMOItems plugin) {
        if (supportsEnchantmentLore())
            plugin.getServer().getPluginManager().registerEvents(new EnchantmentLoreListener(plugin, this), plugin);
    }

    @Override
    public @Nullable List<String> buildEnchantmentLore(LoreBuilder lore, ItemMeta meta) {
        return supportsEnchantmentLore() ? EnchantmentLore.build(lore, meta) : null;
    }

    @Override
    public boolean updateExternalEnchantLore(ItemStack item, String source, List<Component> lines, Predicate<Component> legacyLine) {
        return supportsEnchantmentLore() && EnchantmentLore.updateExternal(item, this, source, lines, legacyLine);
    }

    @Override
    public void hideEnchantments(ItemMeta meta) {
        if (supportsEnchantmentLore()) EnchantmentLore.hideExplicitly(meta);
        else ServerAdapter.super.hideEnchantments(meta);
    }

    @Override
    public boolean isExplicitlyHidingEnchantments(ItemMeta meta) {
        return supportsEnchantmentLore() ? EnchantmentLore.isExplicitlyHidden(meta)
                : ServerAdapter.super.isExplicitlyHidingEnchantments(meta);
    }

    private static boolean supportsEnchantmentLore() {
        return !MythicLib.plugin.getVersion().isUnder(1, 21, 4);
    }

    @Override
    public void enableAbilityPreviews(MMOItems plugin) {
        if (!MythicLib.plugin.getVersion().isUnder(1, 20, 5)
                && plugin.getServer().getPluginManager().isPluginEnabled("packetevents"))
            stopAbilityPreviews = AbilityPreviewPackets.start(plugin);
    }

    @Override
    public void disableAbilityPreviews() {
        if (stopAbilityPreviews != null) stopAbilityPreviews.run();
        stopAbilityPreviews = null;
    }

    @Override
    public String abilityPreview(String modifier, double base, String fallback, AbilityPreviewPart part) {
        if (stopAbilityPreviews == null || !Double.isFinite(base)) return fallback;
        String markerType = part == AbilityPreviewPart.BOTH ? modifier : modifier + ":" + part.suffix;
        // A hexadecimal double containing a dot can be split by CraftBukkit's legacy URL parser.
        String encodedBase = PREVIEW_BITS + Long.toUnsignedString(Double.doubleToRawLongBits(base), 16);
        return "{mi-preview:" + markerType + ":" + encodedBase + ":" + fallback + "}";
    }

    @Override
    public String applyAbilityPreviewFallbacks(String lore) {
        return lore.contains("{mi-preview:") ? PREVIEW_MARKER.matcher(lore).replaceAll("$4") : lore;
    }

    @Override
    public String applyLoreFallbacks(String lore) {
        String fallback = applyAbilityPreviewFallbacks(lore);
        return supportsEnchantmentLore() ? EnchantmentLore.applyFallbacks(fallback) : fallback;
    }

    @Override
    public void setItemLore(ItemMeta meta, List<String> lore) {
        ServerAdapter.super.setItemLore(meta, lore);
        boolean hasPreviews = lore.stream().anyMatch(line -> line.contains("{mi-preview:"));
        boolean hasEnchants = supportsEnchantmentLore() && lore.stream().anyMatch(EnchantmentLore::hasTranslations);
        if (!hasPreviews && !hasEnchants) return;

        List<Component> original = meta.lore();
        if (original == null) return;
        List<Component> components = new ArrayList<>(original);
        var previewReplacement = TextReplacementConfig.builder().match(PREVIEW_MARKER).replacement((match, builder) -> {
            String part = match.group(2) == null ? "" : match.group(2) + ".";
            return Component.translatable().key(PREVIEW_KEY + match.group(1) + "." + part + match.group(3))
                    .fallback(match.group(4)).style(builder.build().style()).build();
        }).build();
        if (hasPreviews) components.replaceAll(line -> line.replaceText(previewReplacement));
        if (hasEnchants) components.replaceAll(line -> line.replaceText(EnchantmentLore.REPLACE_TRANSLATIONS)
                .replaceText(EnchantmentLore.REPLACE_COMPONENTS));
        meta.lore(components);
    }

    @Override
    public DoubleStat consumableConsumeSeconds() {
        if (MythicLib.plugin.getVersion().isUnder(1, 21, 4)) return new DummyDoubleStat();
        return new ConsumableConsumeSeconds();
    }

    /**
     * TODO proper support for components
     */
    @Deprecated
    @Override
    public void setDisplayName(ItemStack item, ItemMeta meta, String rawNameFormat) {
        Component initial = meta.displayName() != null ? meta.displayName() : Component.text(MMOUtils.fancyName(item.getType()));
        Component newest = MiniMessageHelper.deserialize(rawNameFormat).replaceText(TextReplacementConfig.builder().match("{name}").replacement(initial).build());
        meta.displayName(newest);
    }
}
