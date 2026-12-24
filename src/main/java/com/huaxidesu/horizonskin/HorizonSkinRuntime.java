package com.huaxidesu.horizonskin;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.huaxidesu.horizonskin.compat.SkinCacheBridge;
import com.huaxidesu.horizonskin.compat.SkinModDetector;
import com.huaxidesu.horizonskin.compat.SsbCompat;
import com.huaxidesu.horizonskin.config.HorizonSkinConfig;

/** 仅客户端运行时；服务端不会初始化本类。 */
public final class HorizonSkinRuntime {

    private static final Logger LOG = LogManager.getLogger("HorizonSkin");
    private static volatile boolean initialized;
    private static volatile ExecutorService textureExecutor;

    private HorizonSkinRuntime() {}

    public static synchronized void init(File configDirectory) {
        if (initialized) return;
        initialized = true;
        HorizonSkinConfig.load(configDirectory);
        SkinModDetector.logOnce(HorizonSkinConfig.forceTakeover);
        if (HorizonSkinConfig.enabled) {
            LOG.info("[HorizonSkin] 客户端皮肤模块已初始化；SkinCache=" + SkinCacheBridge.isAvailable()
                + "，SimpleSkinBackport=" + SsbCompat.isModPresent());
        }
    }

    public static boolean isEnabled() {
        return initialized && HorizonSkinConfig.enabled;
    }

    /** 当前是否允许 HorizonSkin 接管玩家皮肤应用。 */
    public static boolean isActive() {
        if (!isEnabled()) return false;
        if (!SkinCacheBridge.isAvailable()) return false;
        return HorizonSkinConfig.forceTakeover || !SkinModDetector.hasHardConflict();
    }

    public static synchronized ExecutorService textureExecutor() {
        if (textureExecutor == null) {
            textureExecutor = Executors.newSingleThreadExecutor(new ThreadFactory() {
                @Override
                public Thread newThread(Runnable r) {
                    Thread thread = new Thread(r, "HorizonSkin-Texture");
                    thread.setDaemon(true);
                    return thread;
                }
            });
        }
        return textureExecutor;
    }

    public static boolean debug() {
        return HorizonSkinConfig.debug;
    }
}
