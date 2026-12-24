package com.huaxidesu.horizonskin.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;

/** 以反射方式复用 AEMobileChat 的 SkinApi；AEMobileChat 缺失时不加载其任何类。 */
public final class SkinCacheBridge {

    public enum State {
        FOUND,
        MISSING,
        UNAVAILABLE
    }

    public enum Model {
        DEFAULT,
        SLIM
    }

    public static final class Result {
        public final State state;
        public final String contentHash;
        public final Model model;

        public Result(State state, String contentHash, Model model) {
            this.state = state;
            this.contentHash = contentHash;
            this.model = model;
        }

        public static Result unavailable() {
            return new Result(State.UNAVAILABLE, null, Model.DEFAULT);
        }
    }

    private static volatile boolean initialized;
    private static volatile boolean available;
    private static Class<?> skinApiClass;
    private static Class<?> providerInterface;
    private static Method providerMethod;
    private static Method identityOfMethod;
    private static Method resolveMethod;
    private static Method readTextureMethod;

    private SkinCacheBridge() {}

    private static synchronized void init() {
        if (initialized) return;
        initialized = true;
        try {
            ClassLoader loader = SkinCacheBridge.class.getClassLoader();
            Class<?> api = Class.forName("com.huaxidesu.gtnchat.skin.api.SkinApi", false, loader);
            Class<?> provider = Class.forName("com.huaxidesu.gtnchat.skin.api.SkinProvider", false, loader);
            Class<?> identity = Class.forName("com.huaxidesu.gtnchat.skin.api.SkinIdentity", false, loader);
            Method apiProvider = api.getMethod("provider");
            Object instance = apiProvider.invoke(null);
            if (instance == null) return;
            Method id = provider.getMethod("id");
            Object idValue = id.invoke(instance);
            if ("disabled".equals(String.valueOf(idValue))) return;
            skinApiClass = api;
            providerInterface = provider;
            providerMethod = apiProvider;
            identityOfMethod = identity.getMethod("of", UUID.class, String.class);
            resolveMethod = provider.getMethod("resolve", identity);
            readTextureMethod = provider.getMethod("readTexture", String.class);
            available = true;
        } catch (Throwable ignored) {
            // AEMobileChat 未安装或 SkinCache 尚未初始化：保持不可用，不输出堆栈到客户端日志。
            available = false;
            // 允许其它模组稍后完成初始化后再次探测。
            initialized = false;
        }
    }

    public static boolean isAvailable() {
        if (!initialized) init();
        return available;
    }

    /** 调用 SkinProvider.resolve；任何异常都转换为 UNAVAILABLE，不向调用线程抛出。 */
    public static CompletableFuture<Result> resolve(String name, UUID uuid) {
        if (!isAvailable()) return CompletableFuture.completedFuture(Result.unavailable());
        if ((name == null || name.isEmpty()) && uuid == null) {
            return CompletableFuture.completedFuture(Result.unavailable());
        }
        try {
            Object provider = providerMethod.invoke(null);
            Object identity = identityOfMethod.invoke(null, uuid, name);
            Object raw = resolveMethod.invoke(provider, identity);
            if (!(raw instanceof CompletableFuture)) return CompletableFuture.completedFuture(Result.unavailable());
            @SuppressWarnings("unchecked")
            CompletableFuture<Object> future = (CompletableFuture<Object>) raw;
            return future.handle(new BiFunction<Object, Throwable, Result>() {
                @Override
                public Result apply(Object snapshot, Throwable error) {
                    if (error != null || snapshot == null) return Result.unavailable();
                    return mapSnapshot(snapshot);
                }
            });
        } catch (Throwable t) {
            return CompletableFuture.completedFuture(Result.unavailable());
        }
    }

    public static byte[] readTexture(String contentHash) {
        if (!isAvailable() || contentHash == null || contentHash.isEmpty()) return null;
        try {
            Object provider = providerMethod.invoke(null);
            Object value = readTextureMethod.invoke(provider, contentHash);
            return value instanceof byte[] ? (byte[]) value : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static Result mapSnapshot(Object snapshot) {
        try {
            Field stateField = snapshot.getClass().getField("state");
            Object stateValue = stateField.get(snapshot);
            String stateName = String.valueOf(stateValue);
            if ("MISSING".equals(stateName)) return new Result(State.MISSING, null, Model.DEFAULT);
            if (!"FOUND".equals(stateName)) return Result.unavailable();
            Object resolved = snapshot.getClass().getField("skin").get(snapshot);
            if (resolved == null) return Result.unavailable();
            Object texture = resolved.getClass().getField("skin").get(resolved);
            if (texture == null) return Result.unavailable();
            String hash = String.valueOf(texture.getClass().getField("contentHash").get(texture));
            Object modelValue = texture.getClass().getField("model").get(texture);
            Model model = "SLIM".equals(String.valueOf(modelValue)) ? Model.SLIM : Model.DEFAULT;
            if (hash == null || hash.isEmpty() || "null".equals(hash)) return Result.unavailable();
            return new Result(State.FOUND, hash, model);
        } catch (Throwable t) {
            return Result.unavailable();
        }
    }
}
