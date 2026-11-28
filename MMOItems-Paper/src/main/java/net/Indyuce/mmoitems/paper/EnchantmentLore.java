package net.Indyuce.mmoitems.paper;

import io.lumine.mythic.lib.MythicLib;
import io.lumine.mythic.lib.UtilityMethods;
import io.lumine.mythic.lib.gson.JsonArray;
import io.lumine.mythic.lib.gson.JsonObject;
import io.lumine.mythic.lib.gson.JsonParser;
import net.Indyuce.mmoitems.MMOItems;
import net.Indyuce.mmoitems.api.item.build.LoreBuilder;
import net.Indyuce.mmoitems.comp.enchants.EnchantPlugin;
import net.Indyuce.mmoitems.tooltip.TooltipTexture;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

final class EnchantmentLore {
    private static final NamespacedKey LAYOUT = NamespacedKey.fromString("mmoitems:enchantment_lore_v1");
    private static final NamespacedKey EXPLICIT_HIDE = NamespacedKey.fromString("mmoitems:hide_enchantments");
    private static final Pattern TRANSLATION = Pattern.compile("\\{mi-enchant:([A-Za-z0-9_-]+):([A-Za-z0-9_-]+)}");
    private static final Pattern COMPONENT = Pattern.compile("\\{mi-enchant-component:([A-Za-z0-9_-]+):([A-Za-z0-9_-]*)}");

    private EnchantmentLore() {}

    static boolean tracks(ItemMeta meta) {
        return meta.getPersistentDataContainer().has(LAYOUT, PersistentDataType.STRING)
                || meta.getPersistentDataContainer().has(EXPLICIT_HIDE, PersistentDataType.BYTE);
    }

    static boolean isExplicitlyHidden(ItemMeta meta) {
        if (meta.getPersistentDataContainer().has(EXPLICIT_HIDE, PersistentDataType.BYTE)) return true;
        return !tracks(meta) && meta.hasItemFlag(ItemFlag.HIDE_ENCHANTS);
    }

    static void hideExplicitly(ItemMeta meta) {
        meta.getPersistentDataContainer().set(EXPLICIT_HIDE, PersistentDataType.BYTE, (byte) 1);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_STORED_ENCHANTS);
    }

    static @Nullable List<String> build(LoreBuilder lore, ItemMeta meta) {
        if (isExplicitlyHidden(meta) || meta.hasItemFlag(ItemFlag.HIDE_STORED_ENCHANTS)) return null;

        TooltipTexture tooltip = lore.getTooltip();
        Layout layout = new Layout(lore.prepareEnchantLayout(), lore.getEndLines(), lore.prepareEnchantTooltip(),
                tooltip == null ? null : tooltip.getId(), List.of(), new LinkedHashMap<>());
        List<String> integrated = lore.prepareIntegratedEnchantments();
        if (!integrated.isEmpty()) layout.external.put("mmoitems", integrated);
        List<String> rendered = layout.render(meta, tooltip);
        layout.save(meta, rendered);
        hideVanilla(meta);
        return rendered;
    }

    static boolean refresh(ItemMeta meta, PaperServerAdapter adapter) {
        return refresh(meta, adapter, null, List.of(), line -> false);
    }

    static boolean updateExternal(ItemStack item, PaperServerAdapter adapter, String source, List<Component> lines,
                                  Predicate<Component> legacyLine) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.getPersistentDataContainer().has(LAYOUT, PersistentDataType.STRING)) return false;
        if (!refresh(meta, adapter, source, lines, legacyLine)) return false;
        return item.setItemMeta(meta);
    }

    private static boolean refresh(ItemMeta meta, PaperServerAdapter adapter, @Nullable String source,
                                   List<Component> external, Predicate<Component> legacyLine) {
        if (isExplicitlyHidden(meta)) return tracks(meta) && hideVanilla(meta);
        String snapshot = meta.getPersistentDataContainer().get(LAYOUT, PersistentDataType.STRING);
        if (snapshot == null) return false;

        Layout layout;
        try {
            layout = Layout.read(snapshot);
        } catch (RuntimeException invalidSnapshot) {
            return source == null && restoreVanilla(meta);
        }
        TooltipTexture tooltip = layout.tooltipId == null ? null : MMOItems.plugin.getLore().getTooltip(layout.tooltipId);
        if (tooltip == null && layout.tooltipId != null) return source == null && restoreVanilla(meta);

        boolean firstExternalUpdate = source != null && !layout.external.containsKey(source);
        if (source != null)
            layout.external.put(source, external.stream().map(line -> component(line, PlainTextComponentSerializer.plainText().serialize(line)))
                    .collect(Collectors.toList()));

        List<String> rendered = layout.render(meta, tooltip);
        if (source == null && rendered.equals(layout.previous)) return hideVanilla(meta);

        List<Component> before = components(adapter, meta, layout.previous);
        List<Component> after = components(adapter, meta, rendered);
        List<Component> current = meta.lore();
        if (current == null) current = List.of();
        if (firstExternalUpdate) {
            int legacyEnd = 0;
            while (legacyEnd < current.size() && legacyLine.test(current.get(legacyEnd))) legacyEnd++;
            current = current.subList(legacyEnd, current.size());
        }
        List<Component> updated = replaceChangedLore(current, before, after);
        if (updated == null) return source == null && restoreVanilla(meta);

        meta.lore(updated.isEmpty() ? null : updated);
        layout.save(meta, rendered);
        hideVanilla(meta);
        return true;
    }

    /** Replaces the generated span only when its previous contents and position can be identified. */
    static <T> @Nullable List<T> replaceChangedLore(List<T> current, List<T> before, List<T> after) {
        if (before.equals(after)) return current;
        int prefix = 0;
        int sharedSize = Math.min(before.size(), after.size());
        while (prefix < sharedSize && before.get(prefix).equals(after.get(prefix))) prefix++;
        int suffix = 0;
        while (suffix < sharedSize - prefix && before.get(before.size() - 1 - suffix).equals(after.get(after.size() - 1 - suffix)))
            suffix++;

        int oldEnd = before.size() - suffix;
        int insertAt = prefix;
        if (!before.isEmpty() && !current.equals(before)) {
            // Include a line on each available side, including for a zero-length insertion.
            int contextStart = Math.max(0, prefix - 1);
            int contextEnd = Math.min(before.size(), oldEnd + 1);
            List<T> context = before.subList(contextStart, contextEnd);
            int match = Collections.indexOfSubList(current, context);
            if (match < 0 || match != Collections.lastIndexOfSubList(current, context)) return null;
            insertAt = match + prefix - contextStart;
        }

        List<T> updated = new ArrayList<>(current);
        updated.subList(insertAt, insertAt + oldEnd - prefix).clear();
        updated.addAll(insertAt, after.subList(prefix, after.size() - suffix));
        return updated;
    }

    private static List<Component> components(PaperServerAdapter adapter, ItemMeta meta, List<String> lines) {
        if (lines.isEmpty()) return List.of();
        ItemMeta copy = meta.clone();
        adapter.setItemLore(copy, lines);
        List<Component> lore = copy.lore();
        return lore == null ? List.of() : lore;
    }

    private static boolean hideVanilla(ItemMeta meta) {
        boolean changed = meta.hasEnchants() && !meta.hasItemFlag(ItemFlag.HIDE_ENCHANTS);
        if (changed) meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        if (meta instanceof EnchantmentStorageMeta && ((EnchantmentStorageMeta) meta).hasStoredEnchants()
                && !meta.hasItemFlag(ItemFlag.HIDE_STORED_ENCHANTS)) {
            meta.addItemFlags(ItemFlag.HIDE_STORED_ENCHANTS);
            changed = true;
        }
        return changed;
    }

    private static boolean restoreVanilla(ItemMeta meta) {
        meta.getPersistentDataContainer().remove(LAYOUT);
        meta.removeItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_STORED_ENCHANTS);
        return true;
    }

    private static List<String> enchantLines(ItemMeta meta) {
        var plugin = MMOItems.plugin;
        var integratedNamespaces = plugin.getEnchantPlugins().stream().map(EnchantPlugin::getNamespace).collect(Collectors.toSet());
        Map<Enchantment, Integer> enchants = new HashMap<>(meta.getEnchants());
        if (meta instanceof EnchantmentStorageMeta)
            ((EnchantmentStorageMeta) meta).getStoredEnchants().forEach((enchant, level) -> enchants.merge(enchant, level, Math::max));

        String format = plugin.getLanguage().enchantLineFormat;
        return enchants.entrySet().stream()
                .filter(entry -> !integratedNamespaces.contains(entry.getKey().getKey().getNamespace()))
                .sorted(Comparator.comparing(entry -> entry.getKey().getKey().toString()))
                .map(entry -> {
                    Enchantment enchant = entry.getKey();
                    int level = entry.getValue();
                    String name = UtilityMethods.caseOnWords(enchant.getKey().getKey().replace('_', ' '));
                    if (format.equalsIgnoreCase("vanilla") || format.equals("&7{enchant} {level}"))
                        return component(enchant.displayName(level).decoration(TextDecoration.ITALIC, false), name + " " + level);
                    String levelText = level >= 1 && level <= 10
                            ? translation("enchantment.level." + level, Integer.toString(level)) : Integer.toString(level);
                    String line = format.replace("{enchant}", translation(enchant.translationKey(), name)).replace("{level}", levelText);
                    return MythicLib.plugin.getPlaceholderParser().parse(null, line);
                }).collect(Collectors.toList());
    }

    private static String translation(String key, String fallback) {
        // Legacy lore conversion recognizes dots in translation keys as URLs.
        var encoder = Base64.getUrlEncoder().withoutPadding();
        return "{mi-enchant:" + encoder.encodeToString(key.getBytes(StandardCharsets.UTF_8))
                + ":" + encoder.encodeToString(fallback.getBytes(StandardCharsets.UTF_8)) + "}";
    }

    private static String component(Component value, String fallback) {
        var encoder = Base64.getUrlEncoder().withoutPadding();
        String json = GsonComponentSerializer.gson().serialize(value);
        return "{mi-enchant-component:" + encoder.encodeToString(json.getBytes(StandardCharsets.UTF_8))
                + ":" + encoder.encodeToString(fallback.getBytes(StandardCharsets.UTF_8)) + "}";
    }

    private static String decode(String encoded) {
        return new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8);
    }

    static boolean hasTranslations(String line) {
        return line.contains("{mi-enchant:") || line.contains("{mi-enchant-component:");
    }

    static String applyFallbacks(String line) {
        if (!hasTranslations(line)) return line;
        return fallback(COMPONENT, fallback(TRANSLATION, line));
    }

    private static String fallback(Pattern pattern, String line) {
        return pattern.matcher(line).replaceAll(match -> {
            try {
                return Matcher.quoteReplacement(decode(match.group(2)));
            } catch (IllegalArgumentException invalidMarker) {
                return Matcher.quoteReplacement(match.group());
            }
        });
    }

    static final TextReplacementConfig REPLACE_COMPONENTS = TextReplacementConfig.builder().match(COMPONENT)
            .replacement((match, builder) -> {
                try {
                    return GsonComponentSerializer.gson().deserialize(decode(match.group(1)));
                } catch (RuntimeException invalidMarker) {
                    return builder.build();
                }
            }).build();

    static final TextReplacementConfig REPLACE_TRANSLATIONS = TextReplacementConfig.builder().match(TRANSLATION)
            .replacement((match, builder) -> {
                try {
                    return Component.translatable().key(decode(match.group(1))).fallback(decode(match.group(2)))
                            .style(builder.build().style()).build();
                } catch (IllegalArgumentException invalidMarker) {
                    return builder.build();
                }
            }).build();

    private static final class Layout {
        private final List<String> lines;
        private final List<String> end;
        private final List<String> tooltipLines;
        private final @Nullable String tooltipId;
        private final List<String> previous;
        private final Map<String, List<String>> external;

        Layout(List<String> lines, List<String> end, List<String> tooltipLines, @Nullable String tooltipId,
               List<String> previous, Map<String, List<String>> external) {
            this.lines = lines;
            this.end = end;
            this.tooltipLines = tooltipLines;
            this.tooltipId = tooltipId;
            this.previous = previous;
            this.external = external;
        }

        List<String> render(ItemMeta meta, @Nullable TooltipTexture tooltip) {
            List<String> rows = new ArrayList<>(enchantLines(meta));
            external.values().forEach(rows::addAll);
            return LoreBuilder.renderEnchantLayout(lines, end, tooltip, tooltipLines, rows);
        }

        void save(ItemMeta meta, List<String> rendered) {
            JsonObject json = new JsonObject();
            putLines(json, "lines", lines);
            putLines(json, "end", end);
            putLines(json, "tooltipLines", tooltipLines);
            putLines(json, "previous", rendered);
            if (!external.isEmpty()) {
                JsonObject providers = new JsonObject();
                external.forEach((key, value) -> putLines(providers, key, value));
                json.add("external", providers);
            }
            if (tooltipId != null) json.addProperty("tooltip", tooltipId);
            meta.getPersistentDataContainer().set(LAYOUT, PersistentDataType.STRING, json.toString());
        }

        static Layout read(String snapshot) {
            JsonObject json = JsonParser.parseString(snapshot).getAsJsonObject();
            List<String> lines = getLines(json, "lines");
            if (!lines.contains(LoreBuilder.ENCHANTS_PLACEHOLDER)) throw new IllegalArgumentException("Missing enchantment slot");
            Map<String, List<String>> external = new LinkedHashMap<>();
            if (json.has("external")) {
                JsonObject providers = json.getAsJsonObject("external");
                providers.entrySet().forEach(entry -> external.put(entry.getKey(), getLines(providers, entry.getKey())));
            }
            return new Layout(lines, getLines(json, "end"), getLines(json, "tooltipLines"),
                    json.has("tooltip") ? json.get("tooltip").getAsString() : null, getLines(json, "previous"), external);
        }

        private static void putLines(JsonObject json, String key, List<String> lines) {
            JsonArray array = new JsonArray();
            lines.forEach(array::add);
            json.add(key, array);
        }

        private static List<String> getLines(JsonObject json, String key) {
            List<String> lines = new ArrayList<>();
            json.getAsJsonArray(key).forEach(line -> lines.add(line.getAsString()));
            return lines;
        }
    }
}
