package dev.coolclient.mc;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import dev.coolclient.core.api.Input;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** 26.1/26.2 still use GLFW-backed InputConstants (the SDL switch landed in 26.3). */
final class InputImpl implements Input {
    private static Window window() { return Minecraft.getInstance().getWindow(); }

    @Override
    public boolean isKeyDown(int glfwKey) {
        return glfwKey > 0 && InputConstants.isKeyDown(window(), glfwKey);
    }

    @Override
    public boolean isMouseDown(int button) {
        return button >= 0 && GLFW.glfwGetMouseButton(window().handle(), button) == GLFW.GLFW_PRESS;
    }
}
