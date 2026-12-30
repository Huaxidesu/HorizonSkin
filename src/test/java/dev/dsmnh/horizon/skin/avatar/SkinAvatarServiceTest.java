package dev.dsmnh.horizon.skin.avatar;

import static org.junit.Assert.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javax.imageio.ImageIO;
import org.junit.After;
import org.junit.Test;
import dev.dsmnh.horizon.skin.api.*;

public class SkinAvatarServiceTest {
    private static final UUID ID = UUID.fromString("11111111-2222-3333-4444-555555555555");
    @After public void tearDown() { AvatarApi.install(null); }
    private static byte[] png() throws IOException {
        try {
            BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
            for (int y = 8; y < 16; y++) for (int x = 8; x < 16; x++) image.setRGB(x, y, 0xff336699);
            ByteArrayOutputStream out = new ByteArrayOutputStream(); ImageIO.write(image, "png", out); return out.toByteArray();
        } catch (IOException direct) { throw direct; } catch (Exception other) { throw new IOException(other); }
    }
    private static SkinSnapshot found(String hash) {
        ResolvedSkin skin = new ResolvedSkin(new SkinTexture("https://example.invalid/skin", hash, SkinModel.DEFAULT), null, null);
        return SkinSnapshot.found(skin, "test", false, true, 1L, Long.MAX_VALUE);
    }
    private static abstract class Fake implements SkinProvider {
        final AtomicInteger resolves = new AtomicInteger();
        public String id() { return "test"; } public SkinSnapshot peek(SkinIdentity identity) { return null; }
        public void invalidate(SkinIdentity identity) {} public void close() {}
        public byte[] readTexture(String hash) throws IOException { return png(); }
    }
    @Test public void resolvesOnceAndReturnsDefensivePixels() throws Exception {
        final byte[] data = png(); final CompletableFuture<SkinSnapshot> upstream = new CompletableFuture<SkinSnapshot>();
        Fake provider = new Fake() { public SkinSnapshot peek(SkinIdentity identity) { return found("abc"); } public CompletableFuture<SkinSnapshot> resolve(SkinIdentity identity) { resolves.incrementAndGet(); return upstream; } public byte[] readTexture(String h) { return data; } };
        AvatarApi.install(provider); assertTrue(AvatarApi.isReady());
        CompletableFuture<AvatarResult> pending = AvatarApi.resolve(ID, "Player"); assertFalse(pending.isDone());
        assertEquals("must subscribe to provider only once", 1, provider.resolves.get());
        upstream.complete(found("abc")); AvatarResult result = pending.get(2, TimeUnit.SECONDS);
        assertEquals(AvatarResult.State.FOUND, result.state()); assertEquals("abc.a1", result.face().revision());
        assertEquals(0xff336699, result.face().argbPixels()[0]); int[] stolen = result.face().argbPixels(); stolen[0] = 0;
        assertEquals(0xff336699, result.face().argbPixels()[0]);
        AvatarResult cached = AvatarApi.peek(ID, "Player"); assertEquals(AvatarResult.State.FOUND, cached.state());
        assertEquals(1, provider.resolves.get());
    }
    @Test public void missingIsNormalResultWithoutReadingTexture() throws Exception {
        Fake provider = new Fake() { public SkinSnapshot peek(SkinIdentity i) { return SkinSnapshot.missing("test", true, 1L, 2L); } public CompletableFuture<SkinSnapshot> resolve(SkinIdentity i) { return CompletableFuture.completedFuture(SkinSnapshot.missing("test", false, 1L, 2L)); } public byte[] readTexture(String h) throws IOException { throw new IOException("must not read"); } };
        AvatarApi.install(provider); AvatarResult r = AvatarApi.resolve(ID, "Nobody").get(2, TimeUnit.SECONDS);
        assertEquals(AvatarResult.State.MISSING, r.state()); assertNull(r.face());
        assertEquals(AvatarResult.State.MISSING, AvatarApi.peek(ID, "Nobody").state());
    }
    @Test public void failuresFailClosedAndDoNotClaimReadiness() throws Exception {
        Fake failing = new Fake() { public CompletableFuture<SkinSnapshot> resolve(SkinIdentity i) { return CompletableFuture.completedFuture(found("bad")); } public byte[] readTexture(String h) throws IOException { throw new IOException("gone"); } };
        AvatarApi.install(failing); assertEquals(AvatarResult.State.UNAVAILABLE, AvatarApi.resolve(ID, "P").get(2, TimeUnit.SECONDS).state());
        AvatarApi.install(new Fake() { public String id() { return "disabled"; } public CompletableFuture<SkinSnapshot> resolve(SkinIdentity i) { return null; } });
        assertFalse(AvatarApi.isReady()); assertEquals(AvatarResult.State.UNAVAILABLE, AvatarApi.peek(null, null).state());
    }
}
