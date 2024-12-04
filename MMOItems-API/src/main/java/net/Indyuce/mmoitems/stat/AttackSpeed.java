package net.Indyuce.mmoitems.stat;

import io.lumine.mythic.lib.version.Attributes;
import net.Indyuce.mmoitems.stat.annotation.HasCategory;
import net.Indyuce.mmoitems.stat.type.AttackWeaponStat;
import org.bukkit.Material;

@HasCategory(cat = "vanilla_attribute")
public class AttackSpeed extends AttackWeaponStat {
    public AttackSpeed() {
        super("ATTACK_SPEED",
                Material.LIGHT_GRAY_DYE,
                "Attack Speed",
                new String[]{"The speed at which your weapon strikes.", "In attacks/sec."},
                Attributes.ATTACK_SPEED);
    }
}
