package com.huaxidesu.horizonskin.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;

/**
 * 以反射方式复用 HorizonChat 的本地 SkinCache。
 *
 * <p>优先使用更名后的 {@code dev.dsmnh.horizon.chat.skin.api}，同时保留对旧
 * AEMobileChat {@code com.huaxidesu.gtnchat.skin.api} 的回退。聊天模组缺失或尚未初始化时不加载其任何类。
 */
public final class SkinCacheBridge {

    /** 新版包在前，旧包只用于已安装旧聊天模组的客户端。 */
    static final String[] API_PACKAGES = {
        "dev.dsmnh.horizon.chat.skin.api",
        "com.huaxidesu.gtnchat.skin.api"
    };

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
        ClassLoader loader = SkinCacheBridge.class.getClassLoader();
        for (String pkg : API_PACKAGES) {
            try {
                if (bind(loader, pkg)) return;
            } catch (ClassNotFoundException ignored) {
                // 该代聊天模组未安装，继续尝试下一候选包名。
            } catch (Throwable ignored) {
                // 包名存在但接口尚不可用，允许稍后重试；不向客户端日志输出反射堆栈。
            }
        }
        available = false;
        // 类可能由稍后完成的模组初始化或服务安装后才可用；下次查询重新探测。
        initialized = false;
    }

    /** 绑定一个包名的 SkinApi；返回 true 表示已取得可用 provider。 */
    private static boolean bind(ClassLoader loader, String pkg) throws Exception {
        Class<?> api = Class.forName(pkg + ".SkinApi", false, loader);
        Class<?> provider = Class.forName(pkg + ".SkinProvider", false, loader);
        Class<?> identity = Class.forName(pkg + ".SkinIdentity", false, loader);
        Method apiProvider = api.getMethod("provider");
        Object instance = apiProvider.invoke(null);
        if (instance == null) return false;
        Method id = provider.getMethod("id");
        Object idValue = id.invoke(instance);
        if ("disabled".equals(String.valueOf(idValue))) return false;
        skinApiClass = api;
        providerInterface = provider;
        providerMethod = apiProvider;
        identityOfMethod = identity.getMethod("of", UUID.class, String.class);
        resolveMethod = provider.getMethod("resolve", identity);
        readTextureMethod = provider.getMethod("readTexture", String.class);
        available = true;
        return true;
    }

    /** 测试用：丢弃已绑定的反射入口，使下一次查询按真实初始化流程重新探测。 */
    static synchronized void resetForTests() {
        initialized = false;
        available = false;
        skinApiClass = null;
        providerInterface = null;
        providerMethod = null;
        identityOfMethod = null;
        resolveMethod = null;
        readTextureMethod = null;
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
