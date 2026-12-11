package dev.coolclient.mc.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.coolclient.core.render.gpu.SkyRenderer;
import dev.coolclient.mc.GpuImpl;
import dev.coolclient.mc.Hooks;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Skybox: the sky disc is the first overworld sky draw; replacing it also hides sun, moon and stars. */
@Mixin(net.minecraft.client.renderer.SkyRenderer.class)
public abstract class SkyRendererMixin {
    @Unique private static final float[] cool$projection = new float[16];
    @Unique private static final float[] cool$modelView = new float[16];

    @Inject(method = "renderSkyDisc", at = @At("HEAD"), cancellable = true)
    private void cool$sky(float r, float g, float b, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (!Hooks.ready() || mc.level == null) return;
        GameRenderer gr = mc.gameRenderer;
        Camera cam = gr.getMainCamera();
        if (cam != null) {
            gr.getProjectionMatrix(mc.options.fov().get().floatValue()).get(cool$projection);
            new Matrix4f().rotation(cam.rotation().conjugate(new Quaternionf())).get(cool$modelView);
        } else {
            new Matrix4f().identity().get(cool$modelView);
            new Matrix4f().identity().get(cool$projection);
        }
        if (SkyRenderer.render(GpuImpl.INSTANCE.world(), cool$projection, cool$modelView, mc.level.getDayTime())) ci.cancel();
    }

    @Inject(method = "renderSunMoonAndStars", at = @At("HEAD"), cancellable = true)
    private void cool$sunMoon(PoseStack pose, MultiBufferSource.BufferSource buffers, float timeOfDay, int moonPhase,
                              float rain, float stars, CallbackInfo ci) {
        if (Hooks.ready() && SkyRenderer.replacing()) ci.cancel();
    }

    @Inject(method = "renderSunriseAndSunset", at = @At("HEAD"), cancellable = true)
    private void cool$sunrise(PoseStack pose, MultiBufferSource.BufferSource buffers, float angle, int color, CallbackInfo ci) {
        if (Hooks.ready() && SkyRenderer.replacing()) ci.cancel();
    }

    @Inject(method = "renderDarkDisc", at = @At("HEAD"), cancellable = true)
    private void cool$darkDisc(CallbackInfo ci) {
        if (Hooks.ready() && SkyRenderer.replacing()) ci.cancel();
    }
}
