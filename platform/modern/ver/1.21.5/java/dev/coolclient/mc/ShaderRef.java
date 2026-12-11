package dev.coolclient.mc;

/**
 * 1.21.5+: there is no CoreShaders. All immediate drawing in this overlay goes through
 * {@link ImmediateGl} with its own programs, so shader selection here is a no-op.
 */
public final class ShaderRef {
    private ShaderRef() {}

    public static void positionColor() {}

    public static void positionTexColor() {}
}
