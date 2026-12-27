package dev.dsmnh.horizon.chat.skin.api;

public final class ResolvedSkin {
    public final SkinTexture skin;
    public final SkinTexture cape;
    public final SkinTexture elytra;

    public ResolvedSkin(SkinTexture skin, SkinTexture cape, SkinTexture elytra) {
        this.skin = skin;
        this.cape = cape;
        this.elytra = elytra;
    }
}
