package dev.coolclient.mc;

import com.mojang.blaze3d.platform.Window;
import dev.coolclient.core.util.Log;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;

/**
 * Immediate-mode drawing for 1.21.5+, where Tesselator/BufferUploader and the RenderSystem state
 * setters are gone. Geometry is collected on the CPU (callers still apply their pose/view matrix)
 * and drawn with our own GLSL 150 programs, the same way {@link GpuImpl} draws shader effects.
 */
public final class ImmediateGl {
    private ImmediateGl() {}

    private static final int MODE_TRIANGLES = 0, MODE_QUADS = 1, MODE_LINES = 2;

    private static int progColor2d, progTex2d, progColor3d;
    private static int vao2d, vbo2d, vaoTex, vboTex, vao3d, vbo3d;
    private static int capacity; // floats per buffer

    private static float[] data = new float[8192];
    private static int count; // floats used
    private static int stride;
    private static int mode;
    private static boolean active;
    private static int pending; // vertices buffered for quad expansion
    private static final float[] quad = new float[4 * 8];
    private static final float[] mvp = new float[16];

    private static int program(String name, String vs, String fs, String[] attribs) {
        int v = GL20.glCreateShader(GL20.GL_VERTEX_SHADER);
        GL20.glShaderSource(v, vs);
        GL20.glCompileShader(v);
        int f = GL20.glCreateShader(GL20.GL_FRAGMENT_SHADER);
        GL20.glShaderSource(f, fs);
        GL20.glCompileShader(f);
        int p = GL20.glCreateProgram();
        for (int i = 0; i < attribs.length; i++) GL20.glBindAttribLocation(p, i, attribs[i]);
        GL20.glAttachShader(p, v);
        GL20.glAttachShader(p, f);
        GL20.glLinkProgram(p);
        GL20.glDeleteShader(v);
        GL20.glDeleteShader(f);
        if (GL20.glGetProgrami(p, GL20.GL_LINK_STATUS) == 0) {
            Log.error("ImmediateGl program " + name + " failed to link: " + GL20.glGetProgramInfoLog(p), null);
            GL20.glDeleteProgram(p);
            return 0;
        }
        return p;
    }

    private static final String VS_COLOR2D =
            "#version 150\nin vec2 aPos;\nin vec4 aColor;\nuniform mat4 uMVP;\nout vec4 vColor;\n"
            + "void main() { vColor = aColor; gl_Position = uMVP * vec4(aPos, 0.0, 1.0); }\n";
    private static final String FS_COLOR =
            "#version 150\nin vec4 vColor;\nout vec4 outColor;\nvoid main() { outColor = vColor; }\n";
    private static final String VS_TEX2D =
            "#version 150\nin vec2 aPos;\nin vec2 aUV;\nin vec4 aColor;\nuniform mat4 uMVP;\nout vec2 vUV;\nout vec4 vColor;\n"
            + "void main() { vUV = aUV; vColor = aColor; gl_Position = uMVP * vec4(aPos, 0.0, 1.0); }\n";
    private static final String FS_TEX =
            "#version 150\nin vec2 vUV;\nin vec4 vColor;\nuniform sampler2D uTex;\nout vec4 outColor;\n"
            + "void main() { outColor = vColor * texture(uTex, vUV); }\n";
    private static final String VS_COLOR3D =
            "#version 150\nin vec3 aPos;\nin vec4 aColor;\nuniform mat4 uMVP;\nout vec4 vColor;\n"
            + "void main() { vColor = aColor; gl_Position = uMVP * vec4(aPos, 1.0); }\n";

    private static void ensurePrograms() {
        if (progColor2d != 0) return;
        progColor2d = program("posColor", VS_COLOR2D, FS_COLOR, new String[] {"aPos", "aColor"});
        progTex2d = program("posTexColor", VS_TEX2D, FS_TEX, new String[] {"aPos", "aUV", "aColor"});
        progColor3d = program("posColor3d", VS_COLOR3D, FS_COLOR, new String[] {"aPos", "aColor"});
        capacity = data.length;
        vao2d = GL30.glGenVertexArrays();
        vbo2d = GL15.glGenBuffers();
        vaoTex = GL30.glGenVertexArrays();
        vboTex = GL15.glGenBuffers();
        vao3d = GL30.glGenVertexArrays();
        vbo3d = GL15.glGenBuffers();
        alloc(vbo2d);
        alloc(vboTex);
        alloc(vbo3d);
    }

    private static void alloc(int vbo) {
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, (long) capacity * 4, GL15.GL_STREAM_DRAW);
    }

    private static void grow(int need) {
        if (need <= data.length) return;
        int n = data.length;
        while (n < need) n *= 2;
        float[] bigger = new float[n];
        System.arraycopy(data, 0, bigger, 0, count);
        data = bigger;
        capacity = n;
        alloc(vbo2d);
        alloc(vboTex);
        alloc(vbo3d);
    }

    private static void unpack(int argb, float[] dst, int off) {
        dst[off] = ((argb >>> 16) & 0xFF) / 255f;
        dst[off + 1] = ((argb >>> 8) & 0xFF) / 255f;
        dst[off + 2] = (argb & 0xFF) / 255f;
        dst[off + 3] = ((argb >>> 24) & 0xFF) / 255f;
    }

    private static void appendRow(float[] row) {
        grow(count + stride);
        System.arraycopy(row, 0, data, count, stride);
        count += stride;
    }

    private static void emit(float[] row) {
        if (mode == MODE_QUADS) {
            System.arraycopy(row, 0, quad, pending * stride, stride);
            pending++;
            if (pending == 4) {
                int[] order = {0, 1, 2, 0, 2, 3};
                for (int idx : order) {
                    grow(count + stride);
                    System.arraycopy(quad, idx * stride, data, count, stride);
                    count += stride;
                }
                pending = 0;
            }
        } else {
            appendRow(row);
        }
    }

    private static void beginCommon(int prog, int stride_, int mode_) {
        ensurePrograms();
        if (active) end();
        active = true;
        count = 0;
        pending = 0;
        stride = stride_;
        mode = mode_;
        GL11.glEnable(GL11.GL_BLEND);
        GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_CULL_FACE);
    }

    /** 2D triangles, yet-to-be-transformed XY are already in GUI space (pose baked by caller). */
    public static void beginTriangles2d() {
        beginCommon(progColor2d, 6, MODE_TRIANGLES);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
    }

    /** 2D textured quads (4 vertices each). */
    public static void beginQuads2dTextured(int glTexture) {
        beginCommon(progTex2d, 8, MODE_QUADS);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, glTexture);
    }

    /** 3D colour geometry; coords already have the view rotation applied (camera-relative). */
    public static void begin3d(boolean lines, boolean throughWalls, boolean additive) {
        beginCommon(progColor3d, 7, lines ? MODE_LINES : MODE_QUADS);
        if (additive) {
            GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        }
        GL11.glDepthMask(false);
        if (throughWalls) GL11.glDisable(GL11.GL_DEPTH_TEST);
        else GL11.glEnable(GL11.GL_DEPTH_TEST);
        if (lines) GL11.glLineWidth(2f);
    }

    public static void vertex2(float x, float y, int argb) {
        float[] row = scratch(stride);
        row[0] = x;
        row[1] = y;
        unpack(argb, row, 2);
        emit(row);
    }

    public static void vertex2uv(float x, float y, float u, float v, int argb) {
        float[] row = scratch(stride);
        row[0] = x;
        row[1] = y;
        row[2] = u;
        row[3] = v;
        unpack(argb, row, 4);
        emit(row);
    }

    public static void vertex3(float x, float y, float z, int argb) {
        float[] row = scratch(stride);
        row[0] = x;
        row[1] = y;
        row[2] = z;
        unpack(argb, row, 3);
        emit(row);
    }

    private static final float[] scratch6 = new float[6];
    private static final float[] scratch8 = new float[8];
    private static final float[] scratch7 = new float[7];

    private static float[] scratch(int stride) {
        return stride == 6 ? scratch6 : stride == 8 ? scratch8 : scratch7;
    }

    public static void end() {
        if (!active) return;
        active = false;
        boolean is2d = stride == 6 || stride == 8;
        boolean textured = stride == 8;
        int vao = textured ? vaoTex : stride == 7 ? vao3d : vao2d;
        int vbo = textured ? vboTex : stride == 7 ? vbo3d : vbo2d;
        int prog = textured ? progTex2d : stride == 7 ? progColor3d : progColor2d;
        int vertices = stride == 0 ? 0 : count / stride;
        if (vertices > 0 && prog != 0) {
            mvpMatrix(stride == 7).get(mvp);
            GL20.glUseProgram(prog);
            GL20.glUniformMatrix4fv(GL20.glGetUniformLocation(prog, "uMVP"), false, mvp);
            if (textured) GL20.glUniform1i(GL20.glGetUniformLocation(prog, "uTex"), 0);
            GL30.glBindVertexArray(vao);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
            // Attribute layout
            GL20.glEnableVertexAttribArray(0);
            if (stride == 7) {
                GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, stride * 4, 0L);
                GL20.glEnableVertexAttribArray(1);
                GL20.glVertexAttribPointer(1, 4, GL11.GL_FLOAT, false, stride * 4, 12L);
            } else if (textured) {
                GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, stride * 4, 0L);
                GL20.glEnableVertexAttribArray(1);
                GL20.glVertexAttribPointer(1, 2, GL11.GL_FLOAT, false, stride * 4, 8L);
                GL20.glEnableVertexAttribArray(2);
                GL20.glVertexAttribPointer(2, 4, GL11.GL_FLOAT, false, stride * 4, 16L);
            } else {
                GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, stride * 4, 0L);
                GL20.glEnableVertexAttribArray(1);
                GL20.glVertexAttribPointer(1, 4, GL11.GL_FLOAT, false, stride * 4, 8L);
            }
            FloatBuffer buf = MemoryUtil.memAllocFloat(count);
            buf.put(data, 0, count).flip();
            GL15.glBufferSubData(GL15.GL_ARRAY_BUFFER, 0L, buf);
            MemoryUtil.memFree(buf);
            GL11.glDrawArrays(mode == MODE_LINES ? GL11.GL_LINES : GL11.GL_TRIANGLES, 0, vertices);
            GL30.glBindVertexArray(0);
            GL20.glUseProgram(0);
        }
        if (mode == MODE_LINES) GL11.glLineWidth(1f);
        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_BLEND);
        if (textured) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        }
        count = 0;
        pending = 0;
        stride = 0;
    }

    /**
     * 1.21.6 removed the global RenderSystem matrices. World geometry is camera-relative, so the
     * model-view is identity and only the perspective projection is needed; GUI geometry is
     * already in logical (scaled) coordinates, so an ortho matching the scaled size works.
     */
    private static Matrix4f mvpMatrix(boolean world) {
        Minecraft mc = Minecraft.getInstance();
        Window w = mc.getWindow();
        if (world) {
            // 26.x has no CPU projection getter; build the perspective from the configured FOV.
            float fov = mc.options.fov().get().floatValue();
            float aspect = w.getWidth() / (float) Math.max(1, w.getHeight());
            float far = Math.max(1024f, mc.options.renderDistance().get() * 64f);
            return new Matrix4f().perspective((float) Math.toRadians(fov), aspect, 0.05f, far);
        }
        return new Matrix4f().ortho(0f, w.getGuiScaledWidth(), w.getGuiScaledHeight(), 0f, -1000f, 1000f);
    }
}
