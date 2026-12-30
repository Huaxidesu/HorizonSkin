package com.huaxidesu.horizonskin.compat;

import static org.junit.Assert.*;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.After;
import org.junit.Test;
import dev.dsmnh.horizon.skin.api.*;

public class SkinCacheBridgeTest {
    private static final String ID = "bridge-test";
    @After public void cleanup() { SkinApi.removeProvider(ID); }
    private static SkinSnapshot found(String hash) {
        ResolvedSkin skin = new ResolvedSkin(new SkinTexture("https://example.invalid/s", hash, SkinModel.SLIM), null, null);
        return SkinSnapshot.found(skin, "test", false, true, 1L, 9L);
    }
    @Test public void readsOwnProviderDirectlyWithoutAnyChatDependency() throws Exception {
        final UUID uuid = UUID.fromString("11111111-2222-3333-4444-555555555555"); final byte[] bytes = new byte[]{1,2,3};
        SkinApi.installProvider(ID, 42, new SkinProvider() {
            public String id() { return ID; } public SkinSnapshot peek(SkinIdentity i) { return null; }
            public CompletableFuture<SkinSnapshot> resolve(SkinIdentity i) { assertEquals(uuid, i.uuid); return CompletableFuture.completedFuture(found("own-hash")); }
            public void invalidate(SkinIdentity i) {} public byte[] readTexture(String h) { assertEquals("own-hash", h); return bytes; } public void close() {}
        });
        assertTrue(SkinCacheBridge.isAvailable()); SkinCacheBridge.Result r = SkinCacheBridge.resolve("Name", uuid).get();
        assertEquals(SkinCacheBridge.State.FOUND, r.state); assertEquals("own-hash", r.contentHash); assertEquals(SkinCacheBridge.Model.SLIM, r.model);
        assertArrayEquals(bytes, SkinCacheBridge.readTexture(r.contentHash)); SkinApi.removeProvider(ID);
        assertEquals(SkinCacheBridge.State.UNAVAILABLE, SkinCacheBridge.resolve("Name", uuid).get().state); assertNull(SkinCacheBridge.readTexture("own-hash"));
    }
    @Test public void mapsMissingAndUnavailableWithoutThrowing() throws Exception {
        assertEquals(SkinCacheBridge.State.UNAVAILABLE, SkinCacheBridge.resolve(null, null).get().state);
        SkinApi.installProvider(ID, 43, new SkinProvider() {
            public String id() { return ID; } public SkinSnapshot peek(SkinIdentity i) { return null; }
            public CompletableFuture<SkinSnapshot> resolve(SkinIdentity i) { return CompletableFuture.completedFuture(SkinSnapshot.missing("test", false, 1, 2)); }
            public void invalidate(SkinIdentity i) {} public byte[] readTexture(String h) throws IOException { throw new IOException(); } public void close() {}
        });
        assertEquals(SkinCacheBridge.State.MISSING, SkinCacheBridge.resolve("Nobody", null).get().state);
        assertNull(SkinCacheBridge.readTexture("x"));
    }
}
