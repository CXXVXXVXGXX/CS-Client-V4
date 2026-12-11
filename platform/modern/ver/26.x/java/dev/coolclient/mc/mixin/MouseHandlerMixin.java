package dev.coolclient.mc.mixin;

import dev.coolclient.core.CoolClient;
import dev.coolclient.mc.Hooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Inject(method = "onButton", at = @At("HEAD"))
    private void cool$press(long window, net.minecraft.client.input.MouseButtonInfo info, int action, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (!Hooks.ready() || window != mc.getWindow().handle() || mc.gui.screen() != null) return;
        CoolClient.get().onMouseButton(info.button(), action == 1);
    }

    @org.spongepowered.asm.mixin.injection.Redirect(method = "onScroll", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;mouseScrolled(DDDD)Z"))
    private boolean cool$screenScroll(net.minecraft.client.gui.screens.Screen screen, double x, double y, double sx, double sy) {
        if (Hooks.ready() && sy != 0 && dev.coolclient.core.modules.utility.UtilityTweaks.Tooltips.scroll(sy)) return true;
        return screen.mouseScrolled(x, y, sx, sy);
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void cool$scroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (!Hooks.ready() || window != mc.getWindow().handle() || mc.gui.screen() != null || mc.player == null) return;
        if (vertical != 0 && CoolClient.get().onScroll(vertical)) ci.cancel();
    }
}
