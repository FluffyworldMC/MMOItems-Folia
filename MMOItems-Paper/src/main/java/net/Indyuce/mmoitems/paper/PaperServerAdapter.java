package net.Indyuce.mmoitems.paper;

import net.Indyuce.mmoitems.server.ServerAdapter;
import net.Indyuce.mmoitems.stat.type.DoubleStat;

public class PaperServerAdapter implements ServerAdapter {

    @Override
    public DoubleStat consumableConsumeSeconds() {
        return new ConsumableConsumeSeconds();
    }
}
