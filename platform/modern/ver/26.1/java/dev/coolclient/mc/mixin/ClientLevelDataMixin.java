package dev.coolclient.mc.mixin;

import dev.coolclient.core.CoolClient;
import dev.coolclient.core.modules.visual.VisualTweaks;
import dev.coolclient.mc.Hooks;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Time Changer (26.x): day time now comes from the world clock, read through
 * {@code Level.getOverworldClockTime()}; overriding its return covers sky, light and the moon.
 */
@Mixin(Level.class)
public abstract class ClientLevelDataMixin {
    @Inject(method = "getOverworldClockTime", at = @At("HEAD"), cancellable = true, require = 0)
    private void cool$time(CallbackInfoReturnable<Long> cir) {
        if (!Hooks.ready()) return;
        VisualTweaks.TimeChanger t = CoolClient.get().modules().get(VisualTweaks.TimeChanger.class);
        if (t != null && t.isEnabled()) cir.setReturnValue((long) t.time.d());
    }
}
