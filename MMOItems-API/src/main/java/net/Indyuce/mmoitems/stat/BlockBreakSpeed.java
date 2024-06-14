package net.Indyuce.mmoitems.stat;

import net.Indyuce.mmoitems.stat.type.DoubleStat;
import net.Indyuce.mmoitems.util.VersionDependant;
import org.bukkit.Material;

@VersionDependant(version = {1, 20, 5})
public class BlockBreakSpeed extends DoubleStat {
    public BlockBreakSpeed() {
        super("BLOCK_BREAK_SPEED", Material.IRON_PICKAXE,
                "Mining Speed", new String[]{"Additional block breaking speed.", "Bare hands have a mining speed of 1"});
    }
}
