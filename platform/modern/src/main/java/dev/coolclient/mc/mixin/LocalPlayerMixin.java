package dev.coolclient.mc.mixin;

import dev.coolclient.core.modules.utility.UtilityTweaks;
import dev.coolclient.mc.Hooks;
import dev.coolclient.mc.PlatformImpl;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    /** Drop Protection: the drop key asks twice for protected items. */
    @Inject(method = "drop", at = @At("HEAD"), cancellable = true)
    private void cool$drop(boolean fullStack, CallbackInfoReturnable<Boolean> cir) {
        if (!Hooks.ready()) return;
        if (!UtilityTweaks.DropProtection.allow(PlatformImpl.held())) cir.setReturnValue(false);
    }
}
