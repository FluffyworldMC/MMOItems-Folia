package net.Indyuce.mmoitems.stat.data;

import com.mojang.authlib.GameProfile;
import net.Indyuce.mmoitems.api.item.build.MMOItemBuilder;
import net.Indyuce.mmoitems.stat.data.random.RandomStatData;
import net.Indyuce.mmoitems.stat.data.type.StatData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class SkullTextureData implements StatData, RandomStatData<SkullTextureData> {
    private GameProfile profile;

    public SkullTextureData(GameProfile profile) {
        this.profile = profile;
    }

    @Nullable
    public GameProfile getGameProfile() {
        return profile;
    }

    public void setGameProfile(@Nullable GameProfile profile) {
        this.profile = profile;
    }

    @NotNull
    @Override
    public SkullTextureData clone() {
        return new SkullTextureData(profile);
    }

    @Override
    public boolean isEmpty() {
        return profile == null;
    }

    @Override
    public SkullTextureData randomize(MMOItemBuilder builder) {
        return this;
    }
}