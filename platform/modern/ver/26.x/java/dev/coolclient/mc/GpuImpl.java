package dev.coolclient.mc;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.coolclient.core.api.Gpu;
import dev.coolclient.core.util.Log;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.FloatBuffer;

/**
 * Core's shader access on 1.21.4 (OpenGL 3.2 core). Raw GL calls go through GlStateManager where
 * it caches state (textures, blend, depth), and our own VAO is unbound afterwards, so
 * bound, so vanilla rendering rebinds its own buffers afterwards.
 */
public final class GpuImpl implements Gpu {
    public static final GpuImpl INSTANCE = new GpuImpl();

    private final FloatBuffer buf = BufferUtils.createFloatBuffer(256);
    private final Matrix4f matrix = new Matrix4f();
    private final float[] matrixArray = new float[16];
    private int vao, vbo;
    private int backdrop, backdropW, backdropH;
    /** The GUI being drawn, flushed before each shader draw; null for world drawing (sky). */
    private GuiGraphicsExtractor gui;
    private boolean depthWasOn;

    private GpuImpl() {}

    GpuImpl gui(GuiGraphicsExtractor g) {
        this.gui = g;
        return this;
    }

    public GpuImpl world() {
        this.gui = null;
        return this;
    }

    @Override public int glslVersion() { return 150; }

    @Override
    public int createProgram(String name, String vertex, String fragment) {
        int vs = compile(name, GL20.GL_VERTEX_SHADER, vertex), fs = compile(name, GL20.GL_FRAGMENT_SHADER, fragment);
        if (vs == 0 || fs == 0) return 0;
        int p = GL20.glCreateProgram();
        GL20.glAttachShader(p, vs);
        GL20.glAttachShader(p, fs);
        GL20.glBindAttribLocation(p, 0, "aPos");
        GL20.glLinkProgram(p);
        GL20.glDeleteShader(vs);
        GL20.glDeleteShader(fs);
        if (GL20.glGetProgrami(p, GL20.GL_LINK_STATUS) == 0) {
            Log.error("Shader " + name + " failed to link: " + GL20.glGetProgramInfoLog(p), null);
            GL20.glDeleteProgram(p);
            return 0;
        }
        return p;
    }

    private static int compile(String name, int type, String src) {
        int s = GL20.glCreateShader(type);
        GL20.glShaderSource(s, src);
        GL20.glCompileShader(s);
        if (GL20.glGetShaderi(s, GL20.GL_COMPILE_STATUS) == 0) {
            Log.error("Shader " + name + " failed to compile: " + GL20.glGetShaderInfoLog(s), null);
            GL20.glDeleteShader(s);
            return 0;
        }
        return s;
    }

    @Override public int uniformLocation(int program, String name) { return GL20.glGetUniformLocation(program, name); }

    @Override
    public void begin(int program) {
        if (vao == 0) {
            vao = GL30.glGenVertexArrays();
            vbo = GL15.glGenBuffers();
            GL30.glBindVertexArray(vao);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, 256L * 4, GL15.GL_STREAM_DRAW);
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, 8, 0L);
        }
        GL11.glEnable(GL11.GL_BLEND);
        GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_CULL_FACE);
        depthWasOn = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL20.glUseProgram(program);
        GL30.glBindVertexArray(vao);
    }

    @Override
    public void end() {
        GL20.glUseProgram(0);
        GL30.glBindVertexArray(0);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glDepthMask(true);
        if (depthWasOn || gui != null) GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_BLEND);
    }

    @Override public void uniform(int location, float x) { GL20.glUniform1f(location, x); }

    @Override public void uniform(int location, float x, float y) { GL20.glUniform2f(location, x, y); }

    @Override public void uniform(int location, float x, float y, float z, float w) { GL20.glUniform4f(location, x, y, z, w); }

    @Override public void uniformInt(int location, int value) { GL20.glUniform1i(location, value); }

    @Override public void uniformMatrix(int location, float[] m) { GL20.glUniformMatrix4fv(location, false, m); }

    @Override
    public float[] guiMatrix() {
        Window w = Minecraft.getInstance().getWindow();
        matrix.set(new Matrix4f().ortho(0f, w.getGuiScaledWidth(), w.getGuiScaledHeight(), 0f, -1000f, 1000f));
        if (gui != null) {
            org.joml.Matrix3x2fStack s = gui.pose();
            Matrix4f p = new Matrix4f(s.m00, s.m01, 0f, 0f,
                    s.m10, s.m11, 0f, 0f,
                    0f, 0f, 1f, 0f,
                    s.m20, s.m21, 0f, 1f);
            matrix.mul(p);
        }
        return matrix.get(matrixArray);
    }

    @Override
    public void draw(float[] xy, int vertexCount) {
        buf.clear();
        buf.put(xy, 0, vertexCount * 2).flip();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferSubData(GL15.GL_ARRAY_BUFFER, 0L, buf);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, vertexCount);
    }

    @Override
    public void bindTexture(int unit, int glTexture) {
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, glTexture);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
    }

    @Override public int glTexture(int handle) { return PlatformImpl.TEXTURES.glId(handle); }

    private final java.util.Map<Integer, int[]> frames = new java.util.HashMap<Integer, int[]>();

    @Override
    public int copyFrame(int slot) {
        Window w = Minecraft.getInstance().getWindow();
        int fw = w.getWidth(), fh = w.getHeight();
        int[] f = frames.get(slot); // {texture, width, height}
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        if (f == null || f[1] != fw || f[2] != fh) {
            if (f == null) {
                f = new int[] {GL11.glGenTextures(), 0, 0};
                frames.put(slot, f);
            }
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, f[0]);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, fw, fh, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (java.nio.IntBuffer) null);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL15.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL15.GL_CLAMP_TO_EDGE);
            f[1] = fw;
            f[2] = fh;
        } else {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, f[0]);
        }
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, fw, fh);
        return f[0];
    }

    @Override
    public int keptFrame(int slot) {
        int[] f = frames.get(slot);
        Window w = Minecraft.getInstance().getWindow();
        // A resize leaves the old copy at the wrong size; treat it as missing.
        return f == null || f[1] != w.getWidth() || f[2] != w.getHeight() ? 0 : f[0];
    }

    @Override
    public int captureBackdrop() {
        Window w = Minecraft.getInstance().getWindow();
        int fw = w.getWidth(), fh = w.getHeight();
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        if (backdrop == 0 || backdropW != fw || backdropH != fh) {
            if (backdrop == 0) backdrop = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, backdrop);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, fw, fh, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (java.nio.IntBuffer) null);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL15.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL15.GL_CLAMP_TO_EDGE);
            backdropW = fw;
            backdropH = fh;
        } else {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, backdrop);
        }
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, fw, fh);
        GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
        return backdrop;
    }

    @Override public int framebufferWidth() { return Minecraft.getInstance().getWindow().getWidth(); }

    @Override public int framebufferHeight() { return Minecraft.getInstance().getWindow().getHeight(); }
}
