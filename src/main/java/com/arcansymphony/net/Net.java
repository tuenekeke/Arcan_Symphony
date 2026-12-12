package com.arcansymphony.net;

import com.arcansymphony.ArcanSymphony;
import com.arcansymphony.spell.SpellCaster;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.List;

public final class Net {
    private static final String VERSION = "1";
    public static final int MAX_POINTS = 256;
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ArcanSymphony.ID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    /** Trazo en grados (yaw, pitch del puntero) y hacia dónde apuntaba la varita al soltar. */
    public record Cast(float aimYaw, float aimPitch, List<float[]> points) {
        static void encode(Cast m, FriendlyByteBuf buf) {
            buf.writeFloat(m.aimYaw);
            buf.writeFloat(m.aimPitch);
            buf.writeVarInt(m.points.size());
            for (float[] p : m.points) {
                buf.writeFloat(p[0]);
                buf.writeFloat(p[1]);
            }
        }

        static Cast decode(FriendlyByteBuf buf) {
            float yaw = buf.readFloat(), pitch = buf.readFloat();
            int n = buf.readVarInt();
            List<float[]> pts = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                float x = buf.readFloat(), y = buf.readFloat();
                if (i < MAX_POINTS && Float.isFinite(x) && Float.isFinite(y)) pts.add(new float[]{x, y});
            }
            return new Cast(yaw, pitch, pts);
        }
    }

    public static void register() {
        CHANNEL.messageBuilder(Cast.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Cast::encode).decoder(Cast::decode)
                .consumerMainThread((m, ctx) -> {
                    ServerPlayer p = ctx.get().getSender();
                    if (p != null) SpellCaster.cast(p, m);
                }).add();
    }
}
