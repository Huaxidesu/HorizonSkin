package com.huaxidesu.horizonskin.client;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** 客户端主线程的皮肤纹理注册与释放；按 PNG 内容哈希共享。 */
public final class SkinTextureRegistry {

    private static final Logger LOG = LogManager.getLogger("HorizonSkin");
    private static final Map<String, ResourceLocation> UPLOADED = new HashMap<String, ResourceLocation>();
    private static final AtomicBoolean RELEASE_REQUESTED = new AtomicBoolean();

    private SkinTextureRegistry() {}

    /** 必须在客户端主线程调用。 */
    public static ResourceLocation upload(String hash, BufferedImage image) {
        // 新连接开始上传前，先由主线程完成上一次断线遗留的纹理释放。
        flushRelease();
        ResourceLocation existing = UPLOADED.get(hash);
        if (existing != null) return existing;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null) return null;
        ResourceLocation location = new ResourceLocation("horizonskin", "skins/" + hash);
        try {
            mc.getTextureManager().loadTexture(location, new DynamicTexture(image));
            UPLOADED.put(hash, location);
            return location;
        } catch (Throwable t) {
            LOG.warn("[HorizonSkin] 上传皮肤纹理失败: " + hash, t);
            return null;
        }
    }

    /**
     * 仅记录释放请求，可在网络线程调用。真正删除纹理必须在客户端线程执行：
     * SimpleSkinBackport 的纹理缓存会经 Angelica 删除 OpenGL 缓冲，LWJGL3 在无当前上下文的 Netty 线程调用会直接中止 JVM。
     */
    public static void requestRelease() {
        RELEASE_REQUESTED.set(true);
    }

    /** 由客户端主线程每 tick 调用；合并多次请求，每轮最多释放一次。 */
    public static void flushRelease() {
        if (takeReleaseRequest()) releaseAllOnClientThread();
    }

    static boolean takeReleaseRequest() {
        return RELEASE_REQUESTED.compareAndSet(true, false);
    }

    private static void releaseAllOnClientThread() {
        if (UPLOADED.isEmpty()) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc != null) {
            for (ResourceLocation location : UPLOADED.values()) {
                try {
                    mc.getTextureManager().deleteTexture(location);
                } catch (Throwable ignored) {}
            }
        }
        UPLOADED.clear();
    }
}
