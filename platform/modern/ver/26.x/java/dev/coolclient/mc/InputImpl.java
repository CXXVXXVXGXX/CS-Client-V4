package dev.coolclient.mc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.coolclient.core.api.Input;

/** 26.x uses SDL input: key state is polled by value, mouse buttons are event-driven only. */
final class InputImpl implements Input {
    @Override
    public boolean isKeyDown(int key) {
        return key > 0 && InputConstants.isKeyDown(key);
    }

    @Override
    public boolean isMouseDown(int button) {
        return false;
    }
}
