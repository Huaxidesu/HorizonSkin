package com.huaxidesu.horizonskin.client;

import java.awt.image.BufferedImage;
import java.lang.ref.WeakReference;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.SkinManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.huaxidesu.horizonskin.HorizonSkinRuntime;
import com.huaxidesu.horizonskin.compat.SkinCacheBridge;
import com.huaxidesu.horizonskin.compat.SsbCompat;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;

/** 将 SkinCache 的解析结果应用到玩家皮肤；所有回调都在客户端主线程完成。 */
public final class SkinApplier {

    private static final Logger LOG = LogManager.getLogger("HorizonSkin");
    private static final SkinRequestTracker<UUID> REQUESTS = new SkinRequestTracker<UUID>();

    private SkinApplier() {}

    /** Mixin 在 SkinManager.func_152790_a 的 HEAD 调用；不取消原方法，原方法仍负责披风等其它类型。 */
    public static void onPlayerRequest(GameProfile profile, Object callback) {
        if (!HorizonSkinRuntime.isActive() || profile == null) return;
        if (!(callback instanceof EntityPlayer)) return;
        start(callback, profile.getId(), profile.getName());
    }

    /** Mixin 在 SkinManager.func_152789_a 的 HEAD 调用；仅抑制 SKIN 类型的原版/SSB 下载。 */
    public static boolean shouldSuppressSkin(Object callback) {
        if (!HorizonSkinRuntime.isActive()) return false;
        if (!(callback instanceof EntityPlayer)) return false;
        EntityPlayer player = (EntityPlayer) callback;
        if (!isTracked(callback)) {
            GameProfile profile = player.getGameProfile();
            if (profile != null) start(callback, profile.getId(), profile.getName());
        }
        return true;
    }

    private static boolean isTracked(Object callback) {
        UUID uuid = profileUuid(callback);
        return uuid != null && REQUESTS.isTracked(uuid);
    }

    /** 玩家对象在构造期就会被请求皮肤，此时实体 ID 尚未由服务端分配；UUID 才是稳定身份。 */
    private static UUID profileUuid(Object callback) {
        if (!(callback instanceof EntityPlayer)) return null;
        GameProfile profile = ((EntityPlayer) callback).getGameProfile();
        return profile == null ? null : profile.getId();
    }

    private static void start(final Object callback, UUID uuid, String name) {
        final long generation = REQUESTS.begin(uuid);
        if (HorizonSkinRuntime.debug()) {
            LOG.info("[HorizonSkin] 开始解析玩家皮肤: " + name + " generation=" + generation + " uuid=" + uuid
                + " generations=" + REQUESTS.snapshot());
        }
        CompletableFuture<SkinCacheBridge.Result> future;
        try {
            future = SkinCacheBridge.resolve(name, uuid);
        } catch (Throwable t) {
            return;
        }
        future.whenComplete((result, error) -> {
            if (HorizonSkinRuntime.debug()) {
                LOG.info("[HorizonSkin] 解析完成: " + name + " error=" + error + " state="
                    + (result == null ? "null" : result.state + "/" + result.contentHash + "/" + result.model));
            }
            if (error != null || result == null || result.state != SkinCacheBridge.State.FOUND) {
                if (HorizonSkinRuntime.debug()) {
                    LOG.info("[HorizonSkin] 皮肤无可用结果: " + name + " state="
                        + (result == null ? "null" : result.state));
                }
                return;
            }
            final SkinCacheBridge.Result resolved = result;
            try {
                HorizonSkinRuntime.textureExecutor().execute(() -> prepare(callback, uuid, generation, resolved));
            } catch (Throwable t) {
                if (HorizonSkinRuntime.debug()) LOG.warn("[HorizonSkin] 提交纹理准备任务失败", t);
            }
        });
    }

    private static void prepare(Object callback, final UUID uuid, long generation, SkinCacheBridge.Result result) {
        if (HorizonSkinRuntime.debug()) LOG.info("[HorizonSkin] 准备纹理: " + result.contentHash);
        byte[] bytes = SkinCacheBridge.readTexture(result.contentHash);
        if (bytes == null) {
            if (HorizonSkinRuntime.debug()) LOG.warn("[HorizonSkin] 读取缓存纹理失败: " + result.contentHash);
            return;
        }
        final BufferedImage image;
        try {
            image = SkinTextureNormalizer.normalize(bytes);
        } catch (Throwable t) {
            LOG.warn("[HorizonSkin] 皮肤 PNG 无法解析: " + result.contentHash, t);
            return;
        }
        final WeakReference<Object> callbackRef = new WeakReference<Object>(callback);
        try {
            Minecraft.getMinecraft().func_152344_a(new Runnable() {
                @Override
                public void run() {
                    if (HorizonSkinRuntime.debug()) LOG.info("[HorizonSkin] 主线程应用纹理: " + result.contentHash);
                    Object target = callbackRef.get();
                    if (target != null) apply(target, uuid, generation, result, image);
                    else if (HorizonSkinRuntime.debug()) LOG.info("[HorizonSkin] 回调对象已被回收");
                }
            });
        } catch (Throwable t) {
            if (HorizonSkinRuntime.debug()) LOG.warn("[HorizonSkin] 提交主线程纹理应用失败", t);
        }
    }

    private static void apply(Object callback, UUID uuid, long generation, SkinCacheBridge.Result result,
        BufferedImage image) {
        if (!isCurrent(uuid, generation)) {
            if (HorizonSkinRuntime.debug()) LOG.info("[HorizonSkin] 跳过过期代际: " + generation);
            return;
        }
        if (!(callback instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) callback;
        if (player.worldObj == null) {
            if (HorizonSkinRuntime.debug()) LOG.info("[HorizonSkin] 玩家已离开世界，跳过应用");
            return;
        }
        ResourceLocation location = SkinTextureRegistry.upload(result.contentHash, image);
        if (location == null) {
            LOG.warn("[HorizonSkin] 纹理上传返回空");
            return;
        }
        try {
            ((SkinManager.SkinAvailableCallback) callback).func_152121_a(MinecraftProfileTexture.Type.SKIN, location);
        } catch (Throwable t) {
            LOG.warn("[HorizonSkin] 应用玩家皮肤回调失败", t);
            return;
        }
        boolean slim = result.model == SkinCacheBridge.Model.SLIM;
        if (!SsbCompat.setSlim(player, slim)) SkinState.setSlim(player, slim);
        if (HorizonSkinRuntime.debug()) {
            LOG.info("[HorizonSkin] 已应用皮肤: " + result.contentHash + " model=" + result.model);
        }
    }

    private static boolean isCurrent(UUID uuid, long generation) {
        if (!REQUESTS.isCurrent(uuid, generation)) {
            if (HorizonSkinRuntime.debug()) {
                LOG.info("[HorizonSkin] 代际校验失败: uuid=" + uuid + " want=" + generation + " generations="
                    + REQUESTS.snapshot());
            }
            return false;
        }
        return true;
    }

    /** 断开连接时清理代际与纹理，防止旧请求覆盖下次登录。 */
    public static void onDisconnect() {
        if (HorizonSkinRuntime.debug()) LOG.info("[HorizonSkin] 断线清理 generations=" + REQUESTS.snapshot());
        REQUESTS.clear();
        SkinState.clear();
        // 本事件由 FML 在网络线程的断线回调中触发，只登记请求，纹理由客户端 tick 释放。
        SkinTextureRegistry.requestRelease();
    }

}
