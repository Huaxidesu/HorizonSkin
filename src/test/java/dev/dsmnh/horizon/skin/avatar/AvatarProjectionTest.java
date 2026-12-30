package dev.dsmnh.horizon.skin.avatar;

import static org.junit.Assert.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import org.junit.Test;

public class AvatarProjectionTest {
    private static byte[] png(BufferedImage image) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream(); ImageIO.write(image, "png", out); return out.toByteArray();
    }
    private static void fill(BufferedImage image, int left, int top, int width, int height, int argb) {
        for (int y = top; y < top + height; y++) for (int x = left; x < left + width; x++) image.setRGB(x, y, argb);
    }
    @Test public void modernFaceBlendsHatAndIsOpaque() throws Exception {
        BufferedImage skin = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        fill(skin, 8, 8, 8, 8, 0xffff0000); fill(skin, 40, 8, 8, 8, 0x800000ff);
        AvatarFace face = AvatarProjection.project(png(skin), "content");
        assertNotNull(face); assertEquals(64, face.argbPixels().length);
        assertEquals(0xff7f0080, face.argbPixels()[0]); assertEquals("content.a1", face.revision());
    }
    @Test public void legacySkinDoesNotBlendHatLayer() throws Exception {
        BufferedImage skin = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        fill(skin, 8, 8, 8, 8, 0xffff0000); fill(skin, 40, 8, 8, 8, 0xff0000ff);
        int[] pixels = AvatarProjection.project(png(skin), "legacy").argbPixels();
        for (int pixel : pixels) assertEquals(0xffff0000, pixel);
    }
    @Test public void highDensityUsesAreaNotPointSample() throws Exception {
        BufferedImage skin = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        fill(skin, 16, 16, 2, 2, 0xffff0000); // 左上子像素；中心点采样会得到透明。
        for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++) skin.setRGB((8 + x) * 2, (8 + y) * 2, 0xffff0000);
        AvatarFace face = AvatarProjection.project(png(skin), "hd");
        assertEquals(0xffff0000, face.argbPixels()[0]);
    }
    @Test public void invalidOrEmptyDataIsUnavailable() {
        assertNull(AvatarProjection.project(null, "h")); assertNull(AvatarProjection.project(new byte[]{1,2,3}, "h"));
    }
}
