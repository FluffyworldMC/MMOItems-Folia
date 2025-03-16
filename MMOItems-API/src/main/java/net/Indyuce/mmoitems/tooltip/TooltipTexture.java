package net.Indyuce.mmoitems.tooltip;

import io.lumine.mythic.lib.MythicLib;
import io.lumine.mythic.lib.UtilityMethods;
import io.lumine.mythic.lib.util.lang3.Validate;
import net.Indyuce.mmoitems.api.item.build.LoreBuilder;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class TooltipTexture {
    private final String id;

    @NotNull
    private final String top, middle, bar, bottom;

    private final String alignText;
    private final List<String> loreHeader;
    private final int ignoreFirst;
    private final CenteringOptions centering;

    private static final String ALIGN_HIDE = UtilityMethods.getSpaceFont(-8192);

    public TooltipTexture(@NotNull ConfigurationSection config) {
        id = UtilityMethods.enumName(config.getName());

        final String alignTexture = UtilityMethods.getSpaceFont(config.getInt("align_texture"));
        alignText = UtilityMethods.getSpaceFont(config.getInt("align_text"));

        top = alignTexture + staticPlaceholders(config.getString("top")) + alignText;
        middle = alignTexture + staticPlaceholders(config.getString("middle")) + alignText;
        bar = config.get("bar") != null ? alignTexture + staticPlaceholders(config.getString("bar")) : middle;
        bottom = alignTexture + staticPlaceholders(config.getString("bottom")) + ALIGN_HIDE;

        loreHeader = config.getStringList("lore_header");
        ignoreFirst = config.getInt("ignore_first");

        try {
            centering = config.isConfigurationSection("center_top") ? new CenteringOptions(config.getConfigurationSection("center_top")) : null;
        } catch (RuntimeException exception) {
            throw new RuntimeException("Could not load centering options: " + exception.getMessage());
        }

        Validate.notNull(top, "Tooltip top portion cannot be null");
        Validate.notNull(middle, "Tooltip middle portion cannot be null");
        Validate.notNull(bottom, "Tooltip bottom portion cannot be null");
    }

    private String staticPlaceholders(String str) {
        return MythicLib.plugin.getPlaceholderParser().parse(null, str);
    }

    @NotNull
    public String bakeItemName(String rawName) {

        // Center first
        if (centering != null && centering.displayName())
            rawName = centering.centerName(rawName);

        // Apply texture
        rawName = top + rawName + ALIGN_HIDE;

        return rawName;
    }

    @NotNull
    public String bakeLoreLine(int j, LoreBuilder.LineType lineType, String line, boolean skipTexture, boolean skipBar) {
        if (centering != null && j < centering.getLoreLines()) line = centering.centerLore(j, line); // Center first
        line = (skipTexture ? alignText : lineType.isBar() && !skipBar ? bar : middle) + line; // Apply texture
        if (!skipTexture) line = line + ALIGN_HIDE; // Hide vanilla tooltip
        return line;
    }

    @NotNull
    public String getId() {
        return id;
    }

    @NotNull
    public String getTop() {
        return top;
    }

    @NotNull
    public String getMiddle() {
        return middle;
    }

    @NotNull
    public String getAlignText() {
        return alignText;
    }

    @NotNull
    public String getBottom() {
        return bottom;
    }

    @NotNull
    public String getBar() {
        return bar;
    }

    public int getFirstIgnored() {
        return ignoreFirst;
    }

    @Nullable
    public CenteringOptions getCenteringOptions() {
        return centering;
    }

    @Nullable
    public List<String> getLoreHeader() {
        return loreHeader;
    }

    @NotNull
    public static String getSuffix() {
        return ALIGN_HIDE;
    }
}
