package dev.dsmnh.horizon.chat.skin.api;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;

/** 仅保留 SkinCacheBridge 通过反射调用的方法签名。 */
public interface SkinProvider {
    String id();

    CompletableFuture<SkinSnapshot> resolve(SkinIdentity identity);

    byte[] readTexture(String contentHash) throws IOException;
}
