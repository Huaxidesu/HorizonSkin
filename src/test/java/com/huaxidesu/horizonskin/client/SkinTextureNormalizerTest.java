package com.huaxidesu.horizonskin.client;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.fail;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import javax.imageio.ImageIO;

import org.junit.Test;

public class SkinTextureNormalizerTest {

    private static byte[] png(BufferedImage image) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private static BufferedImage image(int width, int height) {
        return new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    }

    @Test
    public void modern64x64KeepsEveryPixelAndAlpha() throws Exception {
        BufferedImage source = image(64, 64);
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) source.setRGB(x, y, 0x80112233 + x * 31 + y * 131);
        }
        BufferedImage out = SkinTextureNormalizer.normalize(png(source));
        assertEquals(64, out.getWidth());
        assertEquals(64, out.getHeight());
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) assertEquals(source.getRGB(x, y), out.getRGB(x, y));
        }
    }

    @Test
    public void legacy64x32CopiesRightLimbsIntoMissingLeftSlots() throws Exception {
        BufferedImage source = image(64, 32);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 64; x++) source.setRGB(x, y, 0xFF010203 + x * 7 + y * 1009);
        }
        source.setRGB(2, 18, 0xFFAA0102);
        source.setRGB(42, 18, 0xFFBB0304);
        BufferedImage out = SkinTextureNormalizer.normalize(png(source));
        assertEquals(64, out.getHeight());
        assertEquals(source.getRGB(0, 16), out.getRGB(16, 48));
        assertEquals(source.getRGB(2, 18), out.getRGB(18, 50));
        assertEquals(source.getRGB(15, 31), out.getRGB(31, 63));
        assertEquals(source.getRGB(40, 16), out.getRGB(32, 48));
        assertEquals(source.getRGB(42, 18), out.getRGB(34, 50));
        assertEquals(source.getRGB(55, 31), out.getRGB(47, 63));
    }

    @Test
    public void legacyOpaqueHatIsTreatedAsNoHat() throws Exception {
        BufferedImage source = image(64, 32);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 64; x++) source.setRGB(x, y, 0xFF336699);
        }
        BufferedImage out = SkinTextureNormalizer.normalize(png(source));
        assertEquals(0, out.getRGB(32, 0) >>> 24);
        assertEquals(0, out.getRGB(63, 15) >>> 24);
        assertEquals(0xFF336699, out.getRGB(0, 0));
    }

    @Test
    public void legacyTransparentHatIsPreserved() throws Exception {
        BufferedImage source = image(64, 32);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 64; x++) source.setRGB(x, y, 0xFF336699);
        }
        source.setRGB(40, 4, 0x44336699);
        BufferedImage out = SkinTextureNormalizer.normalize(png(source));
        assertEquals(0x44336699, out.getRGB(40, 4));
    }

    @Test
    public void rejectsInvalidDataAndDimensions() throws Exception {
        try {
            SkinTextureNormalizer.normalize(new byte[] { 1, 2, 3 });
            fail("empty bytes should be rejected");
        } catch (IOException expected) {}
        BufferedImage wrong = image(32, 32);
        try {
            SkinTextureNormalizer.normalize(png(wrong));
            fail("unsupported size should be rejected");
        } catch (IOException expected) {}
        assertNotNull(SkinTextureNormalizer.normalize(png(image(64, 64))));
    }

    @Test
    public void modernHdSkinIsAveragedInto64Grid() throws Exception {
        BufferedImage source = image(256, 256);
        for (int y = 0; y < 256; y++) {
            for (int x = 0; x < 256; x++) {
                int color = ((x / 4 + y / 4) % 2 == 0) ? 0xFF112233 : 0xFFEEDDCC;
                source.setRGB(x, y, color);
            }
        }
        source.setRGB(12 * 4, 12 * 4, 0x80102030);
        BufferedImage out = SkinTextureNormalizer.normalize(png(source));
        assertEquals(64, out.getWidth());
        assertEquals(64, out.getHeight());
        assertEquals(source.getRGB(0, 0), out.getRGB(0, 0));
        assertEquals(source.getRGB(16, 0), out.getRGB(4, 0));
        assertEquals(source.getRGB(128, 128), out.getRGB(32, 32));
        assertEquals(source.getRGB(255, 255), out.getRGB(63, 63));
    }

    @Test
    public void legacyHdSkinUpscalesToModernLayout() throws Exception {
        BufferedImage source = image(128, 64);
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 128; x++) source.setRGB(x, y, 0xFF336699);
        }
        for (int y = 36; y < 38; y++) {
            for (int x = 4; x < 6; x++) source.setRGB(x, y, 0xFFAA0102);
        }
        BufferedImage out = SkinTextureNormalizer.normalize(png(source));
        assertEquals(64, out.getWidth());
        assertEquals(64, out.getHeight());
        assertEquals(0xFF336699, out.getRGB(0, 16));
        assertEquals(0xFFAA0102, out.getRGB(18, 50));
        assertEquals(0xFF336699, out.getRGB(34, 50));
        assertEquals(0, out.getRGB(32, 0) >>> 24);
    }
}
