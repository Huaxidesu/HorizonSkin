package com.huaxidesu.horizonskin.mixins;

import net.minecraft.client.resources.SkinManager;
import net.minecraft.util.ResourceLocation;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.huaxidesu.horizonskin.client.SkinApplier;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;

/**
 * 只接管玩家 SKIN 的应用入口。
 *
 * <p>SSB 注入的是 {@code func_152789_a} 内部下载/解析指令；本 Mixin 在
 * {@code func_152790_a} 的 HEAD 启动 SkinCache 解析，并在 {@code func_152789_a}
 * 的 HEAD 抑制受管玩家的 SKIN 下载，保留 CAPE 及其它类型原流程。
 */
@Mixin(value = SkinManager.class, priority = 1200)
public abstract class MixinSkinManager {

    @Inject(method = "func_152790_a", at = @At("HEAD"))
    private void horizonskin$observePlayerRequest(GameProfile profile, SkinManager.SkinAvailableCallback callback,
        boolean requireSecure, CallbackInfo ci) {
        try {
            SkinApplier.onPlayerRequest(profile, callback);
        } catch (Throwable ignored) {
            // 皮肤增强失败不得影响原版皮肤流程。
        }
    }

    @Inject(method = "func_152789_a", at = @At("HEAD"), cancellable = true)
    private void horizonskin$suppressManagedSkin(MinecraftProfileTexture texture, MinecraftProfileTexture.Type type,
        SkinManager.SkinAvailableCallback callback, CallbackInfoReturnable<ResourceLocation> cir) {
        try {
            if (type == MinecraftProfileTexture.Type.SKIN && SkinApplier.shouldSuppressSkin(callback)) {
                cir.setReturnValue(null);
            }
        } catch (Throwable ignored) {
            // 发生异常时放行原版/SSB 流程。
        }
    }
}
