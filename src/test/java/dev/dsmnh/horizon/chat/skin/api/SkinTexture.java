package dev.dsmnh.horizon.chat.skin.api;

public final class SkinTexture {
    public final String url;
    public final String contentHash;
    public final SkinModel model;

    public SkinTexture(String url, String contentHash, SkinModel model) {
        this.url = url;
        this.contentHash = contentHash;
        this.model = model == null ? SkinModel.DEFAULT : model;
    }
}
