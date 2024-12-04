package net.Indyuce.mmoitems.stat;

import io.lumine.mythic.lib.version.Attributes;
import net.Indyuce.mmoitems.stat.annotation.HasCategory;
import net.Indyuce.mmoitems.stat.type.AttackWeaponStat;
import org.bukkit.Material;

@HasCategory(cat = "vanilla_attribute")
public class AttackDamage extends AttackWeaponStat {
    public AttackDamage() {
        super("ATTACK_DAMAGE",
                Material.IRON_SWORD,
                "Attack Damage",
                new String[]{"The amount of damage your weapon deals."},
                Attributes.ATTACK_DAMAGE);
    }
}
