package dev.dsmnh.horizon.skin.avatar;

import java.awt.image.BufferedImage;

import com.huaxidesu.horizonskin.client.SkinTextureNormalizer;

/** 从原始皮肤 PNG 生成 8×8 正脸头像；与渲染缩放共用解码及像素平均规则。 */
public final class AvatarProjection {
    /** 投影算法版本；改变采样或叠加规则时必须递增，使旧 GL 纹理失效。 */
    public static final int VERSION = 1;

    private AvatarProjection() {}

    public static AvatarFace project(byte[] png, String contentHash) {
        if (contentHash == null || contentHash.isEmpty()) return null;
        try {
            BufferedImage source = SkinTextureNormalizer.decodePng(png);
            int width = source.getWidth();
            int height = source.getHeight();
            int scale = width / 64;
            boolean modern = height == width;
            int[] pixels = new int[AvatarFace.PIXELS];
            for (int y = 0; y < AvatarFace.HEIGHT; y++) {
                for (int x = 0; x < AvatarFace.WIDTH; x++) {
                    int base = SkinTextureNormalizer.averageRegion(source, (8 + x) * scale, (8 + y) * scale, scale);
                    if (modern) {
                        int hat = SkinTextureNormalizer.averageRegion(source, (40 + x) * scale, (8 + y) * scale, scale);
                        int hatAlpha = hat >>> 24;
                        if (hatAlpha > 0) base = SkinTextureNormalizer.blend(base, hat, hatAlpha);
                    }
                    pixels[y * AvatarFace.WIDTH + x] = base | 0xff000000;
                }
            }
            return new AvatarFace(contentHash + ".a" + VERSION, pixels);
        } catch (Throwable invalidImage) {
            return null;
        }
    }
}
