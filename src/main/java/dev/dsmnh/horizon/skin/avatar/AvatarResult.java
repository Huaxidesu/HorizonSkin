package dev.dsmnh.horizon.skin.avatar;

/** 头像查询结果；只有 FOUND 携带像素，其他状态由 Chat 显示自己的 UI 占位。 */
public final class AvatarResult {
    public enum State { FOUND, MISSING, UNAVAILABLE }

    private final State state;
    private final AvatarFace face;

    private AvatarResult(State state, AvatarFace face) {
        this.state = state;
        this.face = face;
    }

    public static AvatarResult found(AvatarFace face) {
        if (face == null) throw new IllegalArgumentException("face required for FOUND");
        return new AvatarResult(State.FOUND, face);
    }

    public static AvatarResult missing() { return new AvatarResult(State.MISSING, null); }

    public static AvatarResult unavailable() { return new AvatarResult(State.UNAVAILABLE, null); }

    public State state() { return state; }
    public AvatarFace face() { return state == State.FOUND ? face : null; }
}
