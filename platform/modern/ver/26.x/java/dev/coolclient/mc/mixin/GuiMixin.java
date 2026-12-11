package dev.coolclient.mc.mixin;

import dev.coolclient.core.CoolClient;
import dev.coolclient.core.modules.hud.PotionEffectsHud;
import dev.coolclient.core.modules.visual.Crosshair;
import dev.coolclient.mc.Hooks;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 26.x HUD hooks (vanilla HUD moved from Gui to Hud extraction). Only the core hooks survive:
 * post-world effects, the client HUD itself, custom crosshair and hiding vanilla effect icons.
 * Armor-bar tint, title scaling and scoreboard tweaks have no hook points here yet.
 */
@Mixin(Hud.class)
public abstract class GuiMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void cool$postWorld(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        Hooks.postWorld(g);
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void cool$render(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        Hooks.renderHud(g, delta.getGameTimeDeltaPartialTick(false));
    }

    @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
    private void cool$crosshair(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        if (Hooks.ready() && CoolClient.get().modules().active(Crosshair.class)) ci.cancel();
    }

    /** Hide the vanilla effect icons when Cool Client's Potion Effects HUD is on. */
    @Inject(method = "extractEffects", at = @At("HEAD"), cancellable = true)
    private void cool$effects(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        if (Hooks.ready() && CoolClient.get().modules().active(PotionEffectsHud.class)) ci.cancel();
    }
}
