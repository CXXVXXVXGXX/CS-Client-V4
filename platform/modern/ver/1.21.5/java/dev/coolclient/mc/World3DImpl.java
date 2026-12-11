package dev.coolclient.mc;

import dev.coolclient.core.CoolClient;
import dev.coolclient.core.modules.utility.UtilityModules;
import dev.coolclient.core.waypoint.WaypointManager;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Waypoint beams and labels, drawn after the level and before the hand. */
public final class World3DImpl {
    private World3DImpl() {}

    public static void waypoints(Camera camera) {
        if (CoolClient.get() == null) return;
        UtilityModules.Waypoints mod = CoolClient.get().modules().get(UtilityModules.Waypoints.class);
        Minecraft mc = Minecraft.getInstance();
        if (mod == null || !mod.isEnabled() || mc.level == null) return;
        CoolClient.get().waypoints().setDimension(CoolClient.get().platform().game().dimension());
        java.util.List<WaypointManager.Waypoint> list = CoolClient.get().waypoints().current();
        if (list.isEmpty()) return;

        Vec3 cam = camera.getPosition();
        Matrix4f view = new Matrix4f().rotation(camera.rotation().conjugate(new Quaternionf()));
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Font font = mc.font;

        for (WaypointManager.Waypoint w : list) {
            double dx = w.x + 0.5 - cam.x, dy = w.y - cam.y, dz = w.z + 0.5 - cam.z;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (dist > mod.maxDistance.d()) continue;

            if (mod.beam.on()) {
                ImmediateGl.begin3d(false, false, true);
                int c = (w.color & 0xFFFFFF) | 0x60000000, top = w.color & 0xFFFFFF;
                float r = 0.2f, y0 = (float) (mc.level.getMinY() - cam.y), y1 = (float) (mc.level.getMaxY() - cam.y);
                float x = (float) dx, z = (float) dz;
                Vector3f tmp = new Vector3f();
                float[][] quad = {
                        {x - r, y0, z, x + r, y0, z, x + r, y1, z, x - r, y1, z},
                        {x, y0, z - r, x, y0, z + r, x, y1, z + r, x, y1, z - r}};
                for (int qi = 0; qi < quad.length; qi++) {
                    for (int i = 0; i < 4; i++) {
                        float[] v = quad[qi];
                        view.transformPosition(v[i * 3], v[i * 3 + 1], v[i * 3 + 2], tmp);
                        ImmediateGl.vertex3(tmp.x, tmp.y, tmp.z, i < 2 ? c : top);
                    }
                }
                ImmediateGl.end();
            }

            double ld = Math.min(dist, 48);
            double k = dist < 1e-3 ? 0 : ld / dist;
            float scale = (float) (0.02 + ld * 0.0025);
            Matrix4f m = new Matrix4f(view)
                    .translate((float) (dx * k), (float) (dy * k + 1.5 * k), (float) (dz * k))
                    .rotate(camera.rotation())
                    .scale(scale, -scale, scale);
            String text = w.name + (mod.distance.on() ? " §7" + Math.round(dist) + "m" : "");
            float tw = font.width(text) / 2f;
            font.drawInBatch(text, -tw, 0, w.color | 0xFF000000, false, m, buffers, Font.DisplayMode.SEE_THROUGH, 0x90000000, 0xF000F0);
        }
        buffers.endBatch();
    }
}
