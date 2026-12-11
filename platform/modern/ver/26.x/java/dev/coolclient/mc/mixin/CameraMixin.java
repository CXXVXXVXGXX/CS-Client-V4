package dev.coolclient.mc.mixin;

import dev.coolclient.core.CoolClient;
import dev.coolclient.core.modules.visual.Freelook;
import dev.coolclient.core.modules.visual.RenderTweaks;
import dev.coolclient.core.modules.visual.Zoom;
import dev.coolclient.mc.Hooks;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Freelook, third-person distance and FOV zoom on 26.x. Camera.setup is gone; rotation now goes
 * through alignWithEntity -> setRotation, and the FOV is passed into setupPerspective.
 */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private float yRot;
    @Shadow private float xRot;

    @Unique
    private static Freelook cool$freelook() {
        if (!Hooks.ready()) return null;
        Freelook f = CoolClient.get().modules().get(Freelook.class);
        return f != null && f.active() ? f : null;
    }

    @Inject(method = "setRotation", at = @At("HEAD"), cancellable = true, require = 0)
    private void cool$freelookRot(float yaw, float pitch, CallbackInfo ci) {
        Freelook f = cool$freelook();
        if (f == null) return;
        this.yRot = f.yaw();
        this.xRot = f.pitch();
        ci.cancel();
    }

    /** Camera module: third-person distance (vanilla 4 blocks, before the entity scale). */
    @ModifyArg(method = "alignWithEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"), index = 0, require = 0)
    private float cool$distance(float zoom) {
        return Hooks.ready() ? zoom * RenderTweaks.Camera.thirdPersonDistance() / 4f : zoom;
    }

    /** Zoom module: scale the perspective FOV handed to the projection setup. */
    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "setupPerspective", at = @At("HEAD"), argsOnly = true, ordinal = 2, require = 0)
    private float cool$zoomFov(float fov) {
        if (!Hooks.ready()) return fov;
        Zoom z = CoolClient.get().modules().get(Zoom.class);
        return z == null ? fov : fov * z.fovMultiplier();
    }
}
