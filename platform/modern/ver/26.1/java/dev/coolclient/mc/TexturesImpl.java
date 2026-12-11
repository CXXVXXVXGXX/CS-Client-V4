package dev.coolclient.mc;

import com.mojang.blaze3d.platform.NativeImage;
import dev.coolclient.core.api.Textures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import java.util.HashMap;
import java.util.Map;

/**
 * Dynamic textures for 26.x: registered with the TextureManager for vanilla paths (capes), plus a
 * parallel raw GL texture for Cool Client's own immediate-mode drawing (26.x GPU textures have no
 * GL id to hand out). Pixel byte order comes from NativeImage and may swap R/B on some backends.
 */
public final class TexturesImpl implements Textures {
    private static final class Tex {
        DynamicTexture texture;
        Identifier id;
        int width, height;
        int glTex;
    }

    private final Map<Integer, Tex> textures = new HashMap<Integer, Tex>();
    private int next = 1;
    private int white = -1;

    @Override
    public int white() {
        if (white < 0) white = create("white", 1, 1, new int[]{0xFFFFFFFF}, false);
        return white;
    }

    private static void fill(NativeImage img, int w, int h, int[] argb) {
        int n = Math.min(argb.length, w * h);
        for (int i = 0; i < n; i++) img.setPixel(i % w, i / w, argb[i]);
    }

    private static java.nio.IntBuffer pixelBuffer(NativeImage img) {
        int[] px = img.getPixels();
        java.nio.IntBuffer buf = org.lwjgl.system.MemoryUtil.memAllocInt(px.length);
        buf.put(px).flip();
        return buf;
    }

    private static void uploadGl(Tex tex, NativeImage img, boolean linear) {
        if (tex.glTex == 0) {
            tex.glTex = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex.glTex);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, linear ? GL11.GL_LINEAR : GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, linear ? GL11.GL_LINEAR : GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            java.nio.IntBuffer buf = pixelBuffer(img);
            try {
                GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, tex.width, tex.height, 0,
                        GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buf);
            } finally {
                org.lwjgl.system.MemoryUtil.memFree(buf);
            }
        } else {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex.glTex);
            java.nio.IntBuffer buf = pixelBuffer(img);
            try {
                GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, tex.width, tex.height,
                        GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buf);
            } finally {
                org.lwjgl.system.MemoryUtil.memFree(buf);
            }
        }
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
    }

    @Override
    public int create(String name, int width, int height, int[] argb, boolean linear) {
        NativeImage img = new NativeImage(width, height, false);
        fill(img, width, height, argb);
        DynamicTexture t = new DynamicTexture(() -> "coolclient:dynamic/" + name, img);
        t.upload();
        int handle = next++;
        Tex tex = new Tex();
        tex.texture = t;
        tex.width = width;
        tex.height = height;
        tex.id = Identifier.fromNamespaceAndPath("coolclient", "dynamic/" + handle);
        uploadGl(tex, img, linear);
        Minecraft.getInstance().getTextureManager().register(tex.id, t);
        textures.put(handle, tex);
        return handle;
    }

    @Override
    public void update(int handle, int[] argb) {
        Tex t = textures.get(handle);
        if (t == null || t.texture.getPixels() == null) return;
        fill(t.texture.getPixels(), t.width, t.height, argb);
        t.texture.upload();
        uploadGl(t, t.texture.getPixels(), false);
    }

    @Override
    public void delete(int handle) {
        Tex t = textures.remove(handle);
        if (t != null) {
            Minecraft.getInstance().getTextureManager().release(t.id);
            if (t.glTex != 0) GL11.glDeleteTextures(t.glTex);
        }
    }

    public int glId(int handle) {
        Tex t = textures.get(handle);
        return t == null ? 0 : t.glTex;
    }

    public Identifier location(int handle) {
        Tex t = textures.get(handle);
        return t == null ? null : t.id;
    }
}
