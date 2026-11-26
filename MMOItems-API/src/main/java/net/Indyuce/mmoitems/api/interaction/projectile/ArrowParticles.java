package net.Indyuce.mmoitems.api.interaction.projectile;

import io.lumine.mythic.lib.api.item.NBTItem;
import io.lumine.mythic.lib.gson.JsonParser;
import io.lumine.mythic.lib.player.particle.ParticleInformation;
import net.Indyuce.mmoitems.MMOItems;
import net.Indyuce.mmoitems.util.SyncRunnable;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;

public class ArrowParticles extends SyncRunnable {
    private final AbstractArrow arrow;
    private final ParticleInformation particleInfo;

    public ArrowParticles(AbstractArrow arrow, NBTItem item) {
        this.arrow = arrow;
        this.particleInfo = ParticleInformation.fromJson(JsonParser.parseString(item.getString("MMOITEMS_ARROW_PARTICLES")).getAsJsonObject());

        runTaskTimer(MMOItems.plugin, 0, 1);
    }

    @Override
    public Entity trackedEntity() {
        return arrow;
    }

    @Override
    public void run() {
        if (arrow.isDead() || arrow.isOnGround()) {
            cancel();
            return;
        }

        particleInfo.display(arrow.getLocation().add(0, 0, 0));
    }
}
