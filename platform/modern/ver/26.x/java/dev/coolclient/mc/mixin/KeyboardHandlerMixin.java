package dev.coolclient.mc.mixin;

import dev.coolclient.core.CoolClient;
import dev.coolclient.mc.Hooks;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void cool$key(long window, int action, net.minecraft.client.input.KeyEvent event, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (!Hooks.ready() || window != mc.getWindow().handle() || mc.gui.screen() != null || action == 2) return;
        if (CoolClient.get().onKey(event.key(), action == 1)) ci.cancel();
    }
}
