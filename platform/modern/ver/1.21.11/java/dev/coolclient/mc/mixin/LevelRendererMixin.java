package dev.coolclient.mc.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.coolclient.core.CoolClient;
import dev.coolclient.core.modules.visual.BlockOutline;
import dev.coolclient.mc.Hooks;
import dev.coolclient.mc.ImmediateGl;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @Unique
    private static BlockOutline cool$outline() {
        if (!Hooks.ready()) return null;
        BlockOutline b = CoolClient.get().modules().get(BlockOutline.class);
        return b != null && b.isEnabled() ? b : null;
    }

    /** Ordinal 1 is the normal outline (ordinal 0 is the high-contrast backing line). */
    @ModifyArg(method = "renderBlockOutline", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;renderHitOutline(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;DDDLnet/minecraft/client/renderer/state/BlockOutlineRenderState;IF)V",
            ordinal = 1), index = 6)
    private int cool$outlineColor(int color) {
        BlockOutline o = cool$outline();
        return o == null ? color : o.color.color();
    }

    @Inject(method = "renderHitOutline", at = @At("HEAD"))
    private void cool$fill(PoseStack pose, VertexConsumer consumer, double camX, double camY, double camZ,
                             net.minecraft.client.renderer.state.BlockOutlineRenderState state, int color, float tickDelta, CallbackInfo ci) {
        BlockOutline o = cool$outline();
        if (o == null || !o.fill.on() || Minecraft.getInstance().level == null) return;
        net.minecraft.world.phys.shapes.VoxelShape shape = state.shape();
        if (shape.isEmpty()) return;
        net.minecraft.core.BlockPos pos = state.pos();
        net.minecraft.world.phys.AABB b = shape.bounds().move(pos.getX() - camX, pos.getY() - camY, pos.getZ() - camZ).inflate(0.002);
        int c = o.fillColor.color();
        Matrix4f m = pose.last().pose();
        ImmediateGl.begin3d(false, false, false);
        float x1 = (float) b.minX, y1 = (float) b.minY, z1 = (float) b.minZ, x2 = (float) b.maxX, y2 = (float) b.maxY, z2 = (float) b.maxZ;
        float[][] faces = {
                {x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2}, {x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1},
                {x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1}, {x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2},
                {x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1}, {x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2}};
        Vector3f tmp = new Vector3f();
        for (float[] f : faces)
            for (int i = 0; i < 4; i++) {
                m.transformPosition(f[i * 3], f[i * 3 + 1], f[i * 3 + 2], tmp);
                ImmediateGl.vertex3(tmp.x, tmp.y, tmp.z, c);
            }
        ImmediateGl.end();
    }
}
