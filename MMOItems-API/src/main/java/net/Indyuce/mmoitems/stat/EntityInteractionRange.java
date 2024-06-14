package net.Indyuce.mmoitems.stat;

import io.lumine.mythic.lib.version.VMaterial;
import net.Indyuce.mmoitems.stat.type.DoubleStat;
import net.Indyuce.mmoitems.util.VersionDependant;

@VersionDependant(version = {1, 20, 5})
public class EntityInteractionRange extends DoubleStat {
    public EntityInteractionRange() {
        super("ENTITY_INTERACTION_RANGE", VMaterial.SPYGLASS.get(),
                "Entity Interaction Range", new String[]{"Additional range for damaging or interacting with entities.", "Player's default is set to 5 in creative,", "and 4.5 in survival."});
    }
}
