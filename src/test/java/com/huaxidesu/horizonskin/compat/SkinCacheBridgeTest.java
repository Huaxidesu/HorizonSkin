package com.huaxidesu.horizonskin.compat;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import dev.dsmnh.horizon.chat.skin.api.ResolvedSkin;
import dev.dsmnh.horizon.chat.skin.api.SkinApi;
import dev.dsmnh.horizon.chat.skin.api.SkinIdentity;
import dev.dsmnh.horizon.chat.skin.api.SkinModel;
import dev.dsmnh.horizon.chat.skin.api.SkinProvider;
import dev.dsmnh.horizon.chat.skin.api.SkinResultState;
import dev.dsmnh.horizon.chat.skin.api.SkinSnapshot;
import dev.dsmnh.horizon.chat.skin.api.SkinTexture;

/** 验证更名后 dev.dsmnh.horizon.chat.skin.api 的反射路径、数据映射与延迟初始化。 */
public class SkinCacheBridgeTest {

    @Before
    public void resetBefore() {
        SkinCacheBridge.resetForTests();
        SkinApi.setProviderForTest(null);
    }

    @After
    public void resetAfter() {
        SkinCacheBridge.resetForTests();
        SkinApi.setProviderForTest(null);
    }

    @Test
    public void resolvesTextureAndSlimModelThroughRenamedHorizonChatApi() throws Exception {
        final UUID player = UUID.fromString("12345678-1234-5678-9abc-def012345678");
        final AtomicReference<SkinIdentity> requested = new AtomicReference<SkinIdentity>();
        final byte[] png = new byte[] { (byte) 0x89, 0x50, 0x4e, 0x47, 1, 2, 3 };
        SkinApi.setProviderForTest(new SkinProvider() {
            @Override public String id() { return "builtin"; }
            @Override public CompletableFuture<SkinSnapshot> resolve(SkinIdentity identity) {
                requested.set(identity);
                SkinTexture texture = new SkinTexture("https://example.invalid/skin", "abc123", SkinModel.SLIM);
                return CompletableFuture.completedFuture(SkinSnapshot.found(new ResolvedSkin(texture, null, null), "builtin"));
            }
            @Override public byte[] readTexture(String contentHash) throws IOException {
                if (!"abc123".equals(contentHash)) throw new IOException("missing");
                return png.clone();
            }
        });

        assertTrue(SkinCacheBridge.isAvailable());
        SkinCacheBridge.Result result = SkinCacheBridge.resolve("Player", player).get(2, TimeUnit.SECONDS);
        assertEquals(SkinCacheBridge.State.FOUND, result.state);
        assertEquals("abc123", result.contentHash);
        assertEquals(SkinCacheBridge.Model.SLIM, result.model);
        assertEquals(player, requested.get().uuid);
        assertEquals("Player", requested.get().name);
        assertArrayEquals(png, SkinCacheBridge.readTexture("abc123"));
        assertNull(SkinCacheBridge.readTexture("missing"));
    }

    @Test
    public void mapsMissingSnapshotWithoutInventingTexture() throws Exception {
        SkinApi.setProviderForTest(new SkinProvider() {
            @Override public String id() { return "builtin"; }
            @Override public CompletableFuture<SkinSnapshot> resolve(SkinIdentity identity) {
                return CompletableFuture.completedFuture(SkinSnapshot.missing("builtin"));
            }
            @Override public byte[] readTexture(String contentHash) throws IOException { throw new IOException("missing"); }
        });

        SkinCacheBridge.Result result = SkinCacheBridge.resolve("Player", null).get(2, TimeUnit.SECONDS);
        assertEquals(SkinCacheBridge.State.MISSING, result.state);
        assertNull(result.contentHash);
    }

    @Test
    public void retriesWhenProviderWasDisabledDuringEarlyModInitialization() throws Exception {
        // 首次查询时聊天模组已加载但本地 SkinCache 尚未安装提供者。
        assertFalse(SkinCacheBridge.isAvailable());
        SkinApi.setProviderForTest(new SkinProvider() {
            @Override public String id() { return "builtin"; }
            @Override public CompletableFuture<SkinSnapshot> resolve(SkinIdentity identity) {
                SkinTexture texture = new SkinTexture("https://example.invalid/skin", "late", SkinModel.DEFAULT);
                return CompletableFuture.completedFuture(SkinSnapshot.found(new ResolvedSkin(texture, null, null), "builtin"));
            }
            @Override public byte[] readTexture(String contentHash) throws IOException { throw new IOException("missing"); }
        });

        assertTrue("provider 就绪后应重新探测成功", SkinCacheBridge.isAvailable());
        SkinCacheBridge.Result result = SkinCacheBridge.resolve("Player", null).get(2, TimeUnit.SECONDS);
        assertEquals(SkinCacheBridge.State.FOUND, result.state);
        assertEquals(SkinCacheBridge.Model.DEFAULT, result.model);
    }

    @Test
    public void exceptionalFutureAndUnavailableSnapshotDegradeWithoutThrowing() throws Exception {
        final AtomicReference<CompletableFuture<SkinSnapshot>> upstream = new AtomicReference<CompletableFuture<SkinSnapshot>>();
        SkinApi.setProviderForTest(new SkinProvider() {
            @Override public String id() { return "builtin"; }
            @Override public CompletableFuture<SkinSnapshot> resolve(SkinIdentity identity) {
                CompletableFuture<SkinSnapshot> future = new CompletableFuture<SkinSnapshot>();
                upstream.set(future);
                return future;
            }
            @Override public byte[] readTexture(String contentHash) throws IOException { throw new IOException("missing"); }
        });
        CompletableFuture<SkinCacheBridge.Result> pending = SkinCacheBridge.resolve("Player", null);
        upstream.get().completeExceptionally(new IOException("network"));
        assertEquals(SkinCacheBridge.State.UNAVAILABLE, pending.get(2, TimeUnit.SECONDS).state);

        SkinApi.setProviderForTest(new SkinProvider() {
            @Override public String id() { return "builtin"; }
            @Override public CompletableFuture<SkinSnapshot> resolve(SkinIdentity identity) {
                return CompletableFuture.completedFuture(SkinSnapshot.unavailable());
            }
            @Override public byte[] readTexture(String contentHash) throws IOException { throw new IOException("missing"); }
        });
        SkinCacheBridge.Result unavailable = SkinCacheBridge.resolve("Player", null).get(2, TimeUnit.SECONDS);
        assertEquals(SkinCacheBridge.State.UNAVAILABLE, unavailable.state);
    }

    @Test
    public void newApiPackageIsPreferredBeforeLegacyPackage() {
        assertEquals("dev.dsmnh.horizon.chat.skin.api", SkinCacheBridge.API_PACKAGES[0]);
        assertEquals("com.huaxidesu.gtnchat.skin.api", SkinCacheBridge.API_PACKAGES[1]);
    }
}
