package net.Indyuce.mmoitems.stat;

import io.lumine.mythic.lib.version.VMaterial;
import net.Indyuce.mmoitems.stat.type.DoubleStat;
import net.Indyuce.mmoitems.util.VersionDependant;

@VersionDependant(version = {1, 20, 5})
public class BlockInteractionRange extends DoubleStat {
    public BlockInteractionRange() {
        super("BLOCK_INTERACTION_RANGE", VMaterial.SPYGLASS.get(),
                "Block Interaction Range", new String[]{"Additional range for breaking or interacting", "with blocks. Player's default is set to 5", "in creative mode, or 4.5 otherwise."});
    }
}
