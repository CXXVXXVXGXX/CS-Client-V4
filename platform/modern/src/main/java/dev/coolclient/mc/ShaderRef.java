package dev.coolclient.mc;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.CoreShaders;

/**
 * Shader selection, kept in one place so a Minecraft version can swap the API.
 * 1.21 and 1.21.1 don't have {@code CoreShaders}; their overlay uses the supplier form instead.
 */
public final class ShaderRef {
    private ShaderRef() {}

    public static void positionColor() {
        RenderSystem.setShader(CoreShaders.POSITION_COLOR);
    }

    public static void positionTexColor() {
        RenderSystem.setShader(CoreShaders.POSITION_TEX_COLOR);
    }
}
