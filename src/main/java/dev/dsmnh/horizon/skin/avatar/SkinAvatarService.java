package dev.dsmnh.horizon.skin.avatar;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

import dev.dsmnh.horizon.skin.api.SkinIdentity;
import dev.dsmnh.horizon.skin.api.SkinProvider;
import dev.dsmnh.horizon.skin.api.SkinResultState;
import dev.dsmnh.horizon.skin.api.SkinSnapshot;

/** Skin 本地头像投影服务：异步获取自身缓存数据，CPU 投影在独立线程完成，不接触 GL。 */
final class SkinAvatarService {
    private final SkinProvider provider;
    private final ExecutorService executor;
    private final ConcurrentHashMap<String, AvatarFace> projected = new ConcurrentHashMap<String, AvatarFace>();

    SkinAvatarService(SkinProvider provider) {
        this.provider = provider;
        this.executor = Executors.newSingleThreadExecutor(new ThreadFactory() {
            @Override
            public Thread newThread(Runnable runnable) {
                Thread thread = new Thread(runnable, "HorizonSkin-AvatarProjection");
                thread.setDaemon(true);
                return thread;
            }
        });
    }

    boolean isReady() {
        try { return provider != null && !"disabled".equals(provider.id()); }
        catch (Throwable unavailable) { return false; }
    }

    AvatarResult peek(UUID uuid, String name) {
        try {
            SkinSnapshot snapshot = provider.peek(SkinIdentity.of(uuid, name));
            if (snapshot == null) return AvatarResult.unavailable();
            if (snapshot.state == SkinResultState.MISSING) return AvatarResult.missing();
            if (snapshot.state != SkinResultState.FOUND || snapshot.skin == null || snapshot.skin.skin == null) {
                return AvatarResult.unavailable();
            }
            AvatarFace face = projected.get(snapshot.skin.skin.contentHash);
            return face == null ? AvatarResult.unavailable() : AvatarResult.found(face);
        } catch (Throwable unavailable) {
            return AvatarResult.unavailable();
        }
    }

    CompletableFuture<AvatarResult> resolve(final UUID uuid, final String name) {
        final CompletableFuture<AvatarResult> result = new CompletableFuture<AvatarResult>();
        final SkinIdentity identity;
        try { identity = SkinIdentity.of(uuid, name); }
        catch (Throwable badIdentity) { result.complete(AvatarResult.unavailable()); return result; }
        try {
            final CompletableFuture<SkinSnapshot> upstream = provider.resolve(identity);
            if (upstream == null) { result.complete(AvatarResult.unavailable()); return result; }
            // 只注册一次回调；已完成的上游结果也由投影线程处理，调用线程绝不等待。
            upstream.whenComplete(new java.util.function.BiConsumer<SkinSnapshot, Throwable>() {
                @Override public void accept(final SkinSnapshot value, Throwable error) {
                    if (error != null || value == null) { result.complete(AvatarResult.unavailable()); return; }
                    scheduleProjection(value, result);
                }
            });
        } catch (Throwable unavailable) {
            result.complete(AvatarResult.unavailable());
        }
        return result;
    }

    private void scheduleProjection(final SkinSnapshot snapshot, final CompletableFuture<AvatarResult> result) {
        if (snapshot.state == SkinResultState.MISSING) { result.complete(AvatarResult.missing()); return; }
        if (snapshot.state != SkinResultState.FOUND || snapshot.skin == null || snapshot.skin.skin == null) {
            result.complete(AvatarResult.unavailable()); return;
        }
        final String hash = snapshot.skin.skin.contentHash;
        AvatarFace cached = projected.get(hash);
        if (cached != null) { result.complete(AvatarResult.found(cached)); return; }
        try {
            executor.execute(new Runnable() {
                @Override public void run() {
                    try {
                        AvatarFace face = AvatarProjection.project(provider.readTexture(hash), hash);
                        if (face == null) { result.complete(AvatarResult.unavailable()); return; }
                        AvatarFace previous = projected.putIfAbsent(hash, face);
                        result.complete(AvatarResult.found(previous == null ? face : previous));
                    } catch (Throwable unavailable) { result.complete(AvatarResult.unavailable()); }
                }
            });
        } catch (Throwable rejected) { result.complete(AvatarResult.unavailable()); }
    }
}
