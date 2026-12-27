package dev.dsmnh.horizon.chat.skin.api;

import java.util.UUID;

public final class SkinIdentity {
    public final UUID uuid;
    public final String name;

    private SkinIdentity(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    public static SkinIdentity of(UUID uuid, String name) {
        if (uuid == null && (name == null || name.trim().isEmpty())) {
            throw new IllegalArgumentException("uuid and name cannot both be empty");
        }
        return new SkinIdentity(uuid, name);
    }
}
