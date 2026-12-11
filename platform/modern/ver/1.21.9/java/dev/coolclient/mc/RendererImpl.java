package dev.coolclient.mc;

import dev.coolclient.core.api.EffectInfo;
import dev.coolclient.core.api.GuiRenderer;
import dev.coolclient.core.api.ItemRef;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * GuiRenderer for 1.21.6+: GuiGraphics uses a JOML Matrix3x2fStack pose and deferred submits
 * (no flush). Immediate triangles/textured quads go through {@link ImmediateGl}; effect icons are
 * GUI-atlas sprites drawn with the GUI textured pipeline.
 */
public final class RendererImpl implements GuiRenderer {
    private final TexturesImpl textures;
    private GuiGraphics g;
    private boolean drawing;
    private final Vector3f tmp = new Vector3f();

    RendererImpl(TexturesImpl textures) {
        this.textures = textures;
    }

    public RendererImpl frame(GuiGraphics graphics) {
        this.g = graphics;
        return this;
    }

    public GuiGraphics graphics() { return g; }

    @Override public int width() { return g.guiWidth(); }

    @Override public int height() { return g.guiHeight(); }

    @Override public double scaleFactor() { return Minecraft.getInstance().getWindow().getGuiScale(); }

    /** Applies the current 2D GUI pose matrix to a logical point (JOML column-major fields). */
    private void transform(float x, float y, Vector3f out) {
        Matrix3x2fStack s = g.pose();
        out.x = s.m00 * x + s.m10 * y + s.m20;
        out.y = s.m01 * x + s.m11 * y + s.m21;
        out.z = 0f;
    }

    @Override
    public void beginTriangles() {
        drawing = true;
        ImmediateGl.beginTriangles2d();
    }

    @Override
    public void vertex(float x, float y, int argb) {
        transform(x, y, tmp);
        ImmediateGl.vertex2(tmp.x, tmp.y, argb);
    }

    @Override
    public void endTriangles() {
        if (drawing) {
            drawing = false;
            ImmediateGl.end();
        }
    }

    @Override
    public void beginTextured(int texture, boolean linear) {
        drawing = true;
        ImmediateGl.beginQuads2dTextured(textures.glId(texture));
    }

    @Override
    public void vertexUV(float x, float y, float u, float v, int argb) {
        transform(x, y, tmp);
        ImmediateGl.vertex2uv(tmp.x, tmp.y, u, v, argb);
    }

    @Override
    public void endTextured() {
        if (drawing) {
            drawing = false;
            ImmediateGl.end();
        }
    }

    @Override
    public void item(ItemRef item, float x, float y, boolean decorations) {
        if (!(item.handle() instanceof ItemStack)) return;
        ItemStack stack = (ItemStack) item.handle();
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.renderItem(stack, 0, 0);
        if (decorations) g.renderItemDecorations(Minecraft.getInstance().font, stack, 0, 0);
        g.pose().popMatrix();
    }

    @Override
    @SuppressWarnings("unchecked")
    public void effectIcon(EffectInfo effect, float x, float y, float size) {
        if (!(effect.handle instanceof Holder)) return;
        Holder<MobEffect> holder = (Holder<MobEffect>) effect.handle;
        ResourceLocation base = holder.unwrapKey().map(k -> k.location()).orElse(null);
        if (base == null) return;
        ResourceLocation sprite = ResourceLocation.fromNamespaceAndPath(base.getNamespace(), "hud/effect/" + base.getPath());
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(size / 18f, size / 18f);
        g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, 0, 0, 18, 18);
        g.pose().popMatrix();
    }

    @Override
    public void vanillaText(String text, float x, float y, int argb, boolean shadow) {
        if (((argb >>> 24) & 0xFF) < 5) return;
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
        if (ix != x || iy != y) {
            g.pose().pushMatrix();
            g.pose().translate(x - ix, y - iy);
            g.drawString(Minecraft.getInstance().font, text, ix, iy, argb, shadow);
            g.pose().popMatrix();
        } else {
            g.drawString(Minecraft.getInstance().font, text, ix, iy, argb, shadow);
        }
    }

    @Override
    public int vanillaTextWidth(String text) {
        return Minecraft.getInstance().font.width(text);
    }

    @Override
    public int vanillaFontHeight() { return 9; }

    @Override
    public void playerPreview(float x, float y, float size, float yaw, float pitch) {
        LivingEntity e = Minecraft.getInstance().player;
        if (e == null) return;
        float bodyRot = e.yBodyRot, bodyRotO = e.yBodyRotO, yRot = e.getYRot(), yRotO = e.yRotO;
        float xRot = e.getXRot(), xRotO = e.xRotO, headRot = e.yHeadRot, headRotO = e.yHeadRotO;
        e.yBodyRot = e.yBodyRotO = 180f + yaw;
        e.setYRot(180f + yaw);
        e.yRotO = 180f + yaw;
        e.setXRot(pitch);
        e.xRotO = pitch;
        e.yHeadRot = e.yHeadRotO = 180f + yaw;
        try {
            float s = size / e.getScale();
            Vector3f offset = new Vector3f(0f, e.getBbHeight() / 2f, 0f);
            InventoryScreen.renderEntityInInventory(g, (int) x, (int) (y - e.getBbHeight() * s / 2f),
                    (int) size, (int) size, s, offset, new Quaternionf().rotateZ((float) Math.PI), null, e);
        } finally {
            e.yBodyRot = bodyRot;
            e.yBodyRotO = bodyRotO;
            e.setYRot(yRot);
            e.yRotO = yRotO;
            e.setXRot(xRot);
            e.xRotO = xRotO;
            e.yHeadRot = headRot;
            e.yHeadRotO = headRotO;
        }
    }

    @Override
    public void drawModel(float x, float y, float scale, float yaw, float pitch,
                          java.util.function.Consumer<dev.coolclient.core.api.ModelRenderer> draw) {
        com.mojang.blaze3d.vertex.PoseStack ps = new com.mojang.blaze3d.vertex.PoseStack();
        ps.translate(x, y, 150f);
        ps.scale(scale, scale, -scale);
        ps.mulPose(new Quaternionf().rotateX((float) Math.toRadians(pitch)));
        ps.mulPose(new Quaternionf().rotateY((float) Math.toRadians(yaw)));
        net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        ModelRendererImpl mr = new ModelRendererImpl();
        mr.setup(ps, buffers, 0xF000F0);
        try {
            draw.accept(mr);
        } finally {
            buffers.endBatch();
        }
    }

    @Override public void push() { g.pose().pushMatrix(); }

    @Override public void pop() { g.pose().popMatrix(); }

    @Override public void translate(float x, float y) { g.pose().translate(x, y); }

    @Override public void scale(float sx, float sy) { g.pose().scale(sx, sy); }

    @Override
    public void scissor(float x, float y, float w, float h) {
        g.enableScissor((int) Math.floor(x), (int) Math.floor(y), (int) Math.ceil(w), (int) Math.ceil(h));
    }

    @Override
    public void clearScissor() {
        g.disableScissor();
    }

    @Override
    public dev.coolclient.core.api.Gpu gpu() { return GpuImpl.INSTANCE.gui(g); }
}
