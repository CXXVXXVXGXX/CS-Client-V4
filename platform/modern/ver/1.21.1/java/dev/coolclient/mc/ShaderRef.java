package dev.coolclient.mc;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.GameRenderer;

/** 1.21 / 1.21.1 have no CoreShaders; the shaders are fetched through GameRenderer suppliers. */
public final class ShaderRef {
    private ShaderRef() {}

    public static void positionColor() {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
    }

    public static void positionTexColor() {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
    }
}
