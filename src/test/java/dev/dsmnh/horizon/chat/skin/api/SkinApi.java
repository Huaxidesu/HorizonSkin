package dev.dsmnh.horizon.chat.skin.api;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;

/** 测试夹具：模拟新版 HorizonChat 的 SkinApi.provider() 与安装提供者。 */
public final class SkinApi {
    private static final SkinProvider DISABLED = new SkinProvider() {
        @Override public String id() { return "disabled"; }
        @Override public CompletableFuture<SkinSnapshot> resolve(SkinIdentity identity) {
            return CompletableFuture.completedFuture(SkinSnapshot.unavailable());
        }
        @Override public byte[] readTexture(String contentHash) throws IOException {
            throw new IOException("disabled");
        }
    };
    private static volatile SkinProvider active = DISABLED;

    private SkinApi() {}

    public static SkinProvider provider() {
        return active;
    }

    public static void setProviderForTest(SkinProvider provider) {
        active = provider == null ? DISABLED : provider;
    }
}
