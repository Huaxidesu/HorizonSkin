package com.huaxidesu.horizonskin.compat;

import java.lang.reflect.Method;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cpw.mods.fml.common.Loader;

/** 通过反射调用 SimpleSkinBackport 的实体纤细标志，不编译依赖其内部类。 */
public final class SsbCompat {

    private static final Logger LOG = LogManager.getLogger("HorizonSkin");
    private static final Map<Class<?>, Boolean> HAS_SET = new ConcurrentHashMap<Class<?>, Boolean>();
    private static Boolean modPresent;
    private static boolean warned;

    private SsbCompat() {}

    public static boolean isModPresent() {
        if (modPresent == null) {
            try {
                modPresent = Boolean.valueOf(Loader.isModLoaded("simpleskinbackport"));
            } catch (Throwable t) {
                modPresent = Boolean.FALSE;
            }
        }
        return modPresent.booleanValue();
    }

    public static boolean setSlim(Object player, boolean slim) {
        if (player == null) return false;
        Class<?> type = player.getClass();
        Boolean cached = HAS_SET.get(type);
        if (cached != null && !cached.booleanValue()) return false;
        try {
            Method method = type.getMethod("ssb$setSlim", boolean.class);
            method.invoke(player, Boolean.valueOf(slim));
            HAS_SET.put(type, Boolean.TRUE);
            return true;
        } catch (Throwable t) {
            HAS_SET.put(type, Boolean.FALSE);
            if (!warned && isModPresent()) {
                warned = true;
                LOG.warn("[HorizonSkin] 未找到 SimpleSkinBackport 的 ssb$setSlim 接口，纤细标志将不生效: " + t);
            }
            return false;
        }
    }

    public static boolean isSlim(Object player) {
        if (player == null) return false;
        try {
            Method method = player.getClass().getMethod("ssb$isSlim");
            Object value = method.invoke(player);
            return value instanceof Boolean && ((Boolean) value).booleanValue();
        } catch (Throwable t) {
            return false;
        }
    }
}
