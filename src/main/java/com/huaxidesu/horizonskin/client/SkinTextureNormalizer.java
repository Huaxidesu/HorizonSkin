package com.huaxidesu.horizonskin.client;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

import javax.imageio.ImageIO;

/** 将皮肤 PNG 校验并归一化为 SSB 模型使用的 64×64 ARGB 纹理。 */
public final class SkinTextureNormalizer {

    private SkinTextureNormalizer() {}

    /** 校验并解码皮肤 PNG；渲染归一化与头像投影共用此入口。 */
    public static BufferedImage decodePng(byte[] png) throws IOException {
        if (png == null || png.length < 8) throw new IOException("empty skin image");
        if (!(png[0] == (byte) 0x89 && png[1] == 'P' && png[2] == 'N' && png[3] == 'G')) {
            throw new IOException("not a PNG image");
        }
        BufferedImage source = ImageIO.read(new ByteArrayInputStream(png));
        if (source == null) throw new IOException("PNG decode failed");
        int width = source.getWidth();
        int height = source.getHeight();
        if (width < 64 || width > 4096 || width % 64 != 0 || (height != width && height != width / 2)) {
            throw new IOException("unsupported skin size " + width + "x" + height);
        }
        return source;
    }

    public static BufferedImage normalize(byte[] png) throws IOException {
        BufferedImage source = decodePng(png);
        int width = source.getWidth();
        int height = source.getHeight();
        int scale = width / 64;
        BufferedImage normalized = source;
        if (scale > 1) {
            // 高清皮肤（LittleSkin 常见 128×128、1024×512 等）按 alpha 加权缩小到逻辑 64 像素网格。
            normalized = new BufferedImage(64, height / scale, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < normalized.getHeight(); y++) {
                for (int x = 0; x < 64; x++) normalized.setRGB(x, y, averageRegion(source, x * scale, y * scale, scale));
            }
        }
        BufferedImage output = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = output.createGraphics();
        try {
            g.setComposite(AlphaComposite.Src);
            g.drawImage(normalized, 0, 0, null);
        } finally {
            g.dispose();
        }
        if (normalized.getHeight() == 32) expandLegacy(output);
        return output;
    }

    /** 将皮肤的一个逻辑像素区域按 alpha 加权平均，供高清渲染缩放与头像投影复用。 */
    public static int averageRegion(BufferedImage image, int left, int top, int span) {
        long alphaSum = 0L, red = 0L, green = 0L, blue = 0L;
        for (int y = top; y < top + span; y++) {
            for (int x = left; x < left + span; x++) {
                int argb = image.getRGB(x, y);
                int a = argb >>> 24;
                alphaSum += a;
                red += (long) ((argb >> 16) & 0xff) * a;
                green += (long) ((argb >> 8) & 0xff) * a;
                blue += (long) (argb & 0xff) * a;
            }
        }
        if (alphaSum == 0L) return 0;
        long area = (long) span * span;
        int a = (int) (alphaSum / area);
        int r = (int) (red / alphaSum);
        int gr = (int) (green / alphaSum);
        int b = (int) (blue / alphaSum);
        return a << 24 | r << 16 | gr << 8 | b;
    }

    /** 按帽子层自身 alpha 叠到底层像素上。 */
    public static int blend(int base, int over, int overAlpha) {
        int inv = 255 - overAlpha;
        int r = (((over >> 16) & 0xff) * overAlpha + ((base >> 16) & 0xff) * inv) / 255;
        int g = (((over >> 8) & 0xff) * overAlpha + ((base >> 8) & 0xff) * inv) / 255;
        int b = ((over & 0xff) * overAlpha + (base & 0xff) * inv) / 255;
        return 0xff000000 | r << 16 | g << 8 | b;
    }

    /**
     * 64×32 旧皮肤没有左腿、左臂与身体外层区域。
     * 1.8 标准布局中左腿基座位于 (16,48)，左臂基座位于 (32,48)；
     * 将旧版右腿、右臂的完整 16×16 基座区域复制过去即可得到完整的 64×64 图。
     */
    private static void expandLegacy(BufferedImage image) {
        copyRegion(image, 0, 16, 16, 16, 16, 48);
        copyRegion(image, 40, 16, 16, 16, 32, 48);
        // 旧版帽子区域全不透明时表示没有帽子；存在透明像素时保留原帽子。
        if (!hasTransparentPixel(image, 32, 0, 32, 16)) {
            clearAlpha(image, 32, 0, 32, 16);
        }
    }

    private static void copyRegion(BufferedImage image, int sx, int sy, int w, int h, int dx, int dy) {
        int[] pixels = image.getRGB(sx, sy, w, h, null, 0, w);
        image.setRGB(dx, dy, w, h, pixels, 0, w);
    }

    private static boolean hasTransparentPixel(BufferedImage image, int x, int y, int w, int h) {
        for (int yy = y; yy < y + h; yy++) {
            for (int xx = x; xx < x + w; xx++) {
                if ((image.getRGB(xx, yy) >>> 24) != 0xFF) return true;
            }
        }
        return false;
    }

    private static void clearAlpha(BufferedImage image, int x, int y, int w, int h) {
        for (int yy = y; yy < y + h; yy++) {
            for (int xx = x; xx < x + w; xx++) {
                image.setRGB(xx, yy, image.getRGB(xx, yy) & 0x00FFFFFF);
            }
        }
    }
}
