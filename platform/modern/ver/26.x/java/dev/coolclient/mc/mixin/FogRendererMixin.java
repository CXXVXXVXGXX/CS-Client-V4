package dev.coolclient.mc.mixin;

import dev.coolclient.core.render.gpu.SkyRenderer;
import dev.coolclient.mc.Hooks;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Skybox "Match Fog" on 26.x: computeFogColor writes into a dest vector instead of returning one. */
@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
    @Inject(method = "computeFogColor", at = @At("RETURN"))
    private static void cool$skyFog(Camera camera, float partialTick, ClientLevel level, int renderDistance,
                                    float darken, Vector4f dest, CallbackInfo ci) {
        if (!Hooks.ready() || camera.getFluidInCamera() != FogType.NONE) return;
        if (camera.getEntity() instanceof LivingEntity e
                && (e.hasEffect(MobEffects.BLINDNESS) || e.hasEffect(MobEffects.DARKNESS))) return;
        int c = SkyRenderer.fogColor();
        if (c == 0) return;
        dest.set(((c >> 16) & 0xFF) / 255f, ((c >> 8) & 0xFF) / 255f, (c & 0xFF) / 255f, dest.w);
    }
}
