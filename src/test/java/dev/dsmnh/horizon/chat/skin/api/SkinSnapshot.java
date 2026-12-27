package dev.dsmnh.horizon.chat.skin.api;

public final class SkinSnapshot {
    public final SkinResultState state;
    public final ResolvedSkin skin;
    public final String sourceId;

    public SkinSnapshot(SkinResultState state, ResolvedSkin skin, String sourceId) {
        this.state = state;
        this.skin = skin;
        this.sourceId = sourceId;
    }

    public static SkinSnapshot found(ResolvedSkin skin, String sourceId) {
        return new SkinSnapshot(SkinResultState.FOUND, skin, sourceId);
    }

    public static SkinSnapshot missing(String sourceId) {
        return new SkinSnapshot(SkinResultState.MISSING, null, sourceId);
    }

    public static SkinSnapshot unavailable() {
        return new SkinSnapshot(SkinResultState.UNAVAILABLE, null, null);
    }
}
