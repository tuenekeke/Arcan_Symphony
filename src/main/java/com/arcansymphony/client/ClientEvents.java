package com.arcansymphony.client;

import com.arcansymphony.ArcanSymphony;
import com.arcansymphony.item.WandItem;
import com.arcansymphony.net.Net;
import com.arcansymphony.spell.Gesture;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Lanzar hechizos con la mirilla de Minecraft: con una varita en la mano, mantén clic izquierdo y
 * mueve la cámara con normalidad para dibujar la forma. Al soltar se lanza hacia donde apunta la mirilla.
 */
@Mod.EventBusSubscriber(modid = ArcanSymphony.ID, value = Dist.CLIENT)
public final class ClientEvents {
    private static final List<float[]> STROKE = new ArrayList<>();
    private static boolean drawing;

    private static boolean holdingWand(Minecraft mc) {
        return mc.player != null && mc.level != null && mc.screen == null && mc.getOverlay() == null
                && !mc.player.isSpectator() && (mc.player.getMainHandItem().getItem() instanceof WandItem
                || mc.player.getMainHandItem().getItem() instanceof com.arcansymphony.item.FluteItem);
    }

    /** Con la varita el clic izquierdo no ataca ni rompe: sirve para dibujar. */
    @SubscribeEvent
    public static void attack(InputEvent.InteractionKeyMappingTriggered event) {
        if (event.isAttack() && holdingWand(Minecraft.getInstance())) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    /** Evita que mantener el clic izquierdo siga picando el bloque que mira la mirilla. */
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Minecraft mc = Minecraft.getInstance();
        if (holdingWand(mc)) mc.options.keyAttack.setDown(false);
    }

    /** Cada fotograma: mientras se mantiene el clic izquierdo, se anota hacia dónde mira la mirilla. */
    @SubscribeEvent
    public static void frame(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Minecraft mc = Minecraft.getInstance();
        if (!holdingWand(mc) || !mc.mouseHandler.isMouseGrabbed()) {
            drawing = false; // guardó la varita, abrió un menú...: se cancela el trazo
            STROKE.clear();
            return;
        }
        boolean down = GLFW.glfwGetMouseButton(mc.getWindow().getWindow(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (down) {
            if (!drawing) {
                drawing = true;
                STROKE.clear();
            }
            sample(mc, event.renderTickTime);
        } else if (drawing) {
            finish(mc, event.renderTickTime);
        }
    }

    /** Mientras se dibuja el hechizo, la varita se coloca apuntando a la mirilla (como en el modo de apuntar). */
    @SubscribeEvent
    public static void hand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (!drawing || mc.player == null || event.getHand() != InteractionHand.MAIN_HAND) return;
        ItemStack stack = event.getItemStack();
        float lengthPx;
        if (stack.getItem() instanceof WandItem wand) {
            lengthPx = wand.lengthPx;
        } else if (stack.getItem() instanceof com.arcansymphony.item.FluteItem) {
            lengthPx = 22;
        } else {
            return;
        }
        event.setCanceled(true);

        float side = mc.options.mainHand().get() == HumanoidArm.RIGHT ? 1 : -1;
        // Espacio de cámara: -Z es hacia delante. La base queda abajo a un lado y la punta mira al centro de la mirilla.
        Vector3f base = new Vector3f(0.30f * side, -0.42f, -0.55f);
        Vector3f target = new Vector3f(0f, 0f, -2.2f);
        Vector3f dir = new Vector3f(target).sub(base).normalize();
        // Los modelos de las varitas están dibujados en diagonal (punta arriba a la derecha)
        Vector3f modelAxis = new Vector3f(0.7071f, 0.7071f, 0f);
        Quaternionf rot = new Quaternionf().rotationTo(modelAxis, dir);

        float scale = 0.75f;
        float length = lengthPx / 16f * scale;
        Vector3f center = new Vector3f(base).fma(length * 0.5f, dir);

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(center.x, center.y, center.z);
        pose.mulPose(rot);
        pose.scale(scale, scale, scale);
        mc.getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE, event.getPackedLight(),
                OverlayTexture.NO_OVERLAY, pose, event.getMultiBufferSource(), mc.level, 0);
        pose.popPose();
    }

    private static float[] look(Minecraft mc, float partial) {
        return new float[]{mc.player.getViewYRot(partial), Mth.clamp(mc.player.getViewXRot(partial), -90, 90)};
    }

    /** Añade puntos (en grados del mundo) y deja la estela de partículas en la mirilla. */
    private static void sample(Minecraft mc, float partial) {
        float[] a = look(mc, partial);
        if (STROKE.isEmpty()) {
            addPoint(mc, a, partial);
            return;
        }
        float[] last = STROKE.get(STROKE.size() - 1);
        float d = (float) Math.hypot(a[0] - last[0], a[1] - last[1]);
        if (d < 0.6f) return;
        int steps = (int) Math.ceil(d / 1.2f);
        for (int i = 1; i <= steps; i++) {
            addPoint(mc, new float[]{last[0] + (a[0] - last[0]) * i / steps, last[1] + (a[1] - last[1]) * i / steps}, partial);
        }
        while (STROKE.size() > Net.MAX_POINTS) {
            for (int i = STROKE.size() - 2; i > 0; i -= 2) STROKE.remove(i);
        }
    }

    private static void addPoint(Minecraft mc, float[] p, float partial) {
        STROKE.add(p);
        Vec3 dir = Vec3.directionFromRotation(p[1], p[0]);
        Vec3 pos = mc.player.getEyePosition(partial).add(dir.scale(3.0));
        mc.level.addParticle(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 0, 0, 0);
    }

    private static void finish(Minecraft mc, float partial) {
        drawing = false;
        // Un trazo casi sin movimiento es un punto; el servidor lo reconoce. Un trazo de verdad necesita puntos y largo.
        if (!STROKE.isEmpty() && (Gesture.length(STROKE) < 3 || (STROKE.size() >= 8 && Gesture.length(STROKE) >= 6))) {
            float[] a = look(mc, partial);
            Net.CHANNEL.sendToServer(new Net.Cast(a[0], a[1], new ArrayList<>(STROKE)));
        }
        STROKE.clear();
    }
}
