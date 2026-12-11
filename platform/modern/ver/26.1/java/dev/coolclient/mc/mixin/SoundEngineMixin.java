package dev.coolclient.mc.mixin;

import dev.coolclient.core.modules.utility.UtilityTweaks;
import dev.coolclient.mc.Hooks;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sounds: per-sound volume on top of the vanilla category sliders. */
@Mixin(SoundEngine.class)
public abstract class SoundEngineMixin {
    @Inject(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("RETURN"), cancellable = true)
    private void cool$volume(SoundInstance sound, CallbackInfoReturnable<Float> cir) {
        if (!Hooks.ready()) return;
        float f = UtilityTweaks.Sounds.volume(sound.getIdentifier().toString());
        if (f != 1f) cir.setReturnValue(Math.max(0f, Math.min(1f, cir.getReturnValueF() * f)));
    }
}
