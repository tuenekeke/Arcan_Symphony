package com.arcansymphony.client;

import com.arcansymphony.ArcanSymphony;
import com.arcansymphony.net.Net;
import com.arcansymphony.spell.Gesture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Modo de apuntar con la varita. No es un menú: la pantalla es transparente y solo sirve para
 * recibir el ratón libre. El puntero mueve la varita; en los bordes gira la cámara.
 *
 * - Clic izquierdo mantenido: dibuja (estela de partículas). Al soltar se lanza el hechizo.
 * - Clic derecho: salir.
 */
public class AimScreen extends Screen {
    /** Posición del puntero en la ventana, de -1 a 1 (Y positiva hacia abajo). */
    static float ptrX, ptrY;

    private static final float EDGE_X = 0.55f, EDGE_Y = 0.65f;
    private static final double TURN_X = 170, TURN_Y = 110; // grados por segundo en el borde

    private final List<float[]> stroke = new ArrayList<>();
    private boolean drawing;
    private long lastNanos = System.nanoTime();

    public AimScreen() { super(Component.translatable("screen.arcansymphony.aim")); }

    @Override
    protected void init() {
        GLFW.glfwSetInputMode(minecraft.getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_HIDDEN);
        updatePointer(minecraft);
    }

    @Override
    public void removed() {
        GLFW.glfwSetInputMode(minecraft.getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    static void updatePointer(Minecraft mc) {
        double w = Math.max(1, mc.getWindow().getScreenWidth()), h = Math.max(1, mc.getWindow().getScreenHeight());
        ptrX = (float) Mth.clamp(mc.mouseHandler.xpos() / w * 2 - 1, -1, 1);
        ptrY = (float) Mth.clamp(mc.mouseHandler.ypos() / h * 2 - 1, -1, 1);
    }

    /** Hacia dónde apunta el puntero en el mundo: {yaw, pitch} en grados. */
    static float[] pointerAngles(Minecraft mc, float partial) {
        double t = Math.tan(Math.toRadians(mc.options.fov().get()) / 2);
        double aspect = (double) mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
        float yaw = mc.player.getViewYRot(partial) + (float) Math.toDegrees(Math.atan(ptrX * t * aspect));
        float pitch = mc.player.getViewXRot(partial) + (float) Math.toDegrees(Math.atan(ptrY * t));
        return new float[]{yaw, Mth.clamp(pitch, -90, 90)};
    }

    private static float edge(float v, float zone) {
        float a = Math.abs(v);
        return a <= zone ? 0 : Math.signum(v) * (a - zone) / (1 - zone);
    }

    @Override
    public void tick() {
        Minecraft mc = minecraft;
        if (mc.player == null || mc.player.isDeadOrDying() || !mc.player.getMainHandItem().is(ArcanSymphony.WAND.get())) {
            onClose();
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        Minecraft mc = minecraft;
        if (mc.player == null) return;
        updatePointer(mc);
        long now = System.nanoTime();
        double dt = Math.min(0.1, (now - lastNanos) / 1e9);
        lastNanos = now;

        // Al acercar el puntero a un lado, la cámara gira como con el ratón normal
        float ex = edge(ptrX, EDGE_X), ey = edge(ptrY, EDGE_Y);
        if (ex != 0 || ey != 0) mc.player.turn(ex * TURN_X * dt / 0.15, ey * TURN_Y * dt / 0.15);

        if (drawing) {
            if (GLFW.glfwGetMouseButton(mc.getWindow().getWindow(), GLFW.GLFW_MOUSE_BUTTON_LEFT) != GLFW.GLFW_PRESS) finish();
            else sample(partial);
        }

        int cx = (int) ((ptrX + 1) / 2 * width), cy = (int) ((ptrY + 1) / 2 * height);
        int c = drawing ? 0xFFFFE066 : 0xFFFFFFFF;
        g.fill(cx - 1, cy - 5, cx + 1, cy - 2, c);
        g.fill(cx - 1, cy + 2, cx + 1, cy + 5, c);
        g.fill(cx - 5, cy - 1, cx - 2, cy + 1, c);
        g.fill(cx + 2, cy - 1, cx + 5, cy + 1, c);
        g.drawCenteredString(font, Component.translatable("screen.arcansymphony.hint"), width / 2, height - 46, 0xFFFFFFFF);
    }

    /** Añade puntos al trazo (en grados del mundo, así girar la cámara no deforma la forma). */
    private void sample(float partial) {
        Minecraft mc = minecraft;
        float[] a = pointerAngles(mc, partial);
        if (stroke.isEmpty()) {
            addPoint(a);
            return;
        }
        float[] last = stroke.get(stroke.size() - 1);
        float d = (float) Math.hypot(a[0] - last[0], a[1] - last[1]);
        if (d < 0.6f) return;
        int steps = (int) Math.ceil(d / 1.2f);
        for (int i = 1; i <= steps; i++) {
            addPoint(new float[]{last[0] + (a[0] - last[0]) * i / steps, last[1] + (a[1] - last[1]) * i / steps});
        }
        while (stroke.size() > Net.MAX_POINTS) {
            for (int i = stroke.size() - 2; i > 0; i -= 2) stroke.remove(i);
        }
    }

    private void addPoint(float[] p) {
        stroke.add(p);
        Minecraft mc = minecraft;
        if (mc.level == null || mc.player == null) return;
        Vec3 dir = mc.player.calculateViewVector(p[1], p[0]);
        Vec3 pos = mc.player.getEyePosition(mc.getFrameTime()).add(dir.scale(3.0));
        mc.level.addParticle(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 0, 0, 0);
    }

    private void finish() {
        drawing = false;
        Minecraft mc = minecraft;
        if (mc.player != null && stroke.size() >= 8 && Gesture.length(stroke) >= 6) {
            float[] a = pointerAngles(mc, mc.getFrameTime());
            Net.CHANNEL.sendToServer(new Net.Cast(a[0], a[1], new ArrayList<>(stroke)));
        }
        stroke.clear();
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == 1) {
            onClose();
            return true;
        }
        if (button == 0 && !drawing) {
            drawing = true;
            stroke.clear();
            sample(minecraft.getFrameTime());
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (button == 0 && drawing) finish();
        return true;
    }
}
