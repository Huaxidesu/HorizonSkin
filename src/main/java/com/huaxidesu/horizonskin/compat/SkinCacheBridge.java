package com.huaxidesu.horizonskin.compat;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;

import dev.dsmnh.horizon.skin.api.SkinApi;
import dev.dsmnh.horizon.skin.api.SkinIdentity;
import dev.dsmnh.horizon.skin.api.SkinProvider;
import dev.dsmnh.horizon.skin.api.SkinResultState;
import dev.dsmnh.horizon.skin.api.SkinSnapshot;
import dev.dsmnh.horizon.skin.api.SkinTexture;

/** 将本模组自有的皮肤服务映射为渲染器使用的简化结果；不依赖其他模组或反射。 */
public final class SkinCacheBridge {
    public enum State { FOUND, MISSING, UNAVAILABLE }
    public enum Model { DEFAULT, SLIM }

    public static final class Result {
        public final State state;
        public final String contentHash;
        public final Model model;

        public Result(State state, String contentHash, Model model) {
            this.state = state; this.contentHash = contentHash; this.model = model;
        }

        static Result unavailable() { return new Result(State.UNAVAILABLE, null, Model.DEFAULT); }
    }

    private SkinCacheBridge() {}

    public static boolean isAvailable() {
        try {
            SkinProvider provider = SkinApi.provider();
            return provider != null && !"disabled".equals(provider.id());
        } catch (Throwable unavailable) { return false; }
    }

    public static CompletableFuture<Result> resolve(String name, UUID uuid) {
        if (!isAvailable() || ((name == null || name.isEmpty()) && uuid == null)) {
            return CompletableFuture.completedFuture(Result.unavailable());
        }
        try {
            return SkinApi.provider().resolve(SkinIdentity.of(uuid, name)).handle(new BiFunction<SkinSnapshot, Throwable, Result>() {
                @Override public Result apply(SkinSnapshot snapshot, Throwable error) {
                    if (error != null || snapshot == null) return Result.unavailable();
                    if (snapshot.state == SkinResultState.MISSING) return new Result(State.MISSING, null, Model.DEFAULT);
                    if (snapshot.state != SkinResultState.FOUND || snapshot.skin == null || snapshot.skin.skin == null) return Result.unavailable();
                    SkinTexture texture = snapshot.skin.skin;
                    if (texture.contentHash == null || texture.contentHash.isEmpty()) return Result.unavailable();
                    Model model = texture.model == dev.dsmnh.horizon.skin.api.SkinModel.SLIM ? Model.SLIM : Model.DEFAULT;
                    return new Result(State.FOUND, texture.contentHash, model);
                }
            });
        } catch (Throwable unavailable) { return CompletableFuture.completedFuture(Result.unavailable()); }
    }

    public static byte[] readTexture(String contentHash) {
        if (!isAvailable() || contentHash == null || contentHash.isEmpty()) return null;
        try { return SkinApi.provider().readTexture(contentHash); }
        catch (Throwable unavailable) { return null; }
    }
}
