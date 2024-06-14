package net.Indyuce.mmoitems.stat;

import net.Indyuce.mmoitems.stat.type.DoubleStat;
import net.Indyuce.mmoitems.util.VersionDependant;
import org.bukkit.Material;

@VersionDependant(version = {1, 20, 5})
public class FallDamageMultiplier extends DoubleStat {
    public FallDamageMultiplier() {
        super("FALL_DAMAGE_MULTIPLIER", Material.DAMAGED_ANVIL,
                "Fall Damage Multiplier", new String[]{"Increases fall damage by a certain %.", "Player's default is set to 100%"});
    }

    @Override
    public double multiplyWhenDisplaying() {
        return 100;
    }
}
