package dev.coolclient.mc.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.coolclient.core.CoolClient;
import dev.coolclient.core.modules.visual.VisualTweaks;
import dev.coolclient.mc.Hooks;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.HitboxRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hitboxes on 1.21.5+: renderHitbox is state-based now (HitboxRenderState carries the box), so
 * the players-only filter, eye box and look vector (which need the entity) are unavailable here.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
    @Inject(method = "renderHitbox", at = @At("HEAD"), cancellable = true)
    private static void cool$hitbox(PoseStack pose, VertexConsumer lines, HitboxRenderState state, CallbackInfo ci) {
        if (!Hooks.ready()) return;
        VisualTweaks.Hitboxes hb = CoolClient.get().modules().get(VisualTweaks.Hitboxes.class);
        if (hb == null || !hb.isEnabled()) return;
        ci.cancel();
        int c = hb.color.color();
        float cr = ((c >> 16) & 0xFF) / 255f, cg = ((c >> 8) & 0xFF) / 255f, cb = (c & 0xFF) / 255f, ca = ((c >>> 24) & 0xFF) / 255f;
        ShapeRenderer.renderLineBox(pose.last(), lines,
                state.x0(), state.y0(), state.z0(), state.x1(), state.y1(), state.z1(), cr, cg, cb, ca);
    }
}
