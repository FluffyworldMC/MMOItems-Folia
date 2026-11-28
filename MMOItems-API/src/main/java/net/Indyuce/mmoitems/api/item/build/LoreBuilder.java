package net.Indyuce.mmoitems.api.item.build;

import com.google.common.collect.Lists;
import io.lumine.mythic.lib.MythicLib;
import io.lumine.mythic.lib.script.util.expression.numeric.NumericExpression;
import io.lumine.mythic.lib.util.annotation.BackwardsCompatibility;
import net.Indyuce.mmoitems.MMOItems;
import net.Indyuce.mmoitems.server.ServerAdapter.AbilityPreviewPart;
import net.Indyuce.mmoitems.api.ItemTier;
import net.Indyuce.mmoitems.tooltip.TooltipTexture;
import net.Indyuce.mmoitems.util.Buildable;
import net.Indyuce.mmoitems.util.MMOUtils;
import org.bukkit.ChatColor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

/**
 * There are three types of lore placeholders.
 * - Classic placeholders are like #attack-damage# are called static placeholders.
 * - Special placeholders are {placeholder-name}, they can be used inside
 * the item lore, the one you get with {@link net.Indyuce.mmoitems.stat.Lore}
 * - Dynamic placeholders are %placeholder-name%, they are used by custom durability, consumable uses left, etc.
 *
 * @author Jules
 */
public class LoreBuilder extends Buildable<List<String>> {
    public static final String ENCHANTS_PLACEHOLDER = "#enchants#";
    // A resolved line can start with a literal '#' or '{bar}'. Retain its original line type.
    private static final String RESOLVED = "\u0001";

    private final ItemStackBuilder parent;
    private final List<String> lore = new ArrayList<>();
    private final List<String> end = new ArrayList<>();
    private final List<String> integratedEnchantments = new ArrayList<>();
    private final Map<String, String> placeholders = new HashMap<>();
    private final Map<String, String> abilityPreviews = new HashMap<>();

    public LoreBuilder(@NotNull ItemStackBuilder builder) {
        this.parent = builder;

        lore.addAll(MMOItems.plugin.getLore().getFormat(builder.getMMOItem()));

        registerPlaceholder("type", builder.getMMOItem().getType().getName());
        final ItemTier tier = builder.getMMOItem().getTier();
        registerPlaceholder("tier", tier != null ? tier.getName() : MMOItems.plugin.getLanguage().defaultTierName);
    }

    /**
     * Inserts a specific line at a specific index in the item lore.
     * Used by custom enchantment plugins to add enchant display to item lore.
     *
     * @param index   Index of insertion
     * @param element String to insert
     */
    public void insert(int index, @NotNull String element) {
        lore.add(index, element);
    }

    public void insertEnchantLore(@NotNull String line) {
        if (lore.contains(ENCHANTS_PLACEHOLDER)) integratedEnchantments.add(0, line);
        else insert(0, line);
    }

    public void insertEnchantLore(@NotNull Collection<String> lines) {
        if (lore.contains(ENCHANTS_PLACEHOLDER)) integratedEnchantments.addAll(0, lines);
        else insert(0, lines);
    }

    /**
     * Inserts specific lines at a specific index in the item lore.
     * Used by custom enchantment plugins to add enchant display to item lore.
     *
     * @param index    Index of insertion
     * @param elements Strings to insert
     */
    public void insert(int index, @NotNull Collection<String> elements) {
        lore.addAll(index, elements);
    }

    /**
     * Inserts a list of strings in the item lore. The lines are added only if a
     * line #item-stat-id# can be found in the lore format.
     *
     * @param path The path of the stat, used to locate where to insert the stat
     *             in the lore
     * @param add  The lines you want to add
     */
    public void insert(String path, String... add) {
        int index = lore.indexOf("#" + path + "#");
        if (index < 0) return;

        for (int j = 0; j < add.length; j++)
            lore.add(index + 1, add[add.length - j - 1]);
        lore.remove(index);
    }

    /**
     * Inserts a list of strings in the item lore. The lines are added only if a
     * line #item-stat-id# can be found in the lore format.
     *
     * @param path The path of the stat, used to locate where to insert the stat
     *             in the lore
     * @param list The lines you want to add
     */
    public void insert(@NotNull String path, @NotNull List<String> list) {
        int index = lore.indexOf("#" + path + "#");
        if (index < 0) return;

        Lists.reverse(list).forEach(string -> lore.add(index + 1, string));
        lore.remove(index);
    }

    /**
     * Registers a placeholder. All placeholders registered will be parsed when
     * using applyLorePlaceholders(String)
     *
     * @param path  The placeholder path (CASE SENSITIVE)
     * @param value The placeholder value which is instantly saved as a string
     *              when registered
     */
    public void registerPlaceholder(@NotNull String path, @Nullable Object value) {
        placeholders.put(path, String.valueOf(value));
    }

    public void registerAbilityPreview(String path, @Nullable String alias, String modifier, double base, String formattedBase) {
        var adapter = MMOItems.plugin.getServerAdapter();
        for (var part : AbilityPreviewPart.values()) {
            String placeholder = part == AbilityPreviewPart.BOTH ? path : path + "_" + part.suffix;
            String fallback = part == AbilityPreviewPart.DELTA ? "" : formattedBase;
            String preview = adapter.abilityPreview(modifier, base, fallback, part);
            abilityPreviews.put(placeholder, preview);
            registerPlaceholder(placeholder, fallback);
            if (alias != null) {
                String aliasPath = alias + (part == AbilityPreviewPart.BOTH ? "_preview" : "_" + part.suffix);
                abilityPreviews.put(aliasPath, preview);
                registerPlaceholder(aliasPath, fallback);
            }
        }
    }

    /**
     * Parses a string with registered special placeholders
     *
     * @param str String with {..} unformatted placeholders
     * @return Same string with replaced placeholders. Placeholders which
     *         couldn't be found are marked with PHE which means
     *         PlaceHolderError
     */
    @NotNull
    public String applySpecialPlaceholders(String str) {
        return applySpecialPlaceholders(str, false);
    }

    private String applySpecialPlaceholders(String str, boolean renderAbilityPreviews) {

        int min = str.indexOf("{");
        while (min >= 0) {
            int max = str.indexOf("}", min);
            if (max < 0) break;

            // Compute and apply placeholder
            final String placeholder = str.substring(min + 1, max);
            final String value = renderAbilityPreviews ? abilityPreviews.getOrDefault(placeholder, placeholders.get(placeholder))
                    : placeholders.get(placeholder);
            if (value != null) {
                str = str.substring(0, min) + value + str.substring(max + 1);
                max += value.length() - placeholder.length() - 2;
            }

            // Goto next placeholder
            min = str.indexOf("{", max + 1);
        }

        return str;
    }

    /**
     * Adds a line of lore at the end of it
     *
     * @param str String to insert at the end
     */
    @Deprecated
    public void end(@NotNull String str) {
        end.add(str);
    }

    private static final String LINE_PREFIX = ChatColor.WHITE.toString();

    /**
     * TODO improve on complexity by precompiling the lore format, which will allow
     * TODO for better lore formatting in the future "en passant". This is O(n^2) and
     * TODO therefore extra shit because of the amount of List#remove calls being made.
     *
     * @return A built item lore. This method must be called after all lines
     *         have been inserted in the lore. It cleans all unused static placeholders
     *         as well as lore bars. The dynamic placeholders still remain however.
     */
    @Override
    protected List<String> whenBuilt() {
        if (parent != null && lore.contains(ENCHANTS_PLACEHOLDER)) {
            List<String> rendered = MMOItems.plugin.getServerAdapter().buildEnchantmentLore(this, parent.getMeta());
            if (rendered != null) {
                setLore(rendered);
                return lore;
            }
        }
        lore.addAll(0, integratedEnchantments);
        // [BACKWARDS COMPATIBILITY] See Deprecated constructor. parent should not be null!
        TooltipTexture tooltip = parent != null ? parent.getTooltip() : null;
        render(lore, end, tooltip, tooltipLines(tooltip), this::formatLine);
        return lore;
    }

    /** Captures the resolved lines before section filtering and tooltip positioning. */
    public List<String> prepareEnchantLayout() {
        List<String> layout = new ArrayList<>();
        boolean hasSlot = false;
        for (String line : lore) {
            if (line.equals(ENCHANTS_PLACEHOLDER) && !hasSlot) {
                layout.add(line);
                hasSlot = true;
            } else if (!line.startsWith("#")) {
                String prefix = line.startsWith("{bar}") ? "{bar}" : line.startsWith("{sbar}") ? "{sbar}" : "";
                layout.add(prefix + RESOLVED + formatLine(line.substring(prefix.length())));
            }
        }
        return layout;
    }

    public List<String> prepareIntegratedEnchantments() {
        return integratedEnchantments.stream().map(this::formatLine).collect(Collectors.toList());
    }

    public List<String> getEndLines() {
        return List.copyOf(end);
    }

    public List<String> prepareEnchantTooltip() {
        List<String> lines = tooltipLines(getTooltip());
        if (!lines.isEmpty()) lines.replaceAll(line -> RESOLVED + formatLine(line));
        return lines;
    }

    private static List<String> tooltipLines(@Nullable TooltipTexture tooltip) {
        if (tooltip == null) return List.of();
        List<String> lines = new ArrayList<>();
        List<String> header = tooltip.getLoreHeader();
        if (header != null) lines.addAll(header);
        lines.add(tooltip.getBottom());
        return lines;
    }

    public static List<String> renderEnchantLayout(List<String> layout, List<String> end,
                                                   @Nullable TooltipTexture tooltip, List<String> tooltipLines,
                                                   List<String> enchants) {
        List<String> lines = new ArrayList<>(layout);
        int slot = lines.indexOf(ENCHANTS_PLACEHOLDER);
        lines.remove(slot);
        for (int index = 0; index < enchants.size(); index++)
            lines.add(slot + index, RESOLVED + enchants.get(index));
        render(lines, end, tooltip, tooltipLines, line -> line.substring(RESOLVED.length()));
        return lines;
    }

    private String formatLine(String line) {
        line = MythicLib.plugin.getPlaceholderParser().parse(null, line);
        line = applySpecialPlaceholders(line, true);
        final String match = MMOUtils.substringBetween(line, "MATH%", "%");
        return match == null ? line : line.replaceFirst("MATH\\%[^%]*\\%", evaluateMathFormula(match));
    }

    private static void render(List<String> lore, List<String> end, @Nullable TooltipTexture tooltip,
                               List<String> tooltipLines, UnaryOperator<String> formatLine) {
        /*
         * First, filtering iteration.
         *
         * Loops backwards to remove all unused bars in one iteration only.
         * The backwards loop allows to condense into one full iteration.
         */
        for (int j = 0; j < lore.size(); ) {
            final int n = lore.size() - j - 1;
            final String line = lore.get(n);

            // Remove unused static lore placeholders
            if (line.startsWith("#")) lore.remove(n);

                // Remove empty stat categories
            else if (line.startsWith("{bar}") && (j == 0 || getType(lore.size(), n + 1, lore.get(n + 1)).isBar())) lore.remove(n);

            else j++;
        }

        // Apply extra lore lines from tooltip
        if (!tooltipLines.isEmpty()) {
            lore.add(tooltipLines.get(tooltipLines.size() - 1));
            lore.addAll(0, tooltipLines.subList(0, tooltipLines.size() - 1));
        }

        /*
         * Second and last, functional iteration.
         *
         * Steps In-order:
         * - Clear bad codes
         * - Apply placeholders and math
         * - Apply \n line breaks
         * - Apply tooltip middle/bar and suffix
         */
        final int linesIgnored = tooltip != null ? tooltip.getFirstIgnored() : 0;
        for (int j = 0; j < lore.size(); ) {
            String currentLine = lore.get(j);

            // Replace bar prefixes
            final LineType lineType = getType(lore.size(), j, currentLine);
            if (lineType.isNormalBar()) currentLine = currentLine.substring(5);
            if (lineType.isSuperBar()) currentLine = currentLine.substring(6);

            currentLine = formatLine.apply(currentLine);

            // Need to break down the line into multiple
            final boolean skipTooltipTexture = j < linesIgnored;
            final String[] split = currentLine.split("\n", -1);
            if (split.length > 1) {
                for (int k = split.length - 1; k >= 0; k -= 1) {
                    String subline = split[k];
                    if (tooltip != null && !lineType.isBottom())
                        subline = tooltip.bakeLoreLine(j, lineType, subline, skipTooltipTexture, k != split.length - 1);
                    lore.add(j, LINE_PREFIX + subline);
                }
                lore.remove(j + split.length); // Remove the old element
                j += split.length; // Increment by the right amount
            }

            // Simple line
            else {
                if (tooltip != null && !lineType.isBottom())
                    currentLine = tooltip.bakeLoreLine(j, lineType, currentLine, skipTooltipTexture, false);
                lore.set(j++, LINE_PREFIX + currentLine);
            }
        }

        if (tooltip != null && tooltip.debug) lore.add(0, LINE_PREFIX + "| <= Vanilla Text Aligns Here");

        lore.addAll(end);
    }

    /**
     * @param lineIndex   Current line counter
     * @param lineContent Current line
     * @return Type of current line lore.
     */
    @NotNull
    private static LineType getType(int size, int lineIndex, String lineContent) {
        if (lineIndex == size - 1) {
            if (lineContent.startsWith("{bar}")) return LineType.BOTTOM_BAR;
            if (lineContent.startsWith("{sbar}")) return LineType.BOTTOM_SUPERBAR;
            return LineType.BOTTOM;
        }
        if (lineContent.startsWith("{bar}")) return LineType.BAR;
        if (lineContent.startsWith("{sbar}")) return LineType.SUPERBAR;
        return LineType.MIDDLE;
    }

    public static enum LineType {
        MIDDLE, BAR, SUPERBAR, BOTTOM, BOTTOM_BAR, BOTTOM_SUPERBAR;

        public boolean isBar() {
            return isNormalBar() || isSuperBar();
        }

        public boolean isBottom() {
            return this == BOTTOM || this == BOTTOM_BAR || this == BOTTOM_SUPERBAR;
        }

        public boolean isSuperBar() {
            return this == SUPERBAR || this == BOTTOM_SUPERBAR;
        }

        public boolean isNormalBar() {
            return this == BAR || this == BOTTOM_BAR;
        }
    }

    @NotNull
    public List<String> getLore() {
        return lore;
    }

    public void setLore(List<String> lore) {
        this.lore.clear();
        this.lore.addAll(lore);
    }

    /**
     * Backwards compatibility. Java interpreter cannot find a method
     * if the method has the same name but a different location (the
     * #build method was moved to a parent class and no longer has the
     * same location)
     */
    @NotNull
    @Override
    public List<String> build() {
        return super.build();
    }

    //region Deprecated

    @Deprecated
    public LoreBuilder(@NotNull Collection<String> format) {
        lore.addAll(format);
        parent = null;
    }

    @Deprecated
    @BackwardsCompatibility(version = "unspecified")
    private String evaluateMathFormula(String formula) {
        try {
            return String.valueOf(NumericExpression.eval(formula));
        } catch (Throwable throwable) {
            return "<ParsingError>";
        }
    }

    @Deprecated
    public boolean hasTooltip() {
        return parent != null && parent.getTooltip() != null;
    }

    @Deprecated
    public TooltipTexture getTooltip() {
        return parent != null ? parent.getTooltip() : null;
    }

    //endregion
}
