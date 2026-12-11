package dev.coolclient.mc.mixin;

import dev.coolclient.core.CoolClient;
import dev.coolclient.core.modules.utility.UtilityModules;
import dev.coolclient.mc.Hooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {
    @Inject(method = "extractPingIcon", at = @At("HEAD"), cancellable = true, require = 0)
    private void cool$numericPing(GuiGraphicsExtractor g, int width, int x, int y, PlayerInfo info, CallbackInfo ci) {
        if (!Hooks.ready()) return;
        UtilityModules.TabListTweaks t = CoolClient.get().modules().get(UtilityModules.TabListTweaks.class);
        if (t == null || !t.isEnabled() || !t.numericPing.on()) return;
        int ping = info.getLatency();
        String s = String.valueOf(ping);
        Minecraft mc = Minecraft.getInstance();
        int color = t.colorPing.on() ? UtilityModules.TabListTweaks.pingColor(ping) : 0xFFFFFFFF;
        g.pose().pushMatrix();
        g.pose().translate(x + width - mc.font.width(s) * 0.75f - 1, y + 1.5f);
        g.pose().scale(0.75f, 0.75f);
        g.text(mc.font, s, 0, 0, color, true);
        g.pose().popMatrix();
        ci.cancel();
    }
}
