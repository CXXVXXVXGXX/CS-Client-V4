package dev.coolclient.mc.mixin;

import dev.coolclient.core.CoolClient;
import dev.coolclient.core.modules.cpvp.CrystalPvpTweaks;
import dev.coolclient.mc.Hooks;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/**
 * Crystal Tweaks on 1.21: only the visual scale is applied. Spin/bounce need the render-state
 * API (1.21.2+) because the crystal age is computed inside the old render method.
 */
@Mixin(EndCrystalRenderer.class)
public abstract class EndCrystalRendererMixin {
    @Unique
    private static CrystalPvpTweaks.CrystalTweaks cool$tweaks() {
        if (!Hooks.ready()) return null;
        CrystalPvpTweaks.CrystalTweaks t = CoolClient.get().modules().get(CrystalPvpTweaks.CrystalTweaks.class);
        return t != null && t.isEnabled() ? t : null;
    }

    @ModifyArgs(method = "render(Lnet/minecraft/world/entity/boss/enderdragon/EndCrystal;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V", ordinal = 0))
    private void cool$scale(Args args) {
        CrystalPvpTweaks.CrystalTweaks t = cool$tweaks();
        if (t == null) return;
        float s = t.scale.f();
        args.set(0, (Float) args.get(0) * s);
        args.set(1, (Float) args.get(1) * s);
        args.set(2, (Float) args.get(2) * s);
    }
}
