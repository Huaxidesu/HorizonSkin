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

import dev.dsmnh.horizon.skin.api.SkinApi;
import dev.dsmnh.horizon.skin.avatar.AvatarApi;
import dev.dsmnh.horizon.skin.internal.BuiltinSkinProvider;
import dev.dsmnh.horizon.skin.internal.SkinCacheConfig;
import dev.dsmnh.horizon.skin.internal.SkinCacheStore;
import dev.dsmnh.horizon.skin.internal.UrlConnectionTransport;

/** 仅客户端运行时；自行创建并持有本地皮肤缓存、提供者与头像投影服务。 */
public final class HorizonSkinRuntime {
    private static final Logger LOG = LogManager.getLogger("HorizonSkin");
    private static final String BUILTIN_PROVIDER_ID = "builtin";
    private static volatile boolean initialized;
    private static volatile boolean cacheEnabled;
    private static volatile ExecutorService textureExecutor;

    private HorizonSkinRuntime() {}

    public static synchronized void init(File configDirectory) {
        if (initialized) return;
        HorizonSkinConfig.load(configDirectory);
        SkinModDetector.logOnce(HorizonSkinConfig.forceTakeover);
        if (!HorizonSkinConfig.enabled) { initialized = true; return; }
        try {
            File parent = configDirectory == null ? null : configDirectory.getParentFile();
            File gameDirectory = parent == null ? new File(".") : parent;
            SkinCacheConfig cacheConfig = SkinCacheConfig.load(new File(gameDirectory, "SkinCache"));
            cacheEnabled = cacheConfig.enabled;
            if (cacheEnabled) {
                SkinCacheStore store = new SkinCacheStore(new File(gameDirectory, "SkinCache"));
                BuiltinSkinProvider provider = new BuiltinSkinProvider(cacheConfig, store, new UrlConnectionTransport(
                    cacheConfig.network.connectTimeoutMillis, cacheConfig.network.readTimeoutMillis));
                SkinApi.installProvider(BUILTIN_PROVIDER_ID, 0, provider);
                AvatarApi.install(SkinApi.provider());
            }
            LOG.info("[HorizonSkin] 客户端皮肤模块已初始化；SkinCache=" + cacheEnabled
                + "，SimpleSkinBackport=" + SsbCompat.isModPresent());
        } catch (Throwable failure) {
            cacheEnabled = false;
            AvatarApi.install(null);
            LOG.error("[HorizonSkin] 本地皮肤服务初始化失败，皮肤与聊天头像保持关闭", failure);
        } finally { initialized = true; }
    }

    public static boolean isEnabled() { return initialized && HorizonSkinConfig.enabled; }

    /** 当前是否允许接管玩家皮肤应用。缓存与头像都由本模组自己持有。 */
    public static boolean isActive() {
        if (!isEnabled() || !cacheEnabled || !SkinCacheBridge.isAvailable()) return false;
        return HorizonSkinConfig.forceTakeover || !SkinModDetector.hasHardConflict();
    }

    public static synchronized ExecutorService textureExecutor() {
        if (textureExecutor == null) {
            textureExecutor = Executors.newSingleThreadExecutor(new ThreadFactory() {
                @Override public Thread newThread(Runnable r) {
                    Thread thread = new Thread(r, "HorizonSkin-Texture");
                    thread.setDaemon(true);
                    return thread;
                }
            });
        }
        return textureExecutor;
    }

    public static boolean debug() { return HorizonSkinConfig.debug; }
}
