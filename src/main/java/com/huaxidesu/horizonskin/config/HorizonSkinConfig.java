package com.huaxidesu.horizonskin.config;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

/** HorizonSkin 自身的渲染与兼容开关；皮肤查询与缓存配置仍由 SkinCache 管理。 */
public final class HorizonSkinConfig {

    public static boolean enabled = true;
    public static String backend = "auto";
    public static boolean debug = false;
    public static boolean forceTakeover = false;
    public static boolean warnOnOtherSkinMods = true;

    private HorizonSkinConfig() {}

    public static void load(File configDirectory) {
        try {
            File file = new File(configDirectory, "horizonskin.cfg");
            Configuration config = new Configuration(file);
            config.load();
            enabled = config.getBoolean("enabled", "client", true, "是否启用 HorizonSkin 的客户端皮肤应用");
            backend = config.getString("backend", "client", "auto",
                "皮肤模型后端：auto / ssb / standalone；首期仅 auto 与 ssb 可用", new String[] { "auto", "ssb", "standalone" });
            debug = config.getBoolean("debug", "client", false, "输出皮肤应用调试日志");
            forceTakeover = config.getBoolean("forceTakeover", "compat", false,
                "检测到其它皮肤接管模组时是否仍强制接管；默认 false，避免历史冲突组合");
            warnOnOtherSkinMods = config.getBoolean("warnOnOtherSkinMods", "compat", true,
                "检测到 EFR/FoamFix 等模组时输出一次告警");
            if (config.hasChanged()) config.save();
        } catch (Throwable ignored) {
            // 配置读取失败时使用字段默认值，不阻止客户端启动。
        }
    }
}
