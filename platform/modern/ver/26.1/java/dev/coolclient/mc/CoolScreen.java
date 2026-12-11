package dev.coolclient.mc;

import com.mojang.blaze3d.platform.Window;
import dev.coolclient.core.CoolClient;
import dev.coolclient.core.gui.UIScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Vanilla screen that hosts a core {@link UIScreen}. */
public final class CoolScreen extends Screen {
    public final UIScreen ui;

    public CoolScreen(UIScreen ui) {
        super(Component.literal("Cool Client"));
        this.ui = ui;
    }

    private float mx() {
        Window w = minecraft.getWindow();
        return (float) (minecraft.mouseHandler.xpos() * w.getGuiScaledWidth() / Math.max(1, w.getScreenWidth()));
    }

    private float my() {
        Window w = minecraft.getWindow();
        return (float) (minecraft.mouseHandler.ypos() * w.getGuiScaledHeight() / Math.max(1, w.getScreenHeight()));
    }

    @Override
    protected void init() {
        ui.init(width, height);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        if (minecraft.level != null && ui.blursWorld()) extractBlurredBackground(g);
        CoolClient.get().renderScreen(ui, PlatformImpl.RENDERER.frame(g), mx(), my(), delta);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        // Core screens draw their own backgrounds.
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        return ui.mouseClicked((float) event.x(), (float) event.y(), event.button());
    }

    @Override
    public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event) {
        return ui.mouseReleased((float) event.x(), (float) event.y(), event.button());
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        return ui.mouseScrolled((float) x, (float) y, vertical);
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        ui.keyPressed(event.key(), event.modifiers());
        return true;
    }

    @Override
    public boolean charTyped(net.minecraft.client.input.CharacterEvent event) {
        return ui.charTyped((char) event.codepoint());
    }

    @Override
    public void tick() { ui.tick(); }

    @Override
    public void removed() { ui.onClose(); }

    @Override
    public boolean isPauseScreen() { return ui.pausesGame(); }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
