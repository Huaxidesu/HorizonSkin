package com.huaxidesu.horizonskin.client;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.player.EntityPlayer;

/** 无 SSB 时保存每位玩家的模型状态，供后续独立渲染后端读取。 */
public final class SkinState {

    private static final ConcurrentHashMap<UUID, Boolean> SLIM = new ConcurrentHashMap<UUID, Boolean>();

    private SkinState() {}

    public static void setSlim(Object player, boolean slim) {
        UUID uuid = uuid(player);
        if (uuid != null) SLIM.put(uuid, Boolean.valueOf(slim));
    }

    public static boolean isSlim(Object player) {
        UUID uuid = uuid(player);
        Boolean value = uuid == null ? null : SLIM.get(uuid);
        return value != null && value.booleanValue();
    }

    private static UUID uuid(Object player) {
        if (!(player instanceof EntityPlayer)) return null;
        com.mojang.authlib.GameProfile profile = ((EntityPlayer) player).getGameProfile();
        return profile == null ? null : profile.getId();
    }

    public static void clear() {
        SLIM.clear();
    }
}
