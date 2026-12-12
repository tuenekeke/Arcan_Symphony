package com.arcansymphony.client;

import com.arcansymphony.item.WandItem;
import com.arcansymphony.net.Net;
import com.arcansymphony.spell.Gesture;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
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
 * Modo varita. Se abre solo al llevar una varita en la mano (ver ClientEvents) y se cierra al
 * guardarla. No es un menú: es transparente y solo sirve para tener el ratón libre.
 *
 * - El puntero mueve la varita; cerca de los lados gira la cámara.
 * - Clic izquierdo mantenido: dibuja (estela de partículas). Al soltar se lanza el hechizo.
 * - Se puede andar y usar las teclas normales (ver pollMovement y keyPressed).
 */
public class AimScreen extends Screen {
    /** Posición del puntero en la ventana, de -1 a 1 (Y positiva hacia abajo). */
    static float ptrX, ptrY;

    /** Cuánto se mueve la varita respecto al ratón: con 1.7 basta recorrer ~60% de la ventana para llegar al borde. */
    private static final float GAIN = 1.7f;
    /** A partir de qué punto (0 = centro, 1 = borde) empieza a girar la cámara. */
    private static final float EDGE_X = 0.55f, EDGE_Y = 0.65f;
    /** Velocidad máxima de giro de la cámara, en grados por segundo. */
    private static final double TURN_X = 215, TURN_Y = 145;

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
        KeyMapping.setAll(); // vuelve a leer qué teclas están pulsadas de verdad
    }

    @Override
    public boolean isPauseScreen() { return false; }

    static void updatePointer(Minecraft mc) {
        double w = Math.max(1, mc.getWindow().getScreenWidth()), h = Math.max(1, mc.getWindow().getScreenHeight());
        ptrX = (float) Mth.clamp((mc.mouseHandler.xpos() / w * 2 - 1) * GAIN, -1, 1);
        ptrY = (float) Mth.clamp((mc.mouseHandler.ypos() / h * 2 - 1) * GAIN, -1, 1);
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

    /** Suaviza la subida de velocidad: al entrar en la zona del borde gira despacio y va ganando velocidad. */
    private static float ease(float e) { return e * (0.45f + 0.55f * Math.abs(e)); }

    /** ¿Está pulsada ahora mismo la tecla de este control? (lectura directa del teclado) */
    static boolean held(KeyMapping k, long window) {
        InputConstants.Key key = k.getKey();
        return key.getType() == InputConstants.Type.KEYSYM && InputConstants.isKeyDown(window, key.getValue());
    }

    @Override
    public void tick() {
        Minecraft mc = minecraft;
        if (mc.player == null || mc.player.isDeadOrDying() || !(mc.player.getMainHandItem().getItem() instanceof WandItem)) {
            onClose();
            return;
        }
        pollMovement();
    }

    /** Con una pantalla abierta Minecraft no lee las teclas de movimiento: las leemos nosotros. */
    private void pollMovement() {
        Options o = minecraft.options;
        long window = minecraft.getWindow().getWindow();
        KeyMapping[] keys = {o.keyUp, o.keyDown, o.keyLeft, o.keyRight, o.keyJump, o.keyShift, o.keySprint, o.keyPlayerList};
        for (KeyMapping k : keys) {
            if (k.getKey().getType() == InputConstants.Type.KEYSYM) k.setDown(held(k, window));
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
        if (ex != 0 || ey != 0) mc.player.turn(ease(ex) * TURN_X * dt / 0.15, ease(ey) * TURN_Y * dt / 0.15);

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
        Vec3 dir = Vec3.directionFromRotation(p[1], p[0]);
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

    /** La rueda sigue cambiando de hueco. */
    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        if (minecraft.player != null && delta != 0) minecraft.player.getInventory().swapPaint(delta);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        Minecraft mc = minecraft;
        Options o = mc.options;
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            mc.setScreen(null);
            mc.pauseGame(false);
            return true;
        }
        for (int i = 0; i < 9; i++) {
            if (o.keyHotbarSlots[i].matches(key, scan)) {
                if (mc.player != null) mc.player.getInventory().selected = i;
                return true;
            }
        }
        // Teclas que Minecraft atiende fuera de las pantallas: cerramos y le pasamos el clic
        KeyMapping[] forward = {o.keyInventory, o.keyChat, o.keyCommand, o.keyDrop, o.keySwapOffhand,
                o.keyAdvancements, o.keySocialInteractions, o.keyTogglePerspective};
        for (KeyMapping k : forward) {
            if (k.matches(key, scan)) {
                mc.setScreen(null);
                KeyMapping.click(InputConstants.getKey(key, scan));
                return true;
            }
        }
        return super.keyPressed(key, scan, modifiers);
    }
}
