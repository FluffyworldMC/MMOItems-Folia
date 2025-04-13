package net.Indyuce.mmoitems.server;

import net.Indyuce.mmoitems.stat.type.DoubleStat;

public interface ServerAdapter {

    DoubleStat consumableConsumeSeconds();

    public static ServerAdapter paper() {
        try {
            Class<?> paperClass = Class.forName("net.Indyuce.mmoitems.paper.PaperServerAdapter");
            Object instance = paperClass.getDeclaredConstructor().newInstance();
            return (ServerAdapter) instance;
        } catch (Throwable throwable) {
            throw new RuntimeException("Could not enable Paper support", throwable);
        }
    }
}
