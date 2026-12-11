package dev.coolclient.mc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.coolclient.core.api.ModelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Cosmetic mesh rendering for 26.x: vertices are buffered between begin/end and submitted as one
 * custom-geometry node (MultiBufferSource no longer exists).
 */
final class ModelRendererImpl implements ModelRenderer {
    private PoseStack pose;
    private SubmitNodeCollector collector;
    private int light;
    private RenderType renderType;
    private boolean emissive;
    private final List<float[]> verts = new ArrayList<float[]>();
    private final List<Integer> colors = new ArrayList<Integer>();

    void setup(PoseStack pose, SubmitNodeCollector collector, int light) {
        this.pose = pose;
        this.collector = collector;
        this.light = light;
        verts.clear();
        colors.clear();
    }

    @Override public void push() { pose.pushPose(); }

    @Override public void pop() { pose.popPose(); }

    @Override public void translate(float x, float y, float z) { pose.translate(x, y, z); }

    @Override
    public void rotate(float degrees, float x, float y, float z) {
        pose.mulPose(new org.joml.Matrix4f().rotation(new org.joml.Quaternionf().rotationAxis((float) Math.toRadians(degrees), x, y, z)));
    }

    @Override public void scale(float x, float y, float z) { pose.scale(x, y, z); }

    @Override
    public void begin(int texture, boolean emissive) {
        this.emissive = emissive;
        Identifier rl = PlatformImpl.TEXTURES.location(texture);
        renderType = emissive ? RenderTypes.entityTranslucentEmissive(rl) : RenderTypes.entityTranslucent(rl);
        verts.clear();
        colors.clear();
    }

    @Override
    public void vertex(float x, float y, float z, float u, float v, int argb, float nx, float ny, float nz) {
        verts.add(new float[] {x, y, z, u, v, nx, ny, nz});
        colors.add(argb);
    }

    @Override
    public void end() {
        if (renderType == null || verts.isEmpty()) {
            verts.clear();
            colors.clear();
            return;
        }
        final List<float[]> vs = new ArrayList<float[]>(verts);
        final List<Integer> cs = new ArrayList<Integer>(colors);
        final int light = this.light;
        final boolean emissive = this.emissive;
        collector.order(0).submitCustomGeometry(pose, renderType, (poseEntry, consumer) -> {
            for (int i = 0; i < vs.size(); i++) {
                float[] a = vs.get(i);
                consumer.addVertex(poseEntry, a[0], a[1], a[2])
                        .setColor(cs.get(i))
                        .setUv(a[3], a[4])
                        .setUv1(0, 10)
                        .setUv2(emissive ? 240 : (light & 0xFFFF), emissive ? 240 : ((light >> 16) & 0xFFFF))
                        .setNormal(poseEntry, a[5], a[6], a[7]);
            }
        });
        verts.clear();
        colors.clear();
        renderType = null;
    }
}
