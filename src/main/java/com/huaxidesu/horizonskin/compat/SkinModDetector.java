package com.huaxidesu.horizonskin.compat;

import java.util.ArrayList;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cpw.mods.fml.common.Loader;

/** 检测已知会接管玩家皮肤的其他模组；默认保守让出，避免重现历史冲突。 */
public final class SkinModDetector {

    private static final Logger LOG = LogManager.getLogger("HorizonSkin");
    private static final String[] HARD_CONFLICTS = { "skinport", "skinportretroforge", "wawelauth" };
    private static final String[] WARN_MODS = { "etfuturum", "foamfix" };
    private static boolean logged;

    private SkinModDetector() {}

    public static List<String> hardConflicts() {
        List<String> found = new ArrayList<String>();
        for (String id : HARD_CONFLICTS) {
            if (isLoaded(id)) found.add(id);
        }
        return found;
    }

    public static boolean hasHardConflict() {
        return !hardConflicts().isEmpty();
    }

    public static void logOnce(boolean forceTakeover) {
        if (logged) return;
        logged = true;
        List<String> hard = hardConflicts();
        if (!hard.isEmpty()) {
            LOG.warn("[HorizonSkin] 检测到其它皮肤接管模组 " + hard + "；默认不接管玩家皮肤，避免与历史冲突组合叠加。"
                + (forceTakeover ? " 已配置 forceTakeover=true，仍将尝试接管。" : ""));
        }
        for (String id : WARN_MODS) {
            if (isLoaded(id)) {
                LOG.warn("[HorizonSkin] 检测到 " + id + "；若其皮肤/模型修复功能开启，请只保留一个皮肤渲染所有者。");
            }
        }
    }

    private static boolean isLoaded(String id) {
        try {
            return Loader.isModLoaded(id);
        } catch (Throwable ignored) {
            return false;
        }
    }
}
