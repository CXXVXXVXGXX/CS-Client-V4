package dev.coolclient.mc.mixin;

import dev.coolclient.core.CoolClient;
import dev.coolclient.core.modules.cpvp.TotemPopCounter;
import dev.coolclient.core.modules.utility.UtilityModules;
import dev.coolclient.mc.CoolPlayerState;
import dev.coolclient.mc.CosmeticsLayer;
import dev.coolclient.mc.Hooks;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class PlayerRendererMixin extends LivingEntityRenderer<net.minecraft.world.entity.Avatar, AvatarRenderState, PlayerModel> {
    private PlayerRendererMixin(EntityRendererProvider.Context ctx, PlayerModel model, float shadow) {
        super(ctx, model, shadow);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void cool$addCosmetics(EntityRendererProvider.Context ctx, boolean slim, CallbackInfo ci) {
        this.addLayer(new CosmeticsLayer((AvatarRenderer) (Object) this));
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("TAIL"))
    private void cool$extract(net.minecraft.world.entity.Avatar player, AvatarRenderState state, float tickDelta, CallbackInfo ci) {
        AbstractClientPlayer clientPlayer = (AbstractClientPlayer) player;
        CoolPlayerState duck = (CoolPlayerState) state;
        duck.cool$setUuid(player.getUUID());
        duck.cool$setFlying(clientPlayer.getAbilities().flying);
        if (state.nameTag == null || !Hooks.ready()) return;
        float lift = CoolClient.get().cosmetics().nametagLift(player.getUUID());
        if (lift > 0 && state.nameTagAttachment != null) state.nameTagAttachment = state.nameTagAttachment.add(0, lift, 0);
        Component tag = state.nameTag;
        // Nick Hider: name tags are components, which the plain-string hook in FontMixin never sees.
        UtilityModules.NickHider nick = CoolClient.get().modules().get(UtilityModules.NickHider.class);
        if (nick != null && nick.isEnabled()) {
            String own = Minecraft.getInstance().getUser().getName();
            String plain = tag.getString();
            if (plain.contains(own)) tag = Component.literal(nick.apply(plain, own)).withStyle(tag.getStyle());
        }
        if (CoolClient.get().client().showBadges.on() && CoolClient.get().cosmetics().isClientUser(player.getUUID())) {
            // The owner gets a purple crown, Media (creators) a red play badge, supporters a gold star,
            // everyone else the aqua one.
            if (CoolClient.get().cosmetics().isOwner(player.getUUID())) {
                tag = Component.literal("♚ ").withStyle(ChatFormatting.LIGHT_PURPLE).append(tag);
            } else if (CoolClient.get().cosmetics().isMedia(player.getUUID())) {
                tag = Component.literal("▶ ").withStyle(ChatFormatting.RED).append(tag);
            } else {
                boolean supporter = CoolClient.get().cosmetics().isSupporter(player.getUUID());
                tag = Component.literal("✦ ").withStyle(supporter ? ChatFormatting.GOLD : ChatFormatting.AQUA).append(tag);
            }
        }
        TotemPopCounter pops = CoolClient.get().modules().get(TotemPopCounter.class);
        if (pops != null && pops.showOnNametags()) {
            int n = pops.pops(clientPlayer.getGameProfile().getName());
            if (n > 0) tag = tag.copy().append(Component.literal(" -" + n).withStyle(ChatFormatting.RED));
        }
        state.nameTag = tag;
    }
}
