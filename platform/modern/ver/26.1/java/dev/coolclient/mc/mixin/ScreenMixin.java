package dev.coolclient.mc.mixin;

import dev.coolclient.core.modules.visual.RenderTweaks;
import dev.coolclient.mc.CoolScreen;
import dev.coolclient.mc.Hooks;
import dev.coolclient.mc.PlatformImpl;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Menu Blur for in-world menus (pause, options ...): Cool Client's blur replaces vanilla's. */
@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Unique private boolean cool$blurred;

    @Inject(method = "extractBackground", at = @At("HEAD"))
    private void cool$blur(GuiGraphicsExtractor g, int mx, int my, float delta, CallbackInfo ci) {
        cool$blurred = false;
        if (!Hooks.ready() || (Object) this instanceof CoolScreen || Minecraft.getInstance().level == null) return;
        cool$blurred = RenderTweaks.MenuBlur.draw(PlatformImpl.RENDERER.frame(g), false);
    }

    @Redirect(method = "extractBackground", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractBlurredBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
    private void cool$vanillaBlur(Screen screen, GuiGraphicsExtractor g) {
        if (!cool$blurred) ((ScreenInvoker) screen).cool$extractBlurredBackground(g);
    }
}
