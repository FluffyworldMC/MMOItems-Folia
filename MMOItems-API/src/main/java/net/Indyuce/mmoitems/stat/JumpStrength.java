package net.Indyuce.mmoitems.stat;

import net.Indyuce.mmoitems.stat.type.DoubleStat;
import net.Indyuce.mmoitems.util.VersionDependant;
import org.bukkit.Material;

@VersionDependant(version = {1, 20, 5})
public class JumpStrength extends DoubleStat {
    public JumpStrength() {
        super("JUMP_STRENGTH", Material.SADDLE,
                "Jump Strength", new String[]{"Additional jump height in blocks.", "Player's default is set to 1.25"});
    }
}
