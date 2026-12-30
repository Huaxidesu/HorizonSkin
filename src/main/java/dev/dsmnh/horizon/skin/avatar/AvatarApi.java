package dev.dsmnh.horizon.skin.avatar;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import dev.dsmnh.horizon.skin.api.SkinProvider;

/** HorizonSkin 向聊天界面提供的稳定头像数据入口；只交付 CPU 投影结果，不暴露内部缓存。 */
public final class AvatarApi {
    public static final int API_VERSION = 1;
    private static volatile SkinAvatarService service;

    private AvatarApi() {}

    public static int apiVersion() { return API_VERSION; }

    /** 提供者已安装且服务可用时为 true；加载早期可先 false，调用方应稍后重试。 */
    public static boolean isReady() {
        SkinAvatarService current = service;
        return current != null && current.isReady();
    }

    public static AvatarResult peek(UUID uuid, String playerName) {
        SkinAvatarService current = service;
        return current == null ? AvatarResult.unavailable() : current.peek(uuid, playerName);
    }

    public static CompletableFuture<AvatarResult> resolve(UUID uuid, String playerName) {
        SkinAvatarService current = service;
        if (current == null) return CompletableFuture.completedFuture(AvatarResult.unavailable());
        return current.resolve(uuid, playerName);
    }

    /** 运行时安装自身提供者；传 null 卸载。其他模组无需调用。 */
    public static synchronized void install(SkinProvider provider) {
        service = provider == null ? null : new SkinAvatarService(provider);
    }
}
