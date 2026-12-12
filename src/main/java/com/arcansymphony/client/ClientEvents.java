package com.arcansymphony.client;

import com.arcansymphony.ArcanSymphony;
import com.arcansymphony.item.WandItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.Input;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = ArcanSymphony.ID, value = Dist.CLIENT)
public final class ClientEvents {

    /** Con una varita en la mano ya estás en modo varita: se abre sola. */
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null || mc.getOverlay() != null) return;
        if (mc.player.isSpectator() || mc.player.isDeadOrDying()) return;
        if (mc.player.getMainHandItem().getItem() instanceof WandItem) mc.setScreen(new AimScreen());
    }

    /**
     * Con el modo varita abierto Minecraft ignora el teclado, así que le damos la entrada de
     * movimiento directamente: andar, saltar y agacharse funcionan como siempre.
     */
    @SubscribeEvent
    public static void movement(MovementInputUpdateEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.screen instanceof AimScreen) || event.getEntity() != mc.player) return;
        Options o = mc.options;
        long window = mc.getWindow().getWindow();
        boolean up = AimScreen.held(o.keyUp, window), back = AimScreen.held(o.keyDown, window);
        boolean left = AimScreen.held(o.keyLeft, window), right = AimScreen.held(o.keyRight, window);
        Input in = event.getInput();
        in.up = up;
        in.down = back;
        in.left = left;
        in.right = right;
        in.forwardImpulse = up == back ? 0f : (up ? 1f : -1f);
        in.leftImpulse = left == right ? 0f : (left ? 1f : -1f);
        in.jumping = AimScreen.held(o.keyJump, window);
        in.shiftKeyDown = AimScreen.held(o.keyShift, window);
        if (in.shiftKeyDown) {
            in.leftImpulse *= 0.3f;
            in.forwardImpulse *= 0.3f;
        }
    }

    /** En modo varita se dibuja apuntando hacia el puntero. */
    @SubscribeEvent
    public static void hand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.screen instanceof AimScreen)) return;
        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof WandItem wand)) return;

        AimScreen.updatePointer(mc);
        double t = Math.tan(Math.toRadians(mc.options.fov().get()) / 2);
        double aspect = (double) mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
        float side = mc.options.mainHand().get() == HumanoidArm.RIGHT ? 1 : -1;

        // Espacio de cámara: -Z es hacia delante. La base queda abajo y la punta mira al puntero.
        Vector3f base = new Vector3f(0.30f * side, -0.42f, -0.55f);
        Vector3f target = new Vector3f((float) (AimScreen.ptrX * t * aspect * 2.2), (float) (-AimScreen.ptrY * t * 2.2), -2.2f);
        Vector3f dir = new Vector3f(target).sub(base).normalize();
        // Los modelos de las varitas están dibujados en diagonal (punta arriba a la derecha)
        Vector3f modelAxis = new Vector3f(0.7071f, 0.7071f, 0f);
        Quaternionf rot = new Quaternionf().rotationTo(modelAxis, dir);

        float scale = 0.75f;
        float length = wand.lengthPx / 16f * scale;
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
}
