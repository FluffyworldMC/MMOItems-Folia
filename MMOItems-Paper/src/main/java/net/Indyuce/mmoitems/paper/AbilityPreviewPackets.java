package net.Indyuce.mmoitems.paper;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.component.ComponentTypes;
import com.github.retrooper.packetevents.protocol.component.builtin.item.ItemLore;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.util.PEVersion;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetCursorItem;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetPlayerInventory;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetSlot;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerWindowItems;
import io.lumine.mythic.lib.api.player.EquipmentSlot;
import io.lumine.mythic.lib.api.player.MMOPlayerData;
import net.Indyuce.mmoitems.MMOItems;
import net.Indyuce.mmoitems.server.ServerAdapter.AbilityPreviewPart;
import net.Indyuce.mmoitems.stat.data.AbilityData;
import net.Indyuce.mmoitems.util.Scheduling;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

final class AbilityPreviewPackets extends PacketListenerAbstract implements Listener {
    private final Set<UUID> viewers = ConcurrentHashMap.newKeySet();
    private final Map<UUID, PreviewStats> stats = new ConcurrentHashMap<>();

    static Runnable start(MMOItems plugin) {
        if (PacketEvents.getAPI().getVersion().isOlderThan(new PEVersion(2, 11, 2))) {
            plugin.getLogger().warning("Live ability lore requires PacketEvents 2.11.2 or newer.");
            return null;
        }
        return new AbilityPreviewPackets(plugin)::close;
    }

    private AbilityPreviewPackets(MMOItems plugin) {
        PacketEvents.getAPI().getEventManager().registerListener(this);
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        Scheduling.runGlobalTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers())
                if (viewers.contains(player.getUniqueId()))
                    Scheduling.runEntity(plugin, player, () -> refresh(player));
        }, 1, 20);
    }

    private void refresh(Player player) {
        if (!player.isOnline() || !viewers.contains(player.getUniqueId())) return;
        var data = MMOPlayerData.get(player);
        if (!data.isPlaying()) return;
        var caster = data.getStatMap().cache(EquipmentSlot.MAIN_HAND);
        var next = new PreviewStats(caster.getStat("SKILL_DAMAGE"), caster.getStat("COOLDOWN_REDUCTION"),
                player.getGameMode() != GameMode.CREATIVE && player.getGameMode() != GameMode.SPECTATOR);
        if (!next.equals(stats.put(player.getUniqueId(), next))) player.updateInventory();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID player = event.getPlayer().getUniqueId();
        viewers.remove(player);
        stats.remove(player);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGameModeChange(PlayerGameModeChangeEvent event) {
        stats.remove(event.getPlayer().getUniqueId());
    }

    void close() {
        PacketEvents.getAPI().getEventManager().unregisterListener(this);
        HandlerList.unregisterAll(this);
        viewers.clear();
        stats.clear();
    }

    @Override
    public void onPacketSend(PacketSendEvent event) {
        UUID viewer = event.getUser().getUUID();
        if (viewer == null) return;
        PreviewStats player = stats.get(viewer);
        if (event.getPacketType() == PacketType.Play.Server.SET_SLOT) {
            var packet = new WrapperPlayServerSetSlot(event);
            var item = preview(viewer, player, packet.getItem());
            if (item != packet.getItem()) {
                packet.setItem(item);
                event.markForReEncode(true);
            }
        } else if (event.getPacketType() == PacketType.Play.Server.WINDOW_ITEMS) {
            var packet = new WrapperPlayServerWindowItems(event);
            var items = packet.getItems();
            List<ItemStack> rendered = null;
            for (int i = 0; i < items.size(); i++) {
                var item = preview(viewer, player, items.get(i));
                if (item == items.get(i)) continue;
                if (rendered == null) rendered = new ArrayList<>(items);
                rendered.set(i, item);
            }
            if (rendered != null) {
                packet.setItems(rendered);
                event.markForReEncode(true);
            }
            packet.getCarriedItem().ifPresent(item -> {
                var updated = preview(viewer, player, item);
                if (updated != item) {
                    packet.setCarriedItem(updated);
                    event.markForReEncode(true);
                }
            });
        } else if (event.getPacketType() == PacketType.Play.Server.SET_CURSOR_ITEM) {
            var packet = new WrapperPlayServerSetCursorItem(event);
            var item = preview(viewer, player, packet.getStack());
            if (item != packet.getStack()) {
                packet.setStack(item);
                event.markForReEncode(true);
            }
        } else if (event.getPacketType() == PacketType.Play.Server.SET_PLAYER_INVENTORY) {
            var packet = new WrapperPlayServerSetPlayerInventory(event);
            var item = preview(viewer, player, packet.getStack());
            if (item != packet.getStack()) {
                packet.setStack(item);
                event.markForReEncode(true);
            }
        }
    }

    private ItemStack preview(UUID viewer, PreviewStats player, ItemStack item) {
        if (item.isEmpty()) return item;
        var lore = item.getComponent(ComponentTypes.LORE).orElse(null);
        if (lore == null) return item;

        List<Component> lines = lore.getLines();
        List<Component> rendered = null;
        for (int i = 0; i < lines.size(); i++) {
            var line = render(viewer, player, lines.get(i));
            if (line == lines.get(i)) continue;
            if (rendered == null) rendered = new ArrayList<>(lines);
            rendered.set(i, line);
        }
        if (rendered == null) return item;

        ItemStack copy = item.copy();
        copy.setComponent(ComponentTypes.LORE, new ItemLore(rendered));
        return copy;
    }

    private Component render(UUID viewer, PreviewStats player, Component component) {
        final List<Component> children = component.children();
        List<Component> rendered = null;
        for (int i = 0; i < children.size(); i++) {
            var child = render(viewer, player, children.get(i));
            if (child == children.get(i)) continue;
            if (rendered == null) rendered = new ArrayList<>(children);
            rendered.set(i, child);
        }
        Component result = rendered == null ? component : component.children(rendered);
        if (!(result instanceof TranslatableComponent)) return result;

        var marker = (TranslatableComponent) result;
        String key = marker.key();
        if (!key.startsWith(PaperServerAdapter.PREVIEW_KEY + "damage.") && !key.startsWith(PaperServerAdapter.PREVIEW_KEY + "cooldown."))
            return result;
        viewers.add(viewer);
        return player != null && player.enabled ? renderValue(marker, player) : result;
    }

    private static Component renderValue(TranslatableComponent marker, PreviewStats stats) {
        String[] key = marker.key().substring(PaperServerAdapter.PREVIEW_KEY.length()).split("\\.", 2);
        String encodedBase = key[1];
        AbilityPreviewPart part = AbilityPreviewPart.BOTH;
        if (encodedBase.startsWith("value.")) part = AbilityPreviewPart.VALUE;
        else if (encodedBase.startsWith("delta.")) part = AbilityPreviewPart.DELTA;
        if (part != AbilityPreviewPart.BOTH) encodedBase = encodedBase.substring(part.suffix.length() + 1);
        final double base;
        try {
            base = encodedBase.startsWith(PaperServerAdapter.PREVIEW_BITS)
                    ? Double.longBitsToDouble(Long.parseUnsignedLong(encodedBase.substring(PaperServerAdapter.PREVIEW_BITS.length()), 16))
                    : Double.parseDouble(encodedBase);
        } catch (NumberFormatException ignored) {
            return marker;
        }
        boolean cooldown = key[0].equals("cooldown");
        double adjusted = cooldown ? AbilityData.applyCooldownReduction(base, stats.cooldownReduction)
                : base * (1 + stats.skillDamage / 100);
        if (!Double.isFinite(base) || !Double.isFinite(adjusted)) return marker;

        BigDecimal rounded = round(adjusted);
        BigDecimal difference = rounded.subtract(round(base));
        int sign = difference.signum();
        if (sign == 0) return marker;
        String delta = " (" + (sign > 0 ? "+" : "") + difference.stripTrailingZeros().toPlainString() + ")";
        if (part == AbilityPreviewPart.DELTA) return marker.fallback(delta);
        var adjustedValue = marker.fallback(rounded.stripTrailingZeros().toPlainString());
        if (part == AbilityPreviewPart.VALUE) return adjustedValue;
        boolean beneficial = cooldown ? sign < 0 : sign > 0;
        return adjustedValue.append(Component.text(delta, beneficial ? NamedTextColor.GREEN : NamedTextColor.RED));
    }

    private static BigDecimal round(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    private static final class PreviewStats {
        private final double skillDamage;
        private final double cooldownReduction;
        private final boolean enabled;

        private PreviewStats(double skillDamage, double cooldownReduction, boolean enabled) {
            this.skillDamage = skillDamage;
            this.cooldownReduction = cooldownReduction;
            this.enabled = enabled;
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof PreviewStats)) return false;
            var value = (PreviewStats) other;
            return Double.compare(skillDamage, value.skillDamage) == 0
                    && Double.compare(cooldownReduction, value.cooldownReduction) == 0 && enabled == value.enabled;
        }

        @Override
        public int hashCode() {
            return Objects.hash(skillDamage, cooldownReduction, enabled);
        }
    }
}
