package dev.coolclient.mc;

import dev.coolclient.core.CoolClient;
import dev.coolclient.core.api.WorldDraw;
import dev.coolclient.core.event.Events;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** {@link WorldDraw} for 1.21.5: camera-relative geometry collected on the CPU, drawn via ImmediateGl. */
public final class WorldDrawImpl implements WorldDraw {
    private static final WorldDrawImpl INSTANCE = new WorldDrawImpl();

    private Camera camera;
    private Matrix4f view;
    private Vec3 cam;
    private boolean building;
    private final Vector3f tmp = new Vector3f();

    private WorldDrawImpl() {}

    /** Posts {@link Events.RenderWorld}; called from the level pass, before the hand. */
    public static void post(Camera camera, float partialTicks) {
        if (CoolClient.get() == null || Minecraft.getInstance().level == null) return;
        WorldDrawImpl d = INSTANCE;
        d.camera = camera;
        d.cam = camera.getPosition();
        d.view = new Matrix4f().rotation(camera.rotation().conjugate(new Quaternionf()));
        try {
            CoolClient.get().events().post(new Events.RenderWorld(d, partialTicks));
        } finally {
            if (d.building) d.end();
            Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
        }
    }

    @Override public double cameraX() { return cam.x; }

    @Override public double cameraY() { return cam.y; }

    @Override public double cameraZ() { return cam.z; }

    @Override
    public void lines(boolean throughWalls) { begin(true, throughWalls); }

    @Override
    public void quads(boolean throughWalls) { begin(false, throughWalls); }

    private void begin(boolean lines, boolean throughWalls) {
        if (building) end();
        building = true;
        ImmediateGl.begin3d(lines, throughWalls, false);
    }

    @Override
    public void vertex(double x, double y, double z, int argb) {
        if (!building) return;
        view.transformPosition((float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z), tmp);
        ImmediateGl.vertex3(tmp.x, tmp.y, tmp.z, argb);
    }

    @Override
    public void end() {
        if (!building) return;
        building = false;
        ImmediateGl.end();
    }

    @Override
    public void text(String text, double x, double y, double z, float scale, int argb, boolean throughWalls, int background) {
        if (building) end();
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Matrix4f m = new Matrix4f(view)
                .translate((float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z))
                .rotate(camera.rotation())
                .scale(scale, -scale, scale);
        float w = font.width(text) / 2f;
        font.drawInBatch(text, -w, -font.lineHeight / 2f, argb, false, m, buffers,
                throughWalls ? Font.DisplayMode.SEE_THROUGH : Font.DisplayMode.NORMAL, background, 0xF000F0);
        buffers.endBatch();
    }
}
