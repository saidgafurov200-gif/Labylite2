package ru.labylite;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * Рисует модель игрока тем же методом, что и ванильный инвентарь, но с нашим поворотом.
 * Метод ищется по ТИПАМ параметров (а не по имени), поэтому переживает переименования.
 * Если не нашёлся - available() = false, и обычный инвентарь остаётся как есть.
 */
public final class PlayerPreview {
    private static Method draw;
    private static boolean tried;

    public static boolean available() {
        if (!tried) {
            tried = true;
            try {
                Method best = null;
                for (Method m : InventoryScreen.class.getDeclaredMethods()) {
                    if (!Modifier.isStatic(m.getModifiers())) continue;
                    Class<?>[] p = m.getParameterTypes();
                    if (p.length < 7 || p[0] != GuiGraphicsExtractor.class || p[p.length - 1] != LivingEntity.class) continue;
                    boolean q = false, v = false;
                    for (Class<?> c : p) { q |= c == Quaternionf.class; v |= c == Vector3f.class; }
                    if (q && v) best = m;
                }
                if (best != null) { best.setAccessible(true); draw = best; }
                else System.err.println("[LabyLite] модель в инвентаре: подходящий метод рисования не найден, функция отключена");
            } catch (Throwable t) {
                System.err.println("[LabyLite] модель в инвентаре отключена: " + t);
            }
        }
        return draw != null;
    }

    /**
     * @param spin угол поворота в градусах (0 = лицом к тебе; положительный = лицо уходит вправо)
     * @param look 0..1 насколько голова следит за курсором
     */
    public static void render(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, float scale, float spin,
                              float mouseX, float mouseY, float look, LivingEntity e) {
        if (!available()) return;
        float cx = (x0 + x1) / 2f, cy = (y0 + y1) / 2f;
        float h = (float) Math.atan((cx - mouseX) / 40f), i = (float) Math.atan((cy - mouseY) / 40f);
        float k = Math.max(0f, (float) Math.cos(Math.toRadians(spin))) * look;
        float yaw = 180f - spin;

        String[] f = {"yBodyRot", "yBodyRotO", "yHeadRot", "yHeadRotO", "yRotO", "xRotO"};
        float[] saved = new float[f.length];
        for (int n = 0; n < f.length; n++) saved[n] = Compat.getF(e, f[n], 0f);
        float sy = e.getYRot(), sx = e.getXRot();
        try {
            float body = yaw + h * 20f * k, head = yaw + h * 40f * k, pitch = -i * 20f * k;
            Compat.setF(e, "yBodyRot", body); Compat.setF(e, "yBodyRotO", body);
            e.setYRot(head); Compat.setF(e, "yRotO", head);
            e.setXRot(pitch); Compat.setF(e, "xRotO", pitch);
            Compat.setF(e, "yHeadRot", head); Compat.setF(e, "yHeadRotO", head);

            float es = e.getScale();
            Quaternionf rot = new Quaternionf().rotateZ((float) Math.PI);
            Quaternionf tilt = new Quaternionf().rotateX(i * 20f * k * ((float) Math.PI / 180f));
            rot.mul(tilt);
            Vector3f tr = new Vector3f(0f, e.getBbHeight() / 2f + 0.0625f * es, 0f);

            Class<?>[] p = draw.getParameterTypes();
            Object[] a = new Object[p.length];
            int[] box = {x0, y0, x1, y1};
            int ints = 0, quats = 0;
            for (int n = 0; n < p.length; n++) {
                if (p[n] == GuiGraphicsExtractor.class) a[n] = g;
                else if (p[n] == int.class) a[n] = box[Math.min(3, ints++)];
                else if (p[n] == float.class) a[n] = scale / es;
                else if (p[n] == Vector3f.class) a[n] = tr;
                else if (p[n] == Quaternionf.class) a[n] = quats++ == 0 ? rot : tilt;
                else if (p[n] == LivingEntity.class) a[n] = e;
            }
            draw.invoke(null, a);
        } catch (Throwable t) {
            if (draw != null) System.err.println("[LabyLite] модель в инвентаре сломалась и отключена: " + t);
            draw = null;
        } finally {
            for (int n = 0; n < f.length; n++) Compat.setF(e, f[n], saved[n]);
            e.setYRot(sy); e.setXRot(sx);
        }
    }
}
