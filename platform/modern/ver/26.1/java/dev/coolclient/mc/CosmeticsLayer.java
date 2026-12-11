package dev.coolclient.mc;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.coolclient.core.CoolClient;
import dev.coolclient.core.cosmetic.CosmeticContext;
import dev.coolclient.core.cosmetic.Loadout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

import java.util.UUID;

/** Renders mesh cosmetics (wings, hats, halos, auras) on players (26.x submit-based layers). */
public final class CosmeticsLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private final ModelRendererImpl mr = new ModelRendererImpl();
    private final CosmeticContext ctx = new CosmeticContext();

    public CosmeticsLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
        if (state.isInvisible || CoolClient.get() == null) return;
        CoolPlayerState duck = (CoolPlayerState) state;
        UUID id = duck.cool$uuid();
        if (id == null) return;
        Loadout l = CoolClient.get().cosmetics().loadoutOf(id);
        if (l == null || l.isEmpty()) return;
        ctx.uuid = id;
        ctx.self = Minecraft.getInstance().player != null && id.equals(Minecraft.getInstance().player.getUUID());
        ctx.age = state.ageInTicks;
        ctx.limbSwing = state.walkAnimationPos;
        ctx.limbSwingAmount = state.walkAnimationSpeed;
        ctx.sneaking = state.isCrouching;
        ctx.flying = state.isFallFlying || duck.cool$flying();
        ctx.wearingHelmet = CosmeticEquipment.wearingHelmet(state, id);
        ctx.wearingChestplate = CosmeticEquipment.wearingChestplate(state, id);
        ctx.white = PlatformImpl.TEXTURES.white();

        PlayerModel model = getParentModel();
        mr.setup(pose, collector, light);
        pose.pushPose();
        model.body.translateAndRotate(pose);
        CoolClient.get().cosmetics().renderBody(id, mr, ctx);
        pose.popPose();

        pose.pushPose();
        model.head.translateAndRotate(pose);
        CoolClient.get().cosmetics().renderHead(id, mr, ctx);
        pose.popPose();
    }
}
