package com.arcansymphony.client;

import com.arcansymphony.ArcanSymphony;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = ArcanSymphony.ID, value = Dist.CLIENT)
public final class ClientEvents {

    /** Clic derecho con la varita en la mano: entra al modo de apuntar (sin tecla extra). */
    @SubscribeEvent
    public static void useKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || mc.player.isSpectator()) return;
        if (mc.player.getMainHandItem().is(ArcanSymphony.WAND.get())) {
            event.setCanceled(true);
            event.setSwingHand(false);
            mc.setScreen(new AimScreen());
        }
    }

    /** En modo apuntar la varita se dibuja apuntando hacia el puntero. */
    @SubscribeEvent
    public static void hand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.screen instanceof AimScreen)) return;
        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;

        AimScreen.updatePointer(mc);
        double t = Math.tan(Math.toRadians(mc.options.fov().get()) / 2);
        double aspect = (double) mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
        float side = mc.options.mainHand().get() == HumanoidArm.RIGHT ? 1 : -1;

        // Espacio de cámara: -Z es hacia delante. La base queda abajo y la punta mira al puntero.
        Vector3f base = new Vector3f(0.30f * side, -0.42f, -0.55f);
        Vector3f target = new Vector3f((float) (AimScreen.ptrX * t * aspect * 2.2), (float) (-AimScreen.ptrY * t * 2.2), -2.2f);
        Vector3f dir = new Vector3f(target).sub(base).normalize();
        // El modelo de la varita está dibujado en diagonal (punta arriba a la derecha)
        Vector3f modelAxis = new Vector3f(0.7071f, 0.7071f, 0f);
        Quaternionf rot = new Quaternionf().rotationTo(modelAxis, dir);

        float scale = 0.75f;
        float length = 1.375f * scale; // 22 píxeles del modelo
        Vector3f center = new Vector3f(base).fma(length * 0.5f, dir);

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(center.x, center.y, center.z);
        pose.mulPose(rot);
        pose.scale(scale, scale, scale);
        mc.getItemRenderer().renderStatic(event.getItemStack(), ItemDisplayContext.NONE, event.getPackedLight(),
                OverlayTexture.NO_OVERLAY, pose, event.getMultiBufferSource(), mc.level, 0);
        pose.popPose();
    }
}
