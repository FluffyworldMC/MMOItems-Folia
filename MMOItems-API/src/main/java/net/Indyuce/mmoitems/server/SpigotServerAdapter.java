package net.Indyuce.mmoitems.server;

import net.Indyuce.mmoitems.stat.ConsumableConsumeSeconds;
import net.Indyuce.mmoitems.stat.type.DoubleStat;

public class SpigotServerAdapter implements ServerAdapter {

    @Override
    public DoubleStat consumableConsumeSeconds() {
        return new ConsumableConsumeSeconds();
    }
}
