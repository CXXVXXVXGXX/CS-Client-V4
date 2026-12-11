package dev.coolclient.mc.mixin;

import dev.coolclient.core.CoolClient;
import dev.coolclient.core.modules.visual.VisualTweaks;
import dev.coolclient.mc.Hooks;
import dev.coolclient.mc.PlatformImpl;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {
    /** CoolClient capes (and matching elytra) through the vanilla skin pipeline. */
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void cool$cape(CallbackInfoReturnable<PlayerSkin> cir) {
        if (!Hooks.ready()) return;
        int tex = CoolClient.get().cosmetics().capeTexture(((Player) (Object) this).getUUID());
        if (tex <= 0) return;
        ResourceLocation rl = PlatformImpl.TEXTURES.location(tex);
        if (rl == null) return;
        PlayerSkin s = cir.getReturnValue();
        cir.setReturnValue(new PlayerSkin(s.texture(), s.textureUrl(), rl, rl, s.model(), s.secure()));
    }

    @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
    private void cool$fov(CallbackInfoReturnable<Float> cir) {
        // 1.21/1.21.1: getFieldOfViewModifier() takes no parameters, so the effect scale vanilla
        // lerps with is unavailable; only the bow term can be undone here (speed FOV stays).
        if (!Hooks.ready()) return;
        VisualTweaks.FovChanger f = CoolClient.get().modules().get(VisualTweaks.FovChanger.class);
        if (f == null || !f.isEnabled() || !f.noBowFov.on()) return;
        Player self = (Player) (Object) this;
        if (!self.isUsingItem() || !self.getUseItem().is(Items.BOW)) return;
        float pull = Math.min(self.getTicksUsingItem() / 20f, 1f);
        float bow = 1f - pull * pull * 0.15f;
        if (bow <= 0f) return;
        float v = cir.getReturnValueF();
        cir.setReturnValue(1f + (v - 1f) / bow);
    }
}
