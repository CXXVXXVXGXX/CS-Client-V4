package dev.coolclient.mc.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import dev.coolclient.core.CoolClient;
import dev.coolclient.core.modules.visual.VisualTweaks;
import dev.coolclient.mc.Hooks;
import dev.coolclient.mc.World3DImpl;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow @Final private Camera mainCamera;

    @Inject(method = "render", at = @At("HEAD"), require = 0)
    private void cool$frame(CallbackInfo ci) {
        if (Hooks.ready()) CoolClient.get().onFrame();
    }

    @ModifyConstant(method = "bobHurt", constant = @Constant(doubleValue = 14.0), require = 0)
    private double cool$hurtCam(double strength) {
        if (!Hooks.ready()) return strength;
        VisualTweaks.HurtCam h = CoolClient.get().modules().get(VisualTweaks.HurtCam.class);
        return h == null ? strength : strength * h.factor();
    }

    // Handler params are Object on purpose: renderItemInHand's parameter types differ between
    // 26.2 and 26.3, and mixin accepts supertypes for handler arguments.
    @Inject(method = "renderItemInHand", at = @At("HEAD"))
    private void cool$handStart(CameraRenderState cameraState, PlayerRenderState playerState, GpuTextureView depthTextureView, CallbackInfo ci) {
        Hooks.renderingHand = true;
    }

    @Inject(method = "renderItemInHand", at = @At("RETURN"))
    private void cool$handEnd(CameraRenderState cameraState, PlayerRenderState playerState, GpuTextureView depthTextureView, CallbackInfo ci) {
        Hooks.renderingHand = false;
    }

    @Inject(method = "bobView", at = @At("HEAD"), cancellable = true)
    private void cool$bob(CameraRenderState cameraState, PoseStack pose, CallbackInfo ci) {
        if (!Hooks.ready()) return;
        VisualTweaks.Bobbing b = CoolClient.get().modules().get(VisualTweaks.Bobbing.class);
        if (b == null || !b.isEnabled()) return;
        if (b.mode.is("Hand Only") && !Hooks.renderingHand) ci.cancel();
        else if (b.mode.is("Camera Only") && Hooks.renderingHand) ci.cancel();
    }

    @Inject(method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/GameRenderer;renderItemInHand"))
    private void cool$waypoints(CallbackInfo ci) {
        if (!Hooks.ready()) return;
        World3DImpl.waypoints(mainCamera);
        dev.coolclient.mc.WorldDrawImpl.post(mainCamera,
                Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
    }

    // The totem-pop overlay hook (renderItemActivationAnimation) has no equivalent target on
    // 26.x yet (activation rendering moved into extraction), so it is dropped here.
}
