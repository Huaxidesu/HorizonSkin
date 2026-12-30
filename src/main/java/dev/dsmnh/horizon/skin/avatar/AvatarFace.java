package dev.dsmnh.horizon.skin.avatar;

/** 不可变的 8×8 ARGB 头像投影；revision 是 Chat 纹理缓存的版本键。 */
public final class AvatarFace {
    public static final int WIDTH = 8;
    public static final int HEIGHT = 8;
    public static final int PIXELS = WIDTH * HEIGHT;
    private final String revision;
    private final int[] argbPixels;

    public AvatarFace(String revision, int[] argbPixels) {
        if (revision == null || revision.isEmpty()) throw new IllegalArgumentException("revision cannot be empty");
        if (argbPixels == null || argbPixels.length != PIXELS) throw new IllegalArgumentException("avatar must contain 64 pixels");
        this.revision = revision;
        this.argbPixels = argbPixels.clone();
    }

    public String revision() { return revision; }

    /** 返回副本，调用方无法修改服务内保存的像素。 */
    public int[] argbPixels() { return argbPixels.clone(); }
}
